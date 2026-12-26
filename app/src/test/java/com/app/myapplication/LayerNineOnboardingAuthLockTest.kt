package com.app.myapplication

import com.app.myapplication.auth.AuthErrorCodes
import com.app.myapplication.auth.AuthResult
import com.app.myapplication.auth.AuthUser
import com.app.myapplication.domain.Validation
import com.app.myapplication.ui.UiTextKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Step 9 (Onboarding, Auth and Lock flows) contracts: the screens consume only
 * `ui/theme` + `ui/components`, first launch replays the Stitch mock auth flow
 * (Sign in / Create account) and the "Set up your ledger" quick-setup card, auth/lock
 * rebuild controls with safe-area/IME handling, and all auth/validation failures use
 * typed error codes resolved through all four locales instead of raw English checks.
 */
class LayerNineOnboardingAuthLockTest {

    private val onboarding = "app/src/main/java/com/app/myapplication/ui/screens/OnboardingScreen.kt"
    private val auth = "app/src/main/java/com/app/myapplication/ui/screens/AuthScreens.kt"
    private val lock = "app/src/main/java/com/app/myapplication/ui/screens/LockScreen.kt"
    private val authManager = "app/src/main/java/com/app/myapplication/auth/AuthManager.kt"
    private val authRepository = "app/src/main/java/com/app/myapplication/auth/AuthRepository.kt"
    private val googleSignIn = "app/src/main/java/com/app/myapplication/auth/GoogleSignIn.kt"
    private val uiText = "app/src/main/java/com/app/myapplication/ui/UiText.kt"
    private val validationMessages = "app/src/main/java/com/app/myapplication/ui/ValidationMessages.kt"
    private val appLock = "app/src/main/java/com/app/myapplication/security/AppLock.kt"
    private val appViewModel = "app/src/main/java/com/app/myapplication/ui/AppViewModel.kt"
    private val shell = "app/src/main/java/com/app/myapplication/ui/shell/RenewalShell.kt"
    private val main = "app/src/main/java/com/app/myapplication/MainActivity.kt"
    private val locales = listOf("values", "values-es", "values-hi", "values-pt-rBR")

