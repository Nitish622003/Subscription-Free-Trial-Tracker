package com.app.myapplication.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.R
import com.app.myapplication.auth.AuthResult
import com.app.myapplication.domain.Validation
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.components.AppDialog
import com.app.myapplication.ui.components.AppIcons
import com.app.myapplication.ui.components.CircleIconButton
import com.app.myapplication.ui.components.InfoBanner
import com.app.myapplication.ui.components.MetalPassCard
import com.app.myapplication.ui.components.Ms
import com.app.myapplication.ui.components.Stitch
import com.app.myapplication.ui.components.StitchBasicField
import com.app.myapplication.ui.components.StitchButton
import com.app.myapplication.ui.components.StitchButtonKind
import com.app.myapplication.ui.components.StitchDivider
import com.app.myapplication.ui.components.SurfaceCard
import com.app.myapplication.ui.localizedAuthError
import com.app.myapplication.ui.localizedValidationMessage
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.StitchType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------
// Shared Stitch auth kit: metal-pass hero, mode switch, grouped field card,
// obsidian submit pill, OR divider, social pills and bottom-local guest footer.
// ---------------------------------------------------------------------------

@Composable
private fun AuthBrandTile() {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(shape)
            .background(Stitch.card.copy(alpha = 0.10f))
            .border(1.dp, Stitch.card.copy(alpha = 0.10f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = AppIcons.Logo,
            contentDescription = null,
            tint = Stitch.card,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun AuthHeroCard(
    pill: String,
    title: String,
    subtitle: String,
    sample: @Composable () -> Unit
) {
    MetalPassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AuthBrandTile()
                Text(
                    text = stringResource(R.string.app_name),
                    style = StitchType.display(
                        size = 15.sp,
                        weight = FontWeight.Bold,
                        lineHeight = 20.sp,
                        tracking = (-0.1).sp
                    ),
                    color = Stitch.card
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Stitch.emeraldPill.copy(alpha = 0.15f))
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text(
                    text = pill,
                    style = StitchType.sans(11.sp, FontWeight.SemiBold, lineHeight = 15.sp, tabular = true),
                    color = Stitch.emeraldPill,
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.size(16.dp))
        Text(
            text = title,
            style = StitchType.display(
                size = 24.sp,
                weight = FontWeight.ExtraBold,
                lineHeight = 30.sp,
                tracking = (-0.4).sp
            ),
            color = Stitch.card,
            maxLines = 2
        )
        Spacer(Modifier.size(4.dp))
        Text(
            text = subtitle,
            style = StitchType.sans(12.5.sp, FontWeight.Normal, lineHeight = 17.sp),
            color = Stitch.card.copy(alpha = 0.65f),
            maxLines = 3
        )
        Spacer(Modifier.size(16.dp))
        sample()
    }
}

@Composable
private fun AuthHeroSampleRow(
    tile: @Composable () -> Unit,
    name: String,
    meta: String,
    trailing: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Stitch.card.copy(alpha = 0.07f))
            .border(1.dp, Stitch.card.copy(alpha = 0.08f), shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        tile()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = StitchType.sans(12.5.sp, FontWeight.SemiBold, lineHeight = 17.sp),
                color = Stitch.card,
                maxLines = 1
            )
            Text(
                text = meta,
                style = StitchType.sans(10.5.sp, FontWeight.Normal, lineHeight = 14.sp, tabular = true),
                color = Stitch.card.copy(alpha = 0.60f),
                maxLines = 1
            )
        }
        trailing()
    }
}

@Composable
private fun AuthHeroSampleTile(
    container: androidx.compose.ui.graphics.Color,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(container),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Auth screen frame: canvas backdrop, 460dp phone column, scrollable hero and
 * form, bottom-docked footer (mock `justify-between`), safe-area + IME aware.
 */
@Composable
private fun AuthScreenFrame(
    pill: String,
    title: String,
    subtitle: String,
    sample: @Composable () -> Unit,
    footer: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Stitch.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 460.dp)
                    .padding(horizontal = Layout.edge)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    Spacer(Modifier.size(8.dp))
                    AuthHeroCard(pill = pill, title = title, subtitle = subtitle, sample = sample)
                    Spacer(Modifier.size(4.dp))
                    Spacer(Modifier.size(12.dp))
                    content()
                    Spacer(Modifier.size(28.dp))
                }
                footer()
            }
        }
    }
}

