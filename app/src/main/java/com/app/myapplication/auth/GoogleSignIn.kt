package com.app.myapplication.auth

import android.content.Context
import android.os.Bundle
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.NoCredentialException
import com.app.myapplication.BuildConfig

/**
 * Google Sign-In via Credential Manager (bottom-sheet flow).
 *
 * Prerequisites (user-owned, D6-A): Firebase project with Google provider enabled,
 * `google-services.json` in app/, and BuildConfig.GOOGLE_WEB_CLIENT_ID set to the
 * OAuth 2.0 Web client id from that project (see app/build.gradle.kts comment).
 * Until then, callers must not show the Google button (AppViewModel.canUseGoogle).
 *
 * NOTE on the googleid dependency: googleid 1.2.x ships Kotlin metadata 2.4,
 * which this project's Kotlin 2.2.10 compiler cannot read. The
 * `GetGoogleIdOption` request is therefore built through the play-services-auth
 * provider at runtime, and the returned token is read from the credential
 * Bundle defensively (known keys first, then a value scan for a JWT-shaped
 * string). When the project moves to Kotlin 2.4, swap this for the typed
 * `GetGoogleIdOption` / `GoogleIdTokenCredential.createFrom` API.
 */
object GoogleSignIn {

    const val ENGINE_GOOGLE_ID_OPTION = "com.google.android.libraries.identity.googleid.GetGoogleIdOption"

    private val TOKEN_KEYS = listOf(
        "com.google.android.libraries.identity.googleid.GOOGLE_ID_TOKEN",
        "BUNDLE_KEY_ID_TOKEN",
        "idToken",
        "googleIdToken",
        "token"
    )

    /** True only when Firebase is configured AND a web client id is present. */
    fun isAvailable(context: Context): Boolean =
        AuthFactory.isFirebaseConfigured(context) && BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    /**
     * Returns the Google ID token, or a failure carrying a typed [AuthErrorCodes]
     * code. Retries once with all accounts allowed when no authorized account exists.
     */
    suspend fun getIdToken(context: Context): Result<String> {
        val serverClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
        if (serverClientId.isBlank()) {
            return Result.failure(AuthFailureException(AuthErrorCodes.GOOGLE_UNCONFIGURED))
        }
        val appContext = context.applicationContext
        val manager = CredentialManager.create(appContext)
        return try {
            val first = runOnce(manager, appContext, serverClientId, filterAuthorized = true)
            val token = first.getOrElse { e ->
                if (e is NoCredentialException) {
                    runOnce(manager, appContext, serverClientId, filterAuthorized = false).getOrThrow()
                } else {
                    throw e
                }
            }
            Result.success(token)
        } catch (e: GetCredentialInterruptedException) {
            Result.failure(AuthFailureException(AuthErrorCodes.GOOGLE_INTERRUPTED))
        } catch (e: Exception) {
            Result.failure(AuthFailureException(AuthErrorCodes.GOOGLE_FAILED))
        }
    }

    private suspend fun runOnce(
        manager: CredentialManager,
        context: Context,
        serverClientId: String,
        filterAuthorized: Boolean
    ): Result<String> {
        val bundle = Bundle().apply {
            putString(KEY_FILTER_AUTHORIZED, filterAuthorized.toString())
            putString(KEY_SERVER_CLIENT_ID, serverClientId)
        }
        val option = androidx.credentials.GetCustomCredentialOption(
            type = ENGINE_GOOGLE_ID_OPTION,
            requestData = bundle,
            candidateQueryData = Bundle(),
            isSystemProviderRequired = true,
            isAutoSelectAllowed = false,
            allowedProviders = emptySet()
        )
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        return try {
            val response = manager.getCredential(context, request)
            val credential = response.credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN) {
                extractToken(credential.data)?.let { Result.success(it) }
                    ?: Result.failure(AuthFailureException(AuthErrorCodes.GOOGLE_FAILED))
            } else {
                Result.failure(AuthFailureException(AuthErrorCodes.GOOGLE_FAILED))
            }
        } catch (e: GetCredentialInterruptedException) {
            Result.failure(e)
        } catch (e: GetCredentialException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(AuthFailureException(AuthErrorCodes.GOOGLE_FAILED))
        }
    }

    /** Extracts the ID token from a Google credential Bundle without the typed googleid API. */
    internal fun extractToken(data: Bundle): String? {
        for (key in TOKEN_KEYS) {
            val v = data.getString(key)
            if (!v.isNullOrBlank()) return v
        }
        for (key in data.keySet()) {
            val v = data.getString(key) ?: continue
            if (looksLikeJwt(v)) return v
        }
        return null
    }

    internal fun looksLikeJwt(value: String): Boolean {
        val parts = value.split('.')
        if (parts.size != 3) return false
        return parts.all { it.isNotEmpty() && it.all { c -> c.isLetterOrDigit() || c == '-' || c == '_' } }
    }

    private const val TYPE_GOOGLE_ID_TOKEN = "com.google.android.libraries.identity.googleid.GOOGLE_ID_TOKEN_CREDENTIAL"
    private const val KEY_FILTER_AUTHORIZED = "com.google.android.libraries.identity.googleid.ARGUMENTS_FILTER_BY_AUTHORIZED_ACCOUNTS"
    private const val KEY_SERVER_CLIENT_ID = "com.google.android.libraries.identity.googleid.ARGUMENTS_SERVER_CLIENT_ID"
}
