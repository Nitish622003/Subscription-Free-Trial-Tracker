package com.app.myapplication.auth

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.app.myapplication.domain.Validation
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.security.SecureRandom

interface AuthRepository {
    val authState: Flow<AuthUser?>
    val currentUser: AuthUser?
    val isConfigured: Boolean
    val isStub: Boolean
    suspend fun signIn(email: String, password: String): AuthResult
    suspend fun signUp(email: String, password: String): AuthResult
    suspend fun signInWithGoogle(idToken: String): AuthResult
    suspend fun sendPasswordReset(email: String): AuthResult
    suspend fun signOut()
}

class FirebaseAuthRepository(context: Context) : AuthRepository {
    private val appContext: Context = context.applicationContext
    private val manager: FirebaseAuthManager? by lazy {
        runCatching { FirebaseAuthManager() }.getOrNull()
    }

    override val isConfigured: Boolean get() =
        manager != null && runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)
    override val isStub: Boolean get() = false
    override val currentUser: AuthUser? get() = manager?.currentUser
    override val authState: Flow<AuthUser?> get() =
        manager?.authState() ?: MutableStateFlow<AuthUser?>(null)

    override suspend fun signIn(email: String, password: String): AuthResult {
        val m = manager ?: return AuthResult.Failure(NOT_CONFIGURED)
        return m.signIn(email, password)
    }

    override suspend fun signUp(email: String, password: String): AuthResult {
        val m = manager ?: return AuthResult.Failure(NOT_CONFIGURED)
        return m.signUp(email, password)
    }

    override suspend fun signInWithGoogle(idToken: String): AuthResult {
        val m = manager ?: return AuthResult.Failure(NOT_CONFIGURED)
        return m.signInWithGoogleCredential(idToken)
    }

    override suspend fun sendPasswordReset(email: String): AuthResult {
        val m = manager ?: return AuthResult.Failure(NOT_CONFIGURED)
        return m.sendPasswordReset(email)
    }

    override suspend fun signOut() { manager?.signOut() }

    companion object { const val NOT_CONFIGURED = "Firebase is not configured yet" }
}

private val Context.stubAuthDataStore: DataStore<Preferences> by preferencesDataStore(name = "stub_auth")

class StubAuthRepository(context: Context) : AuthRepository {
    private val store: DataStore<Preferences> = context.applicationContext.stubAuthDataStore
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val state = MutableStateFlow<AuthUser?>(null)

    init {
        scope.launch {
            val prefs = store.data.first()
            val email = prefs[KEY_CURRENT_EMAIL]
            state.value = email?.let { AuthUser(uidFor(it), it) }
        }
    }

    override val authState: Flow<AuthUser?> = state
    override val currentUser: AuthUser? get() = state.value
    override val isConfigured: Boolean = true
    override val isStub: Boolean = true

    override suspend fun signUp(email: String, password: String): AuthResult {
        val clean = Validation.cleanEmail(email)
        Validation.validateEmail(clean)?.let { return AuthResult.Failure(it) }
        Validation.validatePassword(password)?.let { return AuthResult.Failure(it) }
        val key = userKey(clean)
        val exists = store.data.first()[key] != null
        if (exists) return AuthResult.Failure("An account with this email already exists")
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val entry = salt.toHex() + ":" + hash(salt, password)
        store.edit { it[key] = entry; it[KEY_CURRENT_EMAIL] = clean }
        val user = AuthUser(uidFor(clean), clean); state.value = user
        return AuthResult.Success(user)
    }

    override suspend fun signIn(email: String, password: String): AuthResult {
        val clean = Validation.cleanEmail(email)
        Validation.validateEmail(clean)?.let { return AuthResult.Failure(it) }
        Validation.validatePassword(password)?.let { return AuthResult.Failure(it) }
        val entry = store.data.first()[userKey(clean)]
            ?: return AuthResult.Failure("Email or password is incorrect")
        val parts = entry.split(":", limit = 2)
        if (parts.size != 2) return AuthResult.Failure("Email or password is incorrect")
        val salt = parts[0].hexToBytes()
        if (hash(salt, password) != parts[1]) return AuthResult.Failure("Email or password is incorrect")
        store.edit { it[KEY_CURRENT_EMAIL] = clean }
        val user = AuthUser(uidFor(clean), clean); state.value = user
        return AuthResult.Success(user)
    }

    override suspend fun sendPasswordReset(email: String): AuthResult {
        val clean = Validation.cleanEmail(email)
        Validation.validateEmail(clean)?.let { return AuthResult.Failure(it) }
        val exists = store.data.first()[userKey(clean)] != null
        return if (exists) AuthResult.Success(AuthUser("", clean))
        else AuthResult.Failure("No account found for this email (demo mode)")
    }

    override suspend fun signInWithGoogle(idToken: String): AuthResult =
        AuthResult.Failure("Google sign-in is available once Firebase is configured")

    override suspend fun signOut() {
        store.edit { it.remove(KEY_CURRENT_EMAIL) }
        state.value = null
    }

    private fun uidFor(email: String): String = "stub-" + email.hashCode().toString()
    private fun userKey(email: String): Preferences.Key<String> = stringPreferencesKey("user_" + email)
    private fun hash(salt: ByteArray, password: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        return md.digest(password.toByteArray(Charsets.UTF_8)).toHex()
    }
    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
    private fun String.hexToBytes(): ByteArray =
        ByteArray(length / 2) { i -> ((Character.digit(this[2 * i], 16) shl 4) + Character.digit(this[2 * i + 1], 16)).toByte() }

    companion object { private val KEY_CURRENT_EMAIL = stringPreferencesKey("current_email") }
}

object AuthFactory {
    fun isFirebaseConfigured(context: Context): Boolean {
        val initialized = runCatching { FirebaseApp.initializeApp(context.applicationContext) }.isSuccess ||
            runCatching { FirebaseApp.getInstance() }.isSuccess
        if (!initialized) return false
        return runCatching { FirebaseApp.getApps(context.applicationContext).isNotEmpty() }.getOrDefault(false)
    }

    fun create(context: Context): AuthRepository =
        if (isFirebaseConfigured(context)) FirebaseAuthRepository(context) else StubAuthRepository(context)
}
