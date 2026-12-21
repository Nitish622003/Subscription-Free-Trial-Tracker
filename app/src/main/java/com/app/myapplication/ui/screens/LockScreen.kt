package com.app.myapplication.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.app.myapplication.R
import com.app.myapplication.security.PinHasher
import com.app.myapplication.security.canUseBiometric
import com.app.myapplication.security.showBiometricPrompt
import com.app.myapplication.ui.design.components.AppButton
import com.app.myapplication.ui.design.components.AppButtonStyle
import com.app.myapplication.ui.design.components.AppTextField
import com.app.myapplication.ui.design.components.BrandMark
import com.app.myapplication.ui.design.components.InfoBanner
import com.app.myapplication.ui.design.effects.GlassCard
import com.app.myapplication.ui.design.effects.HeroSurface
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.toColor
import com.app.myapplication.ui.localizedAuthError

/**
 * Shown on cold start when app lock is enabled. Biometric/device credential is preferred;
 * a PIN (if set) is the fallback. [onUnlocked] is called only after a successful check.
 *
 * Transparent over the root aurora backdrop; safe-area, IME and small-screen aware.
 */
@Composable
fun LockScreen(
    activity: FragmentActivity,
    pinHash: String,
    onUnlocked: () -> Unit
) {
    val tokens = AppTheme.tokens
    val shapes = AppTheme.shapes
    var pin by remember { mutableStateOf("") }
    var pinErrorRes by remember { mutableStateOf<Int?>(null) }
    var attempts by remember { mutableStateOf(0) }
    var biometricError by remember { mutableStateOf<String?>(null) }
    val biometricOk = canUseBiometric(activity)
    val pinErrorText = if (pinErrorRes != null) stringResource(pinErrorRes!!) else null
    val biometricErrorText = localizedAuthError(biometricError)
    val promptTitle = stringResource(R.string.app_lock_title_prompt)
    val promptSubtitle = stringResource(R.string.app_lock_subtitle_prompt)

    val launchBiometric: () -> Unit = {
        biometricError = null
        pinErrorRes = null
        // Guard against the activity being torn down while the prompt is requested.
        if (!activity.isFinishing && !activity.isDestroyed) {
            try {
                showBiometricPrompt(
                    activity = activity,
                    title = promptTitle,
                    subtitle = promptSubtitle,
                    onSuccess = onUnlocked,
                    onError = { message -> biometricError = message }
                )
            } catch (e: Exception) {
                // Never surface the raw platform error text; mapped through localizedAuthError.
                biometricError = e.message ?: ""
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl, vertical = Spacing.xxl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 440.dp)) {
                BrandMark(size = 64)
                Spacer(Modifier.height(Spacing.lg))

                HeroSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = shapes.xlShape
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.xl)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(shapes.lgShape)
                                    .background(tokens.onHero.toColor().copy(alpha = 0.14f), shapes.lgShape)
                                    .border(1.dp, tokens.onHero.toColor().copy(alpha = 0.24f), shapes.lgShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AppIcons.Lock,
                                    contentDescription = null,
                                    tint = tokens.onHero.toColor(),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.app_name).uppercase(),
                                style = AppTheme.type.overline,
                                color = tokens.onHeroMuted.toColor()
                            )
                        }
                        Spacer(Modifier.height(Spacing.lg))
                        Text(
                            text = stringResource(R.string.app_lock_title),
                            style = AppTheme.type.displayMedium,
                            color = tokens.onHero.toColor()
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(R.string.app_lock_subtitle),
                            style = AppTheme.type.bodyMedium,
                            color = tokens.onHeroMuted.toColor()
                        )
                    }
                }

                Spacer(Modifier.height(Spacing.lg))

                GlassCard(
                    hazeState = null,
                    modifier = Modifier.fillMaxWidth(),
                    shape = shapes.xlShape,
                    contentPadding = PaddingValues(Spacing.lg),
                    elevation = 10.dp
                ) {
                    if (biometricOk) {
                        AppButton(
                            label = stringResource(R.string.app_lock_biometric),
                            onClick = launchBiometric,
                            modifier = Modifier.fillMaxWidth(),
                            icon = AppIcons.Fingerprint
                        )
                        if (biometricErrorText != null) {
                            Spacer(Modifier.height(Spacing.sm))
                            InfoBanner(
                                text = biometricErrorText,
                                icon = AppIcons.AlertTriangle,
                                container = tokens.errorContainer.toColor(),
                                content = tokens.onErrorContainer.toColor()
                            )
                        }
                    }

                    if (pinHash.isNotBlank()) {
                        if (biometricOk) {
                            Spacer(Modifier.height(Spacing.md))
                            Text(
                                text = stringResource(R.string.app_lock_pin_hint),
                                style = AppTheme.type.bodySmall,
                                color = tokens.muted.toColor(),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(Spacing.sm))
                        }
                        AppTextField(
                            value = pin,
                            onValueChange = { raw ->
                                pin = raw.filter { it.isDigit() }.take(8)
                                pinErrorRes = null
                                biometricError = null
                            },
                            label = stringResource(R.string.app_lock_pin_label),
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = AppIcons.Lock,
                            isError = pinErrorText != null,
                            supportingText = pinErrorText,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            visualTransformation = PasswordVisualTransformation()
                        )
                        Spacer(Modifier.height(Spacing.md))
                        AppButton(
                            label = stringResource(R.string.app_lock_unlock),
                            onClick = {
                                if (PinHasher.verify(pin, pinHash)) {
                                    onUnlocked()
                                } else {
                                    val next = attempts + 1
                                    attempts = next
                                    pinErrorRes = if (next >= 5) R.string.app_lock_too_many else R.string.app_lock_incorrect
                                    biometricError = null
                                    pin = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            style = if (biometricOk) AppButtonStyle.TONAL else AppButtonStyle.PRIMARY
                        )
                    } else if (!biometricOk) {
                        AppButton(
                            label = stringResource(R.string.continue_label),
                            onClick = onUnlocked,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
