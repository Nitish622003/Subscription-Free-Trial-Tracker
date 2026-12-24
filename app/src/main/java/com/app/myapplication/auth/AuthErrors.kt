package com.app.myapplication.auth

/**
 * Stable typed auth failure codes. Repository/manager layers emit these keys (or
 * `val:` domain validation keys); the UI resolves them through string resources.
 * Raw platform or SDK text never crosses into UI state.
 */
object AuthErrorCodes {
    const val CREDENTIALS = "auth:credentials"
    const val EXISTS = "auth:exists"
    const val NO_ACCOUNT = "auth:no_account"
    const val GOOGLE_UNCONFIGURED = "auth:google_unconfigured"
    const val NOT_CONFIGURED = "auth:not_configured"
    const val GOOGLE_FAILED = "auth:google_failed"
    const val GOOGLE_INTERRUPTED = "auth:google_interrupted"
    const val WEAK_PASSWORD = "auth:weak_password"
    const val NETWORK = "auth:network"
    const val TOO_MANY_ATTEMPTS = "auth:too_many_attempts"
    const val BIOMETRIC_FAILED = "auth:biometric_failed"
    const val GENERIC = "auth:generic"
}

/** Carries a typed [AuthErrorCodes] key across [Result] boundaries. */
class AuthFailureException(val code: String) : Exception(code)
