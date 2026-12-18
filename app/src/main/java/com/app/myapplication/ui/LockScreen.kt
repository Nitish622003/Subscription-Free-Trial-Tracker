package com.app.myapplication.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import com.app.myapplication.R
import com.app.myapplication.security.PinHasher
import com.app.myapplication.security.canUseBiometric
import com.app.myapplication.security.showBiometricPrompt

/**
 * Shown on cold start when app lock is enabled. Biometric/device credential is preferred;
 * a PIN (if set) is the fallback. [onUnlocked] is called only after a successful check.
 */
@Composable
fun LockScreen(
    activity: FragmentActivity,
    pinHash: String,
    onUnlocked: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var attempts by remember { mutableStateOf(0) }
    val biometricOk = canUseBiometric(activity)

    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 32.dp)) {
        Spacer(Modifier.height(40.dp))
        Text(stringResource(R.string.app_name).uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.app_lock_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.app_lock_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(28.dp))

        if (biometricOk) {
            Button(
                onClick = {
                    showBiometricPrompt(
                        activity,
                        title = activity.getString(R.string.app_lock_title_prompt),
                        subtitle = activity.getString(R.string.app_lock_subtitle_prompt),
                        onSuccess = onUnlocked,
                        onError = { e -> error = e }
                    )
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = com.app.myapplication.ui.theme.AppCardShapes.button
            ) { Text(stringResource(R.string.app_lock_biometric), style = MaterialTheme.typography.labelLarge) }
            Spacer(Modifier.height(16.dp))
        }

        if (pinHash.isNotBlank()) {
            if (biometricOk) {
                Text(stringResource(R.string.app_lock_pin_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
            }
            OutlinedTextField(
                pin, { pin = it.filter { c -> c.isDigit() }.take(8); error = "" },
                label = { Text(stringResource(R.string.app_lock_pin_label)) },
                singleLine = true,
                isError = error.isNotBlank(),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary)
            )
            if (error.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    if (PinHasher.verify(pin, pinHash)) {
                        onUnlocked()
                    } else {
                        attempts++
                        error = activity.getString(if (attempts >= 5) R.string.app_lock_too_many else R.string.app_lock_incorrect)
                        pin = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = com.app.myapplication.ui.theme.AppCardShapes.button
            ) { Text(stringResource(R.string.app_lock_unlock), style = MaterialTheme.typography.labelLarge) }
        } else if (!biometricOk) {
            TextButton(onClick = onUnlocked, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text(stringResource(R.string.continue_label)) }
        }
    }
}
