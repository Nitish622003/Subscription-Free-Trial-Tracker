package com.app.myapplication.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class AuthUser(val uid: String, val email: String?)

sealed class AuthResult {
    data class Success(val user: AuthUser) : AuthResult()
    data class Failure(val message: String) : AuthResult()
}

/**
 * Email/password auth via Firebase Auth. No google-services.json is bundled yet,
 * so callers must treat failures (including "not configured") as non-fatal and
 * keep the offline/local flow working. Passwords are never stored locally.
 */
class FirebaseAuthManager(private val auth: FirebaseAuth = FirebaseAuth.getInstance()) {

    val currentUser: AuthUser?
        get() = auth.currentUser?.let { AuthUser(it.uid, it.email) }

    fun authState(): Flow<AuthUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            trySend(user?.let { AuthUser(it.uid, it.email) })
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun signIn(email: String, password: String): AuthResult {
        val cleanEmail = com.app.myapplication.domain.Validation.cleanEmail(email)
        com.app.myapplication.domain.Validation.validateEmail(cleanEmail)?.let { return AuthResult.Failure(it) }
        com.app.myapplication.domain.Validation.validatePassword(password)?.let { return AuthResult.Failure(it) }
        return awaitTask { auth.signInWithEmailAndPassword(cleanEmail, password) }
    }

    suspend fun signUp(email: String, password: String): AuthResult {
        val cleanEmail = com.app.myapplication.domain.Validation.cleanEmail(email)
        com.app.myapplication.domain.Validation.validateEmail(cleanEmail)?.let { return AuthResult.Failure(it) }
        com.app.myapplication.domain.Validation.validatePassword(password)?.let { return AuthResult.Failure(it) }
        return awaitTask { auth.createUserWithEmailAndPassword(cleanEmail, password) }
    }

    suspend fun signOut() {
        runCatching { auth.signOut() }
    }

    suspend fun signInWithGoogleCredential(idToken: String): AuthResult {
        if (idToken.isBlank()) return AuthResult.Failure("Google sign-in failed. Please try again.")
        return awaitTask { auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)) }
    }

    suspend fun sendPasswordReset(email: String): AuthResult {
        val cleanEmail = com.app.myapplication.domain.Validation.cleanEmail(email)
        com.app.myapplication.domain.Validation.validateEmail(cleanEmail)?.let { return AuthResult.Failure(it) }
        return suspendCancellableCoroutine { cont ->
            runCatching { auth.sendPasswordResetEmail(cleanEmail) }.fold(
                onSuccess = { task ->
                    task.addOnSuccessListener { cont.resume(AuthResult.Success(AuthUser("", cleanEmail))) }
                        .addOnFailureListener { e -> cont.resume(AuthResult.Failure(friendlyMessage(e))) }
                },
                onFailure = { e -> cont.resume(AuthResult.Failure(friendlyMessage(e))) }
            )
        }
    }

    private suspend fun awaitTask(block: () -> com.google.android.gms.tasks.Task<com.google.firebase.auth.AuthResult>): AuthResult =
        suspendCancellableCoroutine { cont ->
            val task = runCatching { block() }.getOrElse { e ->
                cont.resume(AuthResult.Failure(friendlyMessage(e)))
                return@suspendCancellableCoroutine
            }
            task.addOnSuccessListener { result ->
                val user = result.user
                cont.resume(
                    if (user != null) AuthResult.Success(AuthUser(user.uid, user.email))
                    else AuthResult.Failure("Sign-in failed. Please try again.")
                )
            }.addOnFailureListener { e -> cont.resume(AuthResult.Failure(friendlyMessage(e))) }
        }

    private fun friendlyMessage(e: Throwable): String {
        if (e is FirebaseAuthException) {
            return when (e.errorCode) {
                "ERROR_INVALID_EMAIL" -> "Enter a valid email address"
                "ERROR_USER_NOT_FOUND", "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> "Email or password is incorrect"
                "ERROR_EMAIL_ALREADY_IN_USE" -> "An account with this email already exists"
                "ERROR_WEAK_PASSWORD" -> "Password is too weak"
                "ERROR_NETWORK_REQUEST_FAILED" -> "No connection. Check your network and try again."
                "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait and try again."
                else -> e.message ?: "Authentication failed"
            }
        }
        return e.message ?: "Authentication failed"
    }

}