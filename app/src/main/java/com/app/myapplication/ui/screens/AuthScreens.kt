package com.app.myapplication.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.auth.AuthResult
import com.app.myapplication.domain.Validation
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.components.AppButton
import com.app.myapplication.ui.components.AppButtonStyle
import com.app.myapplication.ui.components.AppCard
import com.app.myapplication.ui.components.AppDialog
import com.app.myapplication.ui.components.AppIconButton
import com.app.myapplication.ui.components.AppIconButtonStyle
import com.app.myapplication.ui.components.AppIcons
import com.app.myapplication.ui.components.AppTextField
import com.app.myapplication.ui.components.BrandMark
import com.app.myapplication.ui.components.InfoBanner
import com.app.myapplication.ui.components.Overline
import com.app.myapplication.ui.localizedAuthError
import com.app.myapplication.ui.localizedValidationMessage
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.toColor

// ---------------------------------------------------------------------------
// Shared auth chrome
// ---------------------------------------------------------------------------

/**
 * Auth shell: transparent over the app's root Layer 1 background, safe-area + IME
 * aware, scrollable on short screens and capped to a readable column width on tablets.
 */
@Composable
private fun AuthScaffold(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Layout.edge)
                .padding(top = Spacing.xs, bottom = Spacing.xxl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
            ) {
                AppIconButton(
                    icon = AppIcons.Back,
                    contentDescription = stringResource(R.string.back_label),
                    onClick = onBack,
                    style = AppIconButtonStyle.SOFT
                )
                Spacer(Modifier.height(Spacing.lg))
                BrandMark(size = 56)
                Spacer(Modifier.height(Spacing.md))
                Overline(text = stringResource(R.string.app_name))
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = title,
                    style = RenewalTheme.typography.displayLarge,
                    color = colors.onBackground
                )
                Spacer(Modifier.height(Spacing.sm))
                Text(
                    text = subtitle,
                    style = RenewalTheme.typography.bodyLarge,
                    color = colors.onSurfaceVariant
                )
                Spacer(Modifier.height(Spacing.xl))
                content()
            }
        }
    }
}

@Composable
private fun DemoBanner(vm: AppViewModel) {
    if (!vm.isStubAuth) return
    InfoBanner(
        text = stringResource(R.string.auth_demo_banner),
        icon = AppIcons.Info
    )
}

/** Auth failures hold typed codes and are always resolved through [localizedAuthError]. */
@Composable
private fun AuthErrorBanner(message: String?) {
    val text = localizedAuthError(message) ?: return
    InfoBanner(
        text = text,
        icon = AppIcons.AlertTriangle,
        container = MaterialTheme.colorScheme.errorContainer,
        content = MaterialTheme.colorScheme.onErrorContainer
    )
}

@Composable
private fun AuthPasswordField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    errorText: String?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Password
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    AppTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        leadingIcon = AppIcons.Lock,
        trailingIcon = {
            AppIconButton(
                icon = AppIcons.Eye,
                contentDescription = stringResource(
                    if (visible) R.string.hide_label else R.string.show_label
                ),
                onClick = { visible = !visible },
                style = AppIconButtonStyle.GHOST,
                enabled = enabled
            )
        },
        isError = errorText != null,
        supportingText = errorText,
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation()
    )
}

@Composable
private fun PasswordStrength(label: String, level: Int) {
    val renewal = RenewalTheme.colors
    val strengthColor = when (level) {
        1 -> renewal.error.toColor()
        2 -> renewal.warning.toColor()
        else -> renewal.success.toColor()
    }
    val track = MaterialTheme.colorScheme.outlineVariant
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Spacing.xs)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            repeat(3) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(Spacing.xxs)
                        .clip(RenewalTheme.shapes.pillShape)
                        .background(
                            if (index < level) strengthColor else track,
                            RenewalTheme.shapes.pillShape
                        )
                )
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = label,
            style = RenewalTheme.typography.bodySmall,
            color = strengthColor
        )
    }
}

// ---------------------------------------------------------------------------
// Screens
// ---------------------------------------------------------------------------

