package com.app.myapplication.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.auth.AuthResult
import com.app.myapplication.domain.Validation
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.design.components.AppButton
import com.app.myapplication.ui.design.components.AppButtonStyle
import com.app.myapplication.ui.design.components.AppDialog
import com.app.myapplication.ui.design.components.AppIconButton
import com.app.myapplication.ui.design.components.AppIconButtonStyle
import com.app.myapplication.ui.design.components.AppTextField
import com.app.myapplication.ui.design.components.BrandMark
import com.app.myapplication.ui.design.components.InfoBanner
import com.app.myapplication.ui.design.effects.GlassCard
import com.app.myapplication.ui.design.effects.pressScale
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.CardContentPadding
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.toColor
import com.app.myapplication.ui.localizedAuthError
import com.app.myapplication.ui.localizedValidationMessage

// ---------------------------------------------------------------------------
// Shared auth chrome
// ---------------------------------------------------------------------------

/**
 * Editorial auth shell: transparent over the app's root aurora backdrop, safe-area + IME
 * aware, scrollable on short screens and capped to a readable column width on tablets.
 */
@Composable
private fun AuthScaffold(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = AppTheme.tokens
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
                .padding(horizontal = Spacing.xl)
                .padding(top = Spacing.xs, bottom = Spacing.xxl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp)) {
                AppIconButton(
                    icon = AppIcons.Back,
                    contentDescription = stringResource(R.string.back_label),
                    onClick = onBack,
                    style = AppIconButtonStyle.SOFT
                )
                Spacer(Modifier.height(Spacing.lg))
                BrandMark(size = 56)
                Spacer(Modifier.height(Spacing.md))
                Text(
                    text = stringResource(R.string.app_name).uppercase(),
                    style = AppTheme.type.overline,
                    color = tokens.primary.toColor()
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = title,
                    style = AppTheme.type.displayLarge,
                    color = tokens.onBackground.toColor()
                )
                Spacer(Modifier.height(Spacing.sm))
                Text(
                    text = subtitle,
                    style = AppTheme.type.bodyLarge,
                    color = tokens.muted.toColor()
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

/** Server/auth failures are stored raw and always resolved through [localizedAuthError]. */
@Composable
private fun AuthErrorBanner(message: String?) {
    val text = localizedAuthError(message) ?: return
    InfoBanner(
        text = text,
        icon = AppIcons.AlertTriangle,
        container = AppTheme.tokens.errorContainer.toColor(),
        content = AppTheme.tokens.onErrorContainer.toColor()
    )
}

@Composable
private fun AuthTextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val tokens = AppTheme.tokens
    val interaction = remember { MutableInteractionSource() }
    Text(
        text = text,
        style = AppTheme.type.labelMedium,
        color = if (enabled) tokens.primary.toColor() else tokens.muted.toColor(),
        modifier = modifier
            .pressScale(interaction, enabled = enabled, pressedScale = 0.95f)
            .clip(AppTheme.shapes.pill)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = false, color = tokens.primary.toColor()),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = Spacing.sm, vertical = Spacing.sm)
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
    val tokens = AppTheme.tokens
    AppTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        leadingIcon = AppIcons.Lock,
        trailingIcon = {
            val interaction = remember { MutableInteractionSource() }
            Text(
                text = stringResource(if (visible) R.string.hide_label else R.string.show_label),
                style = AppTheme.type.labelMedium,
                color = if (enabled) tokens.primary.toColor() else tokens.muted.toColor(),
                modifier = Modifier
                    .pressScale(interaction, enabled = enabled, pressedScale = 0.94f)
                    .clip(AppTheme.shapes.pill)
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(bounded = false, color = tokens.primary.toColor()),
                        enabled = enabled,
                        role = Role.Button,
                        onClick = { visible = !visible }
                    )
                    .padding(horizontal = Spacing.sm, vertical = Spacing.xs)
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
    val tokens = AppTheme.tokens
    val strengthColor = when (level) {
        1 -> tokens.error
        2 -> tokens.warning
        else -> tokens.success
    }.toColor()
    Column(modifier = Modifier.fillMaxWidth().padding(top = Spacing.xs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(3) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(AppTheme.shapes.pill)
                        .background(
                            if (index < level) strengthColor else tokens.outlineSoft.toColor(),
                            AppTheme.shapes.pill
                        )
                )
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = label,
            style = AppTheme.type.bodySmall,
            color = strengthColor
        )
    }
}

// ---------------------------------------------------------------------------
// Screens
// ---------------------------------------------------------------------------

@Composable
fun SignInScreen(
    vm: AppViewModel,
    onSignUp: () -> Unit,
    onForgot: () -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit = {}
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
        GlassCard(
            hazeState = null,
            modifier = Modifier.fillMaxWidth(),
            shape = AppTheme.shapes.xlShape,
            contentPadding = CardContentPadding,
            elevation = 10.dp
        ) {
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
                AuthTextLink(
                    text = stringResource(R.string.auth_forgot),
                    onClick = onForgot,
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
                                is AuthResult.Failure -> serverError = r.message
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
                                is AuthResult.Failure -> serverError = r.message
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

@Composable
fun SignUpScreen(
    vm: AppViewModel,
    onBackToSignIn: () -> Unit,
    onDone: () -> Unit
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
        GlassCard(
            hazeState = null,
            modifier = Modifier.fillMaxWidth(),
            shape = AppTheme.shapes.xlShape,
            contentPadding = CardContentPadding,
            elevation = 10.dp
        ) {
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
                                is AuthResult.Failure -> serverError = r.message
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

@Composable
fun ForgotPasswordScreen(vm: AppViewModel, onBack: () -> Unit) {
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
        GlassCard(
            hazeState = null,
            modifier = Modifier.fillMaxWidth(),
            shape = AppTheme.shapes.xlShape,
            contentPadding = CardContentPadding,
            elevation = 10.dp
        ) {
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
                                is AuthResult.Failure -> serverError = r.message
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