@Composable
private fun AuthModeSwitch(
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val labels = listOf(
        stringResource(R.string.auth_signin),
        stringResource(R.string.auth_create_account)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(Stitch.track)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val active = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .then(
                        if (active) {
                            Modifier
                                .shadow(1.dp, CircleShape, ambientColor = Stitch.shadowTint, spotColor = Stitch.shadowTint)
                                .background(Stitch.card)
                        } else {
                            Modifier
                        }
                    )
                    .clickable(role = Role.Tab) { if (!active) onSelect(index) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = StitchType.sans(
                        size = 13.sp,
                        weight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                        lineHeight = 17.sp
                    ),
                    color = if (active) Stitch.ink else Stitch.slate,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AuthFieldRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    errorText: String? = null,
    enabled: Boolean = true,
    verticalPadding: Dp = 12.dp,
    labelTrailing: (@Composable () -> Unit)? = null,
    password: Boolean = false
) {
    var revealed by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = verticalPadding),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = StitchType.sans(11.sp, FontWeight.SemiBold, lineHeight = 14.sp),
                color = Stitch.slate
            )
            if (labelTrailing != null) labelTrailing()
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StitchBasicField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                placeholder = placeholder,
                style = StitchType.sans(14.5.sp, FontWeight.Medium, lineHeight = 20.sp),
                singleLine = true,
                enabled = enabled,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                visualTransformation = if (password && !revealed) {
                    PasswordVisualTransformation()
                } else {
                    VisualTransformation.None
                }
            )
            if (password) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(enabled = enabled, role = Role.Button) { revealed = !revealed }
                        .padding(3.dp)
                ) {
                    Icon(
                        imageVector = if (revealed) Ms.VisibilityOff else Ms.Visibility,
                        contentDescription = stringResource(
                            if (revealed) R.string.hide_label else R.string.show_label
                        ),
                        tint = Stitch.slate,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        if (errorText != null) {
            Text(
                text = errorText,
                style = StitchType.sans(11.sp, FontWeight.Medium, lineHeight = 14.sp),
                color = Stitch.crimsonInk,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun AuthSubmitButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean,
    loading: Boolean,
    modifier: Modifier = Modifier
) {
    StitchButton(
        label = label,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        kind = StitchButtonKind.OBSIDIAN,
        enabled = enabled,
        loading = loading,
        textSize = 14.5.sp,
        height = 48.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    )
}

@Composable
private fun AuthDividerLabel() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier
                .weight(1f)
                .height(Layout.hairline)
                .background(Stitch.hairline)
        )
        Text(
            text = stringResource(R.string.auth_or_label).uppercase(),
            style = StitchType.sans(11.sp, FontWeight.SemiBold, lineHeight = 14.sp, tracking = 0.8.sp),
            color = Stitch.slate
        )
        Box(
            Modifier
                .weight(1f)
                .height(Layout.hairline)
                .background(Stitch.hairline)
        )
    }
}

@Composable
private fun AuthSocialPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leading: @Composable () -> Unit
) {
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .shadow(1.dp, CircleShape, ambientColor = Stitch.shadowTint, spotColor = Stitch.shadowTint)
            .clip(CircleShape)
            .background(Stitch.card)
            .border(1.dp, Stitch.hairline, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        leading()
        Spacer(Modifier.size(8.dp))
        Text(
            text = label,
            style = StitchType.sans(13.sp, FontWeight.SemiBold, lineHeight = 17.sp),
            color = Stitch.ink,
            maxLines = 1
        )
    }
}

@Composable
private fun AuthSocialRow(
    enabled: Boolean,
    onGoogle: () -> Unit,
    onBiometrics: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AuthSocialPill(
            label = stringResource(R.string.auth_google_label),
            onClick = onGoogle,
            modifier = Modifier.weight(1f),
            enabled = enabled,
            leading = {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Stitch.canvas),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "G",
                        style = StitchType.display(11.sp, FontWeight.ExtraBold, lineHeight = 13.sp),
                        color = Stitch.ink
                    )
                }
            }
        )
        AuthSocialPill(
            label = stringResource(R.string.auth_biometrics),
            onClick = onBiometrics,
            modifier = Modifier.weight(1f),
            enabled = enabled,
            leading = {
                Icon(
                    imageVector = Ms.Fingerprint,
                    contentDescription = null,
                    tint = Stitch.emeraldInk,
                    modifier = Modifier.size(19.dp)
                )
            }
        )
    }
}

