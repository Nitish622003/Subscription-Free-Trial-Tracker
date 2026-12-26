package com.app.myapplication.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.app.myapplication.R
import com.app.myapplication.auth.AuthErrorCodes
import com.app.myapplication.security.PinHasher
import com.app.myapplication.security.canUseBiometric
import com.app.myapplication.security.showBiometricPrompt
import com.app.myapplication.ui.components.AppButton
import com.app.myapplication.ui.components.AppButtonStyle
import com.app.myapplication.ui.components.AppCard
import com.app.myapplication.ui.components.AppTextField
import com.app.myapplication.ui.components.BrandMark
import com.app.myapplication.ui.components.IconTile
import com.app.myapplication.ui.components.InfoBanner
import com.app.myapplication.ui.components.Ms
import com.app.myapplication.ui.components.Overline
import com.app.myapplication.ui.components.Stitch
import com.app.myapplication.ui.components.StitchBody
import com.app.myapplication.ui.localizedAuthError
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.StitchType

/**
 * Shown on cold start when app lock is enabled, in the Stitch language: canvas
 * backdrop, centered BrandMark, squircle card with emerald biometric action and
 * PIN fallback. Biometric/device credential is preferred; a PIN (if set) is the
 * fallback. [onUnlocked] is called only after a successful check.
 *
 * Safe-area, IME and small-screen aware; biometric error text is always a typed code
 * resolved through [localizedAuthError], never raw platform text.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun LockScreen(
    activity: FragmentActivity,
    pinHash: String,
    onUnlocked: () -> Unit,
) {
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
                    onError = { code -> biometricError = code }
                )
            } catch (e: Exception) {
                // Never surface raw platform error text; use the typed failure code.
                biometricError = AuthErrorCodes.BIOMETRIC_FAILED
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Stitch.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Layout.edge, vertical = Spacing.xxl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BrandMark(size = 64)
                Spacer(Modifier.height(Spacing.lg))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    IconTile(
                        icon = Ms.Lock,
                        container = Stitch.emeraldPill,
                        content = Stitch.emeraldInk,
                        size = Layout.touchTarget
                    )
                    Overline(text = stringResource(R.string.app_name))
                }
                Spacer(Modifier.height(Spacing.md))
                Text(
                    text = stringResource(R.string.app_lock_title),
                    style = StitchType.display(
                        size = 26.sp,
                        weight = FontWeight.ExtraBold,
                        lineHeight = 32.sp,
                        tracking = (-0.5).sp
                    ),
                    color = Stitch.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(Spacing.xs))
                StitchBody(
                    text = stringResource(R.string.app_lock_subtitle),
                    size = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(Spacing.lg))
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    if (biometricOk) {
                        AppButton(
                            label = stringResource(R.string.app_lock_biometric),
                            onClick = launchBiometric,
                            modifier = Modifier.fillMaxWidth(),
                            icon = Ms.Fingerprint
                        )
                        if (biometricErrorText != null) {
                            Spacer(Modifier.height(Spacing.sm))
                            InfoBanner(
                                text = biometricErrorText,
                                icon = Ms.Error,
                                container = Stitch.crimsonPill,
                                content = Stitch.crimsonInk
                            )
                        }
                    }

                    if (pinHash.isNotBlank()) {
                        if (biometricOk) {
                            Spacer(Modifier.height(Spacing.md))
                            Text(
                                text = stringResource(R.string.app_lock_pin_hint),
                                style = RenewalTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            leadingIcon = Ms.Lock,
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