    private fun repositoryRoot(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            if (File(dir, "app/src/main/res/values/strings.xml").isFile) return dir
            dir = dir.parentFile
        }
        error("Could not locate repository root from ${System.getProperty("user.dir")}")
    }

    private fun source(path: String): String = File(repositoryRoot(), path).readText()

    private fun assertUmbrellaRules(label: String, text: String) {
        listOf(
            "ui.design.components",
            "ui.design.icons",
            "ui.design.effects",
            "ui.design.theme",
            "ui.design.charts"
        ).forEach { legacy ->
            assertFalse("$label still imports legacy $legacy", text.contains("import com.app.myapplication.$legacy"))
        }
        assertTrue("$label must consume ui.theme", text.contains("import com.app.myapplication.ui.theme."))
        assertTrue("$label must consume ui.components", text.contains("import com.app.myapplication.ui.components."))

        val rawHex = Regex("0x[0-9A-Fa-f]{8}")
        assertEquals("raw ARGB hex in $label", emptyList<String>(), rawHex.findAll(text).map { it.value }.toList())
        assertFalse("raw Color(0x...) in $label", Regex("Color\\(0x").containsMatchIn(text))
        listOf(
            "AppTheme.",
            "AppThemeFamily",
            "SYSTEM_GLASS",
            "GlassCard(",
            "GlassTopBar(",
            "GlassSheet(",
            "HeroSurface(",
            "AppChip(",
            "Ios",
            "ui.window.Dialog",
            "LocalHapticFeedback",
            "HapticFeedbackType",
            "animateFloatAsState",
            "graphicsLayer",
            "collectAsState()",
            "BackHandler",
            "TextOverflow.Ellipsis",
            "\" · \"",
            "\" \\u00B7 \"",
            "String.format(",
            "joinToString(",
            "Color.White",
            "Color.Black"
        ).forEach { forbidden ->
            assertFalse("$label still contains $forbidden", text.contains(forbidden))
        }
        assertFalse("ad-hoc spring in $label", Regex("spring\\(").containsMatchIn(text))
        assertFalse("ad-hoc tween in $label", Regex("tween\\(").containsMatchIn(text))
        assertFalse("fixed numeric height in $label", Regex("\\.height\\([0-9]").containsMatchIn(text))
        assertFalse("fixed numeric width in $label", Regex("\\.width\\([0-9]").containsMatchIn(text))
        assertFalse("aspect-ratio clipping in $label", text.contains("aspectRatio("))
    }

    @Test
    fun onboardingIsTheMockSetUpYourLedgerCardOnLayerOne() {
        val text = source(onboarding)
        assertUmbrellaRules("Onboarding", text)
        listOf(
            "any({\"animate",
            "animateDpAsState",
            "AnimatedContent",
            "AnimatedVisibility",
            "Brush.",
            "linearGradient",
            "horizontalGradient",
            "OnboardingDot",
            "OnboardingSampleCard",
            "OnboardingStoryCard",
            "onboardingSample",
            "RenewalItem",
            "MoneyUtils",
            "UrgencyPill",
            "CategoryBadge",
            "StatusPill",
            "1199L",
            "ob_sample_",
            "ob_story_",
            "ob1_title",
            "ob2_title",
            "ob3_title",
            "OnboardingPage(",
            "template_meta"
        ).forEach { forbidden ->
            assertFalse("Onboarding still contains $forbidden", text.contains(forbidden))
        }

        listOf(
            "data class LedgerDefaults(",
            "fun OnboardingCard(",
            "StitchDialog(",
            "StitchBasicField(",
            "StitchButton(",
            "StitchButtonKind.EMERALD_INK",
            "rememberSaveable",
            "Ms.Close",
            "Ms.Check",
            "Ms.Fingerprint",
            "R.string.onb_title",
            "R.string.onb_quick_setup",
            "R.string.onb_subtitle",
            "R.string.onb_display_name",
            "R.string.onb_currency",
            "R.string.onb_budget_cap",
            "R.string.onb_budget_40",
            "R.string.onb_budget_60",
            "R.string.onb_budget_100",
            "R.string.onb_no_cap",
            "R.string.onb_alert",
            "R.string.onb_alert_24h",
            "R.string.onb_alert_2d",
            "R.string.onb_alert_1w",
            "R.string.onb_biometric_lock",
            "R.string.onb_skip",
            "R.string.onb_save_continue",
            "R.string.close_label"
        ).forEach { required ->
            assertTrue("Onboarding is missing $required", text.contains(required))
        }
    }

    @Test
    fun authScreensUseLayerOneComponentsSafeAreaAndPasswordToggles() {
        val text = source(auth)
        assertUmbrellaRules("AuthScreens", text)
        listOf(
            "pressScale",
            "MutableInteractionSource",
            "ripple(",
            "r.message",
            "serverError = r.message",
            "Validation.validatePasswordConfirmation",
            "confirm_password_label",
            "strength_label",
            "auth_demo_banner"
        ).forEach { forbidden ->
            assertFalse("AuthScreens still contains $forbidden", text.contains(forbidden))
        }
        listOf(
            "statusBarsPadding",
            "navigationBarsPadding",
            "imePadding",
            "verticalScroll(rememberScrollState())",
            "Layout.edge",
            "widthIn(max = 460.dp)",
            "MetalPassCard(",
            "SurfaceCard(",
            "StitchButton(",
            "StitchButtonKind.OBSIDIAN",
            "StitchBasicField(",
            "StitchDivider(",
            "AppDialog(",
            "InfoBanner(",
            "CircleIconButton(",
            "Ms.Fingerprint",
            "Ms.Smartphone",
            "Ms.ArrowForward",
            "Ms.ArrowBack",
            "Ms.Visibility",
            "Ms.VisibilityOff",
            "localizedAuthError",
            "localizedValidationMessage",
            "R.string.show_label",
            "R.string.hide_label",
            "R.string.back_label",
            "R.string.auth_forgot",
            "R.string.auth_guest_title",
            "R.string.auth_guest_sub",
            "KeyboardType.Email",
            "KeyboardType.Password",
            "PasswordVisualTransformation()",
            "VisualTransformation.None",
            "Validation.validateEmail",
            "Validation.validatePassword",
            "vm.isStubAuth",
            "vm.canUseGoogle",
            "vm.signInWithGoogle",
            "vm.sendPasswordReset",
            "r.code",
            "check_inbox_title",
            "reset_demo_body",
            "reset_sent_body",
            "setOnboardingDone(true)",
            "OnboardingCard(",
            "fun SignInScreen(",
            "fun SignUpScreen(",
            "fun ForgotPasswordScreen(",
        ).forEach { required ->
            assertTrue("AuthScreens is missing $required", text.contains(required))
        }
    }

    @Test
    fun lockScreenUsesComponentsTypedErrorsAndSafeArea() {
        val text = source(lock)
        assertUmbrellaRules("LockScreen", text)
        listOf(
            "errString",
            "e.message ?:",
            "biometricError = message",
            "AppIconButtonStyle",
            "r.message"
        ).forEach { forbidden ->
            assertFalse("LockScreen still contains $forbidden", text.contains(forbidden))
        }
        listOf(
            "statusBarsPadding",
            "navigationBarsPadding",
            "imePadding",
            "verticalScroll(rememberScrollState())",
            "Layout.edge",
            "widthIn(max = 440.dp)",
            "AppCard(",
            "AppButton(",
            "AppTextField(",
            "InfoBanner(",
            "BrandMark(",
            "IconTile(",
            "Overline(",
            "RenewalTheme.",
            "MaterialTheme.",
            "Spacing.",
            "Layout.",
            "localizedAuthError",
            "AuthErrorCodes.BIOMETRIC_FAILED",
            "showBiometricPrompt(",
            "canUseBiometric(activity)",
            "PinHasher.verify(pin, pinHash)",
            "KeyboardType.NumberPassword",
            "PasswordVisualTransformation()",
            "app_lock_biometric",
            "app_lock_unlock",
            "app_lock_pin_hint",
            "app_lock_incorrect",
            "app_lock_too_many",
            "continue_label",
            "fun LockScreen(",
        ).forEach { required ->
            assertTrue("LockScreen is missing $required", text.contains(required))
        }
    }

    @Test
    fun authAndValidationPathsUseTypedCodesNotRawEnglishMatching() {
        val uiTextSource = source(uiText)
        assertFalse("UiText still matches raw English substrings", uiTextSource.contains("contains(\"interrupted\""))
        assertFalse("UiText still uses startsWith matching", uiTextSource.contains("message.startsWith("))
        assertTrue("UiText must map AuthErrorCodes", uiTextSource.contains("AuthErrorCodes.CREDENTIALS"))
        assertTrue(uiTextSource.contains("AuthErrorCodes.BIOMETRIC_FAILED"))

        val validationSource = source(validationMessages)
        assertFalse("Validation messages must not echo unknown raw text", validationSource.contains("else -> message"))

        val managerSource = source(authManager)
        listOf(
            "AuthErrorCodes.CREDENTIALS",
            "AuthErrorCodes.EXISTS",
            "AuthErrorCodes.GOOGLE_FAILED",
            "AuthErrorCodes.WEAK_PASSWORD",
            "AuthErrorCodes.NETWORK",
            "AuthErrorCodes.TOO_MANY_ATTEMPTS",
            "AuthErrorCodes.GENERIC",
            "Validation.KEY_EMAIL_INVALID"
        ).forEach { required ->
            assertTrue("AuthManager is missing $required", managerSource.contains(required))
        }
        assertFalse("AuthManager must not fall back to platform e.message", managerSource.contains("e.message ?:"))

        val repositorySource = source(authRepository)
        listOf(
            "AuthErrorCodes.NOT_CONFIGURED",
            "AuthErrorCodes.EXISTS",
            "AuthErrorCodes.CREDENTIALS",
            "AuthErrorCodes.NO_ACCOUNT",
            "AuthErrorCodes.GOOGLE_UNCONFIGURED"
        ).forEach { required ->
            assertTrue("AuthRepository is missing $required", repositorySource.contains(required))
        }

        val googleSource = source(googleSignIn)
        assertTrue("GoogleSignIn must use typed AuthFailureException", googleSource.contains("AuthFailureException("))
        assertTrue("GoogleSignIn must detect NoCredentialException by type", googleSource.contains("NoCredentialException"))
        assertTrue("GoogleSignIn must map interrupted sign-in to a typed code", googleSource.contains("AuthErrorCodes.GOOGLE_INTERRUPTED"))
        assertFalse("GoogleSignIn still inspects exception class names", googleSource.contains("simpleName.contains("))
        assertFalse("GoogleSignIn still inspects raw exception messages", googleSource.contains("e.message ?:"))

        val lockSupportSource = source(appLock)
        assertTrue(lockSupportSource.contains("AuthErrorCodes.BIOMETRIC_FAILED"))
        assertFalse("AppLock must not surface platform errString", lockSupportSource.contains("errString.toString()"))

        val viewModelSource = source(appViewModel)
        assertTrue(viewModelSource.contains("AuthFailureException"))
        assertFalse(viewModelSource.contains("AuthResult.Failure(e.message"))
        listOf(
            "Email or password is incorrect",
            "An account with this email already exists",
            "Google sign-in was interrupted",
            "Google sign-in failed. Please try again.",
            "No account found for this email",
            "Firebase is not configured yet",
            "Password is too weak",
            "No connection. Check your network and try again.",
            "Too many attempts. Please wait and try again."
        ).forEach { raw ->
            listOf(uiTextSource, managerSource, repositorySource, googleSource, lockSupportSource).forEach { pathText ->
                assertFalse("Raw English auth copy leaked: $raw", pathText.contains(raw))
            }
        }
    }

    @Test
    fun typedAuthCodesMapToLocalizedResources() {
        assertEquals(R.string.auth_err_credentials, UiTextKeys.authFailureRes(AuthErrorCodes.CREDENTIALS))
        assertEquals(R.string.auth_err_exists, UiTextKeys.authFailureRes(AuthErrorCodes.EXISTS))
        assertEquals(R.string.auth_err_no_account, UiTextKeys.authFailureRes(AuthErrorCodes.NO_ACCOUNT))
        assertEquals(R.string.auth_err_google_unconfigured, UiTextKeys.authFailureRes(AuthErrorCodes.GOOGLE_UNCONFIGURED))
        assertEquals(R.string.auth_err_not_configured, UiTextKeys.authFailureRes(AuthErrorCodes.NOT_CONFIGURED))
        assertEquals(R.string.auth_err_google_failed, UiTextKeys.authFailureRes(AuthErrorCodes.GOOGLE_FAILED))
        assertEquals(R.string.auth_err_google_interrupted, UiTextKeys.authFailureRes(AuthErrorCodes.GOOGLE_INTERRUPTED))
        assertEquals(R.string.auth_err_weak_password, UiTextKeys.authFailureRes(AuthErrorCodes.WEAK_PASSWORD))
        assertEquals(R.string.auth_err_network, UiTextKeys.authFailureRes(AuthErrorCodes.NETWORK))
        assertEquals(R.string.auth_err_too_many_attempts, UiTextKeys.authFailureRes(AuthErrorCodes.TOO_MANY_ATTEMPTS))
        assertEquals(R.string.auth_err_biometric, UiTextKeys.authFailureRes(AuthErrorCodes.BIOMETRIC_FAILED))
        assertEquals(R.string.auth_err_generic, UiTextKeys.authFailureRes(AuthErrorCodes.GENERIC))
        assertEquals(R.string.auth_err_generic, UiTextKeys.authFailureRes("unexpected raw text"))
        assertNull(UiTextKeys.authFailureRes(null))
        assertNull(UiTextKeys.authFailureRes(Validation.KEY_EMAIL_INVALID))

        val failure = AuthResult.Failure(AuthErrorCodes.CREDENTIALS)
        assertEquals(AuthErrorCodes.CREDENTIALS, failure.code)
        assertEquals(AuthErrorCodes.CREDENTIALS, failure.message)
        assertEquals("a@b.co", AuthResult.Success(AuthUser("uid", "a@b.co")).user.email)
    }

    @Test
    fun stepNineStringsExistInEveryLocaleWithFormatArguments() {
        val root = repositoryRoot()
        val requiredStrings = listOf(
            "ob_eyebrow",
            "ob_step_label",
            "ob1_title",
            "ob1_body",
            "ob2_title",
            "ob2_body",
            "ob3_title",
            "ob3_body",
            "ob_bullet_1",
            "ob_bullet_2",
            "ob_bullet_3",
            "ob_next",
            "ob_skip",
            "ob_start",
            "ob_notif_title",
            "ob_notif_body",
            "ob_notif_allowed",
            "allow_notifications",
            "auth_err_credentials",
            "auth_err_exists",
            "auth_err_no_account",
            "auth_err_google_unconfigured",
            "auth_err_not_configured",
            "auth_err_google_failed",
            "auth_err_google_interrupted",
            "auth_err_generic",
            "auth_err_weak_password",
            "auth_err_network",
            "auth_err_too_many_attempts",
            "auth_err_biometric",
            "auth_welcome_back",
            "auth_signin_subtitle",
            "auth_signin",
            "auth_create_account_link",
            "auth_continue_google",
            "auth_demo_banner",
            "auth_forgot",
            "email_label",
            "password_label",
            "show_label",
            "hide_label",
            "create_account_title",
            "signup_subtitle",
            "confirm_password_label",
            "strength_label",
            "strength_weak",
            "strength_fair",
            "strength_good",
            "already_have_account",
            "auth_create_account",
            "reset_title",
            "reset_body",
            "send_reset_link",
            "check_inbox_title",
            "reset_demo_body",
            "reset_sent_body",
            "ok_label",
            "back_label",
            "app_lock_title",
            "app_lock_subtitle",
            "app_lock_unlock",
            "app_lock_biometric",
            "app_lock_pin_hint",
            "app_lock_pin_label",
            "app_lock_incorrect",
            "app_lock_too_many",
            "app_lock_title_prompt",
            "app_lock_subtitle_prompt",
            "continue_label",
            "onb_title",
            "onb_quick_setup",
            "onb_subtitle",
            "onb_display_name",
            "onb_currency",
            "onb_budget_cap",
            "onb_budget_40",
            "onb_budget_60",
            "onb_budget_100",
            "onb_no_cap",
            "onb_alert",
            "onb_alert_24h",
            "onb_alert_2d",
            "onb_alert_1w",
            "onb_biometric_lock",
            "onb_skip",
            "onb_save_continue",
            "full_name_label",
            "auth_biometrics",
            "close_label"
        )
        locales.forEach { locale ->
            val xml = File(root, "app/src/main/res/$locale/strings.xml").readText()
            requiredStrings.forEach { name ->
                val match = Regex("<string name=\"$name\">(.*?)</string>", RegexOption.DOT_MATCHES_ALL)
                    .find(xml)
                assertTrue("$locale is missing $name", match != null)
                assertTrue("$locale has blank $name", match!!.groupValues[1].isNotBlank())
            }
            val stepLabel = Regex("<string name=\"ob_step_label\">(.*?)</string>", RegexOption.DOT_MATCHES_ALL)
                .find(xml)!!.groupValues[1]
            assertTrue("$locale ob_step_label must keep both format args", stepLabel.contains("%1\$d") && stepLabel.contains("%2\$d"))
        }
    }

    @Test
    fun routesAndHostKeepOnboardingAuthAndLockFlowsConnected() {
        val shellText = source(shell)
        listOf(
            "SignInScreen(",
            "SignUpScreen(",
            "ForgotPasswordScreen(",
            "onSignUp =",
            "onForgot =",
            "onBackToSignIn =",
            "vm = vm",
            "finishAuth",
            "HomeRoute else SignInRoute"
        ).forEach { required ->
            assertTrue("RenewalShell lost $required", shellText.contains(required))
        }
        val mainText = source(main)
        listOf("LockScreen(", "pinHash = pinHash", "onUnlocked =").forEach { required ->
            assertTrue("MainActivity lost $required", mainText.contains(required))
        }
        val vmText = source(appViewModel)
        listOf(
            "fun signIn(email: String, password: String, onResult: (AuthResult) -> Unit)",
            "fun signUp(email: String, password: String, onResult: (AuthResult) -> Unit)",
            "fun sendPasswordReset(email: String, onResult: (AuthResult) -> Unit)",
            "fun signInWithGoogle(onResult: (AuthResult) -> Unit)"
        ).forEach { required ->
            assertTrue("AppViewModel lost $required", vmText.contains(required))
        }
    }
}