@Composable
private fun AuthGuestFooter(onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Stitch.card.copy(alpha = 0.60f))
            .border(1.dp, Stitch.hairline, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Ms.Smartphone,
            contentDescription = null,
            tint = Stitch.slate,
            modifier = Modifier.size(19.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.auth_guest_title),
                style = StitchType.sans(13.sp, FontWeight.SemiBold, lineHeight = 17.sp),
                color = Stitch.ink,
                maxLines = 1
            )
            Text(
                text = stringResource(R.string.auth_guest_sub),
                style = StitchType.sans(11.sp, FontWeight.Normal, lineHeight = 15.sp),
                color = Stitch.slate,
                maxLines = 1
            )
        }
        Icon(
            imageVector = Ms.ArrowForward,
            contentDescription = null,
            tint = Stitch.slate,
            modifier = Modifier.size(18.dp)
        )
    }
}

/** Auth failures hold typed codes and are always resolved through [localizedAuthError]. */
@Composable
private fun AuthErrorBanner(message: String?) {
    val text = localizedAuthError(message) ?: return
    InfoBanner(
        text = text,
        icon = Ms.Error,
        container = Stitch.crimsonPill,
        content = Stitch.crimsonInk
    )
}

@Composable
private fun SignInHeroSample() {
    AuthHeroSampleRow(
        tile = {
            AuthHeroSampleTile(container = Stitch.crimson) {
                Text(
                    text = stringResource(R.string.auth_hero_sample_name).take(1),
                    style = StitchType.display(11.sp, FontWeight.ExtraBold, lineHeight = 14.sp),
                    color = Stitch.card
                )
            }
        },
        name = stringResource(R.string.auth_hero_sample_name),
        meta = stringResource(R.string.auth_hero_sample_meta),
        trailing = {
            Text(
                text = stringResource(R.string.auth_hero_sample_amount),
                style = StitchType.sans(13.sp, FontWeight.Bold, lineHeight = 17.sp, tabular = true),
                color = Stitch.card
            )
        }
    )
}

@Composable
private fun SignUpHeroSample() {
    AuthHeroSampleRow(
        tile = {
            AuthHeroSampleTile(container = Stitch.emeraldInk) {
                Icon(
                    imageVector = Ms.NotificationsActive,
                    contentDescription = null,
                    tint = Stitch.card,
                    modifier = Modifier.size(15.dp)
                )
            }
        },
        name = stringResource(R.string.auth_hero_trial_name),
        meta = stringResource(R.string.auth_hero_trial_meta),
        trailing = {
            Text(
                text = stringResource(R.string.auth_hero_trial_value),
                style = StitchType.sans(11.5.sp, FontWeight.Bold, lineHeight = 15.sp),
                color = Stitch.emeraldPill
            )
        }
    )
}