@Suppress("UNUSED_PARAMETER")
@Composable
fun SignInScreen(
    vm: AppViewModel,
    onSignUp: () -> Unit,
    onForgot: () -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit = {},
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var serverError by remember { mutableStateOf<String?>(null) }
    val emailErr = if (submitted) Validation.validateEmail(email) else null
    val passErr = if (submitted) Validation.validatePassword(password) else null
    val emailErrText = localizedValidationMessage(emailErr)
    val passErrText = localizedValidationMessage(passErr)

    AuthScaffold(
        title = stringResource(R.string.auth_welcome_back),
        subtitle = stringResource(R.string.auth_signin_subtitle),
        onBack = onBack
    ) {
        if (vm.isStubAuth) {
            DemoBanner(vm)
            Spacer(Modifier.height(Spacing.md))
        }
        AppCard(modifier = Modifier.fillMaxWidth()) {
            AppTextField(
                value = email,
                onValueChange = { email = it; serverError = null },
                label = stringResource(R.string.email_label),
                leadingIcon = AppIcons.User,
                isError = emailErr != null,
                supportingText = emailErrText,
                singleLine = true,
                enabled = !busy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            Spacer(Modifier.height(Spacing.xs))
            AuthPasswordField(
                label = stringResource(R.string.password_label),
                value = password,
                onValueChange = { password = it; serverError = null },
                errorText = passErrText,
                enabled = !busy
            )
            Spacer(Modifier.height(Spacing.xxs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                AppButton(
                    label = stringResource(R.string.auth_forgot),
                    onClick = onForgot,
                    style = AppButtonStyle.TEXT,
                    compact = true,
                    enabled = !busy
                )
            }
            if (serverError != null) {
                Spacer(Modifier.height(Spacing.xs))
                AuthErrorBanner(serverError)
            }
            Spacer(Modifier.height(Spacing.sm))
            AppButton(
                label = stringResource(R.string.auth_signin),
                onClick = {
                    submitted = true
                    serverError = null
                    if (Validation.validateEmail(email) == null && Validation.validatePassword(password) == null) {
                        busy = true
                        vm.signIn(email, password) { r ->
                            busy = false
                            when (r) {
                                is AuthResult.Success -> onDone()
                                is AuthResult.Failure -> serverError = r.code
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                loading = busy
            )
            if (vm.canUseGoogle) {
                Spacer(Modifier.height(Spacing.sm))
                AppButton(
                    label = stringResource(R.string.auth_continue_google),
                    onClick = {
                        busy = true
                        serverError = null
                        vm.signInWithGoogle { r ->
                            busy = false
                            when (r) {
                                is AuthResult.Success -> onDone()
                                is AuthResult.Failure -> serverError = r.code
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    style = AppButtonStyle.OUTLINE,
                    icon = AppIcons.Globe,
                    enabled = !busy
                )
            }
            Spacer(Modifier.height(Spacing.xs))
            AppButton(
                label = stringResource(R.string.auth_create_account_link),
                onClick = onSignUp,
                modifier = Modifier.fillMaxWidth(),
                style = AppButtonStyle.TEXT,
                enabled = !busy
            )
        }
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun SignUpScreen(
    vm: AppViewModel,
    onBackToSignIn: () -> Unit,
    onDone: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var serverError by remember { mutableStateOf<String?>(null) }
    val emailErr = if (submitted) Validation.validateEmail(email) else null
    val passErr = if (submitted) Validation.validatePassword(password) else null
    val confirmErr = if (submitted) Validation.validatePasswordConfirmation(password, confirm) else null
    val emailErrText = localizedValidationMessage(emailErr)
    val passErrText = localizedValidationMessage(passErr)
    val confirmErrText = localizedValidationMessage(confirmErr)
    val strengthRes = when {
        password.isEmpty() -> null
        password.length < 10 -> R.string.strength_weak
        password.length < 14 -> R.string.strength_fair
        else -> R.string.strength_good
    }
    val strengthLevel = when (strengthRes) {
        R.string.strength_weak -> 1
        R.string.strength_fair -> 2
        R.string.strength_good -> 3
        else -> 0
    }

    AuthScaffold(
        title = stringResource(R.string.create_account_title),
        subtitle = stringResource(R.string.signup_subtitle),
        onBack = onBackToSignIn
    ) {
        if (vm.isStubAuth) {
            DemoBanner(vm)
            Spacer(Modifier.height(Spacing.md))
        }
        AppCard(modifier = Modifier.fillMaxWidth()) {
            AppTextField(
                value = email,
                onValueChange = { email = it; serverError = null },
                label = stringResource(R.string.email_label),
                leadingIcon = AppIcons.User,
                isError = emailErr != null,
                supportingText = emailErrText,
                singleLine = true,
                enabled = !busy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            Spacer(Modifier.height(Spacing.xs))
            AuthPasswordField(
                label = stringResource(R.string.password_label),
                value = password,
                onValueChange = { password = it; serverError = null },
                errorText = passErrText,
                enabled = !busy
            )
            if (strengthRes != null) {
                PasswordStrength(
                    label = stringResource(R.string.strength_label, stringResource(strengthRes)),
                    level = strengthLevel
                )
            }
            Spacer(Modifier.height(Spacing.xs))
            AuthPasswordField(
                label = stringResource(R.string.confirm_password_label),
                value = confirm,
                onValueChange = { confirm = it; serverError = null },
                errorText = confirmErrText,
                enabled = !busy
            )
            if (serverError != null) {
                Spacer(Modifier.height(Spacing.xs))
                AuthErrorBanner(serverError)
            }
            Spacer(Modifier.height(Spacing.md))
            AppButton(
                label = stringResource(R.string.auth_create_account),
                onClick = {
                    submitted = true
                    serverError = null
                    if (Validation.validateEmail(email) == null &&
                        Validation.validatePassword(password) == null &&
                        Validation.validatePasswordConfirmation(password, confirm) == null
                    ) {
                        busy = true
                        vm.signUp(email, password) { r ->
                            busy = false
                            when (r) {
                                is AuthResult.Success -> onDone()
                                is AuthResult.Failure -> serverError = r.code
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                loading = busy
            )
            Spacer(Modifier.height(Spacing.xs))
            AppButton(
                label = stringResource(R.string.already_have_account),
                onClick = onBackToSignIn,
                modifier = Modifier.fillMaxWidth(),
                style = AppButtonStyle.TEXT,
                enabled = !busy
            )
        }
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun ForgotPasswordScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var serverError by remember { mutableStateOf<String?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var sentTo by remember { mutableStateOf("") }
    val emailErr = if (submitted) Validation.validateEmail(email) else null
    val emailErrText = localizedValidationMessage(emailErr)

    AuthScaffold(
        title = stringResource(R.string.reset_title),
        subtitle = stringResource(R.string.reset_body),
        onBack = onBack
    ) {
        if (vm.isStubAuth) {
            DemoBanner(vm)
            Spacer(Modifier.height(Spacing.md))
        }
        AppCard(modifier = Modifier.fillMaxWidth()) {
            AppTextField(
                value = email,
                onValueChange = { email = it; serverError = null },
                label = stringResource(R.string.email_label),
                leadingIcon = AppIcons.User,
                isError = emailErr != null,
                supportingText = emailErrText,
                singleLine = true,
                enabled = !busy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            if (serverError != null) {
                Spacer(Modifier.height(Spacing.sm))
                AuthErrorBanner(serverError)
            }
            Spacer(Modifier.height(Spacing.md))
            AppButton(
                label = stringResource(R.string.send_reset_link),
                onClick = {
                    submitted = true
                    serverError = null
                    if (Validation.validateEmail(email) == null) {
                        busy = true
                        vm.sendPasswordReset(email) { r ->
                            busy = false
                            when (r) {
                                is AuthResult.Success -> {
                                    sentTo = r.user.email ?: email
                                    showDialog = true
                                }
                                is AuthResult.Failure -> serverError = r.code
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                loading = busy
            )
        }
    }

    if (showDialog) {
        AppDialog(
            title = stringResource(R.string.check_inbox_title),
            body = if (vm.isStubAuth) {
                stringResource(R.string.reset_demo_body, sentTo)
            } else {
                stringResource(R.string.reset_sent_body, sentTo)
            },
            confirmLabel = stringResource(R.string.ok_label),
            onConfirm = {
                showDialog = false
                onBack()
            },
            onDismiss = { showDialog = false },
            icon = AppIcons.CheckCircle
        )
    }
}