@Composable
private fun AuthForgotLink(onClick: () -> Unit) {
    Text(
        text = stringResource(R.string.auth_forgot),
        style = StitchType.sans(11.sp, FontWeight.SemiBold, lineHeight = 14.sp),
        color = Stitch.emeraldInk,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(role = Role.Button, onClick = onClick)
    )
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
    onBack: () -> Unit = {},
) {
    var email by rememberSaveable { mutableStateOf("nitish.rao@gmail.com") }
    var password by rememberSaveable { mutableStateOf("renewals12") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var serverError by remember { mutableStateOf<String?>(null) }
    val emailErr = if (submitted) Validation.validateEmail(email) else null
    val passErr = if (submitted) Validation.validatePassword(password) else null
    val emailErrText = localizedValidationMessage(emailErr)
    val passErrText = localizedValidationMessage(passErr)

    val scope = rememberCoroutineScope()
    val complete: () -> Unit = {
        scope.launch {
            vm.settings.setOnboardingDone(true)
            onDone()
        }
    }
    val google: () -> Unit = {
        serverError = null
        if (vm.canUseGoogle) {
            busy = true
            vm.signInWithGoogle { r ->
                busy = false
                when (r) {
                    is AuthResult.Success -> complete()
                    is AuthResult.Failure -> serverError = r.code
                }
            }
        } else {
            complete()
        }
    }
    val submit: () -> Unit = {
        submitted = true
        serverError = null
        if (Validation.validateEmail(email) == null && Validation.validatePassword(password) == null) {
            busy = true
            vm.signIn(email, password) { r ->
                busy = false
                when (r) {
                    is AuthResult.Success -> complete()
                    is AuthResult.Failure -> serverError = r.code
                }
            }
        }
    }

    AuthScreenFrame(
        pill = stringResource(R.string.auth_hero_saved_pill),
        title = stringResource(R.string.auth_hero_signin_title),
        subtitle = stringResource(R.string.auth_hero_signin_sub),
        sample = { SignInHeroSample() },
        footer = { AuthGuestFooter(onClick = complete) }
    ) {
        AuthModeSwitch(
            selectedIndex = 0,
            onSelect = { index -> if (index == 1) onSignUp() }
        )
        Spacer(Modifier.size(16.dp))
        SurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(0.dp)
        ) {
            AuthFieldRow(
                label = stringResource(R.string.email_label),
                value = email,
                onValueChange = { email = it; serverError = null },
                placeholder = stringResource(R.string.email_placeholder),
                keyboardType = KeyboardType.Email,
                errorText = emailErrText,
                enabled = !busy,
                verticalPadding = 12.dp
            )
            StitchDivider()
            AuthFieldRow(
                label = stringResource(R.string.password_label),
                value = password,
                onValueChange = { password = it; serverError = null },
                placeholder = stringResource(R.string.password_placeholder),
                keyboardType = KeyboardType.Password,
                errorText = passErrText,
                enabled = !busy,
                verticalPadding = 12.dp,
                labelTrailing = { AuthForgotLink(onClick = onForgot) },
                password = true
            )
        }
        Spacer(Modifier.size(14.dp))
        if (serverError != null) {
            AuthErrorBanner(serverError)
            Spacer(Modifier.size(10.dp))
        }
        AuthSubmitButton(
            label = stringResource(R.string.auth_signin),
            onClick = submit,
            enabled = !busy,
            loading = busy
        )
        Spacer(Modifier.size(16.dp))
        AuthDividerLabel()
        Spacer(Modifier.size(16.dp))
        AuthSocialRow(
            enabled = !busy,
            onGoogle = google,
            onBiometrics = complete
        )
    }
}

@Composable
fun SignUpScreen(
    vm: AppViewModel,
    onBackToSignIn: () -> Unit,
    onDone: () -> Unit,
) {
    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var serverError by remember { mutableStateOf<String?>(null) }
    var showOnboarding by rememberSaveable { mutableStateOf(false) }
    val emailErr = if (submitted) Validation.validateEmail(email) else null
    val passErr = if (submitted) Validation.validatePassword(password) else null
    val emailErrText = localizedValidationMessage(emailErr)
    val passErrText = localizedValidationMessage(passErr)

    val scope = rememberCoroutineScope()
    val complete: () -> Unit = {
        scope.launch {
            vm.settings.setOnboardingDone(true)
            onDone()
        }
    }
    val finishSignUp: (LedgerDefaults?) -> Unit = { defaults ->
        scope.launch {
            if (defaults != null) {
                vm.settings.setDisplayName(defaults.displayName)
                vm.settings.setCurrency(defaults.currencyCode)
                vm.settings.setMonthlyBudgetMinor(defaults.monthlyBudgetMinor)
                vm.settings.setDefaultLeadDays(defaults.leadDays)
                val pin = vm.settings.pinHash.first()
                vm.settings.setAppLock(defaults.biometricLock, pin)
            }
            vm.settings.setOnboardingDone(true)
            onDone()
        }
    }
    val google: () -> Unit = {
        serverError = null
        if (vm.canUseGoogle) {
            busy = true
            vm.signInWithGoogle { r ->
                busy = false
                when (r) {
                    is AuthResult.Success -> complete()
                    is AuthResult.Failure -> serverError = r.code
                }
            }
        } else {
            complete()
        }
    }
    val submit: () -> Unit = {
        submitted = true
        serverError = null
        if (Validation.validateEmail(email) == null && Validation.validatePassword(password) == null) {
            busy = true
            vm.signUp(email, password) { r ->
                busy = false
                when (r) {
                    is AuthResult.Success -> showOnboarding = true
                    is AuthResult.Failure -> serverError = r.code
                }
            }
        }
    }

    AuthScreenFrame(
        pill = stringResource(R.string.auth_hero_sync_pill),
        title = stringResource(R.string.auth_hero_signup_title),
        subtitle = stringResource(R.string.auth_hero_signup_sub),
        sample = { SignUpHeroSample() },
        footer = { AuthGuestFooter(onClick = complete) }
    ) {
        AuthModeSwitch(
            selectedIndex = 1,
            onSelect = { index -> if (index == 0) onBackToSignIn() }
        )
        Spacer(Modifier.size(16.dp))
        SurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(0.dp)
        ) {
            AuthFieldRow(
                label = stringResource(R.string.full_name_label),
                value = fullName,
                onValueChange = { fullName = it },
                placeholder = stringResource(R.string.auth_name_placeholder),
                enabled = !busy,
                verticalPadding = 10.dp
            )
            StitchDivider()
            AuthFieldRow(
                label = stringResource(R.string.email_label),
                value = email,
                onValueChange = { email = it; serverError = null },
                placeholder = stringResource(R.string.email_placeholder),
                keyboardType = KeyboardType.Email,
                errorText = emailErrText,
                enabled = !busy,
                verticalPadding = 10.dp
            )
            StitchDivider()
            AuthFieldRow(
                label = stringResource(R.string.password_label),
                value = password,
                onValueChange = { password = it; serverError = null },
                placeholder = stringResource(R.string.password_placeholder),
                keyboardType = KeyboardType.Password,
                errorText = passErrText,
                enabled = !busy,
                verticalPadding = 10.dp,
                password = true
            )
        }
        Spacer(Modifier.size(14.dp))
        if (serverError != null) {
            AuthErrorBanner(serverError)
            Spacer(Modifier.size(10.dp))
        }
        AuthSubmitButton(
            label = stringResource(R.string.auth_create_account),
            onClick = submit,
            enabled = !busy,
            loading = busy
        )
        Spacer(Modifier.size(16.dp))
        AuthDividerLabel()
        Spacer(Modifier.size(16.dp))
        AuthSocialRow(
            enabled = !busy,
            onGoogle = google,
            onBiometrics = complete
        )
    }

    if (showOnboarding) {
        OnboardingCard(
            initialName = fullName.ifBlank { "Nitish Rao" },
            onDismiss = {
                showOnboarding = false
                finishSignUp(null)
            },
            onSave = { defaults ->
                showOnboarding = false
                finishSignUp(defaults)
            }
        )
    }
}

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Stitch.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Layout.edge),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
            ) {
                Spacer(Modifier.size(8.dp))
                CircleIconButton(
                    icon = Ms.ArrowBack,
                    contentDescription = stringResource(R.string.back_label),
                    onClick = onBack
                )
                Spacer(Modifier.size(20.dp))
                Text(
                    text = stringResource(R.string.reset_title),
                    style = StitchType.display(
                        size = 24.sp,
                        weight = FontWeight.ExtraBold,
                        lineHeight = 30.sp,
                        tracking = (-0.4).sp
                    ),
                    color = Stitch.ink,
                    maxLines = 2
                )
                Spacer(Modifier.size(4.dp))
                Text(
                    text = stringResource(R.string.reset_body),
                    style = StitchType.sans(12.5.sp, FontWeight.Normal, lineHeight = 17.sp),
                    color = Stitch.slate
                )
                Spacer(Modifier.size(20.dp))
                SurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    AuthFieldRow(
                        label = stringResource(R.string.email_label),
                        value = email,
                        onValueChange = { email = it; serverError = null },
                        placeholder = stringResource(R.string.email_placeholder),
                        keyboardType = KeyboardType.Email,
                        errorText = emailErrText,
                        enabled = !busy,
                        verticalPadding = 12.dp
                    )
                }
                if (serverError != null) {
                    Spacer(Modifier.size(12.dp))
                    AuthErrorBanner(serverError)
                }
                Spacer(Modifier.size(14.dp))
                AuthSubmitButton(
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
                    enabled = !busy,
                    loading = busy
                )
                Spacer(Modifier.size(28.dp))
            }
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
            icon = Ms.CheckCircle
        )
    }
}
