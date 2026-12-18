package com.app.myapplication.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.app.myapplication.R
import com.app.myapplication.auth.AuthResult
import com.app.myapplication.domain.Validation

private val authFieldShape = RoundedCornerShape(14.dp)

@Composable
private fun DemoBanner(vm: AppViewModel) {
    if (vm.isStubAuth) {
        Surface(Modifier.fillMaxWidth().padding(bottom = 16.dp), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
            Text(
                stringResource(R.string.auth_demo_banner),
                Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }
}

@Composable
private fun FieldError(text: String?) {
    val localized = localizedValidationMessage(text)
    if (localized != null) {
        Spacer(Modifier.height(4.dp))
        Text(localized, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun AuthPasswordField(label: String, value: String, onChange: (String) -> Unit, error: String?) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value, onChange, label = { Text(label) }, singleLine = true, shape = authFieldShape,
        isError = error != null,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            TextButton(onClick = { visible = !visible }) { Text(stringResource(if (visible) R.string.hide_label else R.string.show_label)) }
        },
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary)
    )
    FieldError(error)
}

@Composable
fun SignInScreen(vm: AppViewModel, onSignUp: () -> Unit, onForgot: () -> Unit, onDone: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var serverError by remember { mutableStateOf<String?>(null) }
    val emailErr = if (submitted) Validation.validateEmail(email) else null
    val passErr = if (submitted) Validation.validatePassword(password) else null
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        DemoBanner(vm)
        Text(stringResource(R.string.app_name).uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.auth_welcome_back), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.auth_signin_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(email, { email = it; serverError = null }, label = { Text(stringResource(R.string.email_label)) }, singleLine = true, shape = authFieldShape, isError = emailErr != null, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary))
        FieldError(emailErr)
        Spacer(Modifier.height(16.dp))
        AuthPasswordField(stringResource(R.string.password_label), password, { password = it; serverError = null }, passErr)
        if (serverError != null) { Spacer(Modifier.height(10.dp)); Text(serverError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onForgot, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.auth_forgot)) }
        Spacer(Modifier.height(12.dp))
        Button(enabled = !busy, onClick = {
            submitted = true; serverError = null
            if (Validation.validateEmail(email) == null && Validation.validatePassword(password) == null) {
                busy = true
                vm.signIn(email, password) { r -> busy = false; when (r) { is AuthResult.Success -> onDone(); is AuthResult.Failure -> serverError = r.message } }
            }
        }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = com.app.myapplication.ui.theme.AppCardShapes.button) {
            if (busy) CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.height(20.dp)) else Text(stringResource(R.string.auth_signin))
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onSignUp, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.auth_create_account_link)) }
        if (vm.canUseGoogle) {
            Spacer(Modifier.height(10.dp))
            androidx.compose.material3.OutlinedButton(
                enabled = !busy,
                onClick = {
                    busy = true; serverError = null
                    vm.signInWithGoogle { r -> busy = false; when (r) { is AuthResult.Success -> onDone(); is AuthResult.Failure -> serverError = r.message } }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = com.app.myapplication.ui.theme.AppCardShapes.button
            ) { Text(stringResource(R.string.auth_continue_google), style = MaterialTheme.typography.labelLarge) }
        }
    }
}

@Composable
fun SignUpScreen(vm: AppViewModel, onBackToSignIn: () -> Unit, onDone: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var serverError by remember { mutableStateOf<String?>(null) }
    val emailErr = if (submitted) Validation.validateEmail(email) else null
    val passErr = if (submitted) Validation.validatePassword(password) else null
    val confirmErr = if (submitted) Validation.validatePasswordConfirmation(password, confirm) else null
    val strengthRes = when { password.isEmpty() -> null; password.length < 10 -> R.string.strength_weak; password.length < 14 -> R.string.strength_fair; else -> R.string.strength_good }
    val strengthColor = when (strengthRes) { R.string.strength_weak -> MaterialTheme.colorScheme.error; R.string.strength_fair -> MaterialTheme.colorScheme.tertiary; else -> MaterialTheme.colorScheme.primary }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackToSignIn) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back_label)) }
        }
        DemoBanner(vm)
        Text(stringResource(R.string.app_name).uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.create_account_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.signup_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(email, { email = it; serverError = null }, label = { Text(stringResource(R.string.email_label)) }, singleLine = true, shape = authFieldShape, isError = emailErr != null, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary))
        FieldError(emailErr)
        Spacer(Modifier.height(16.dp))
        AuthPasswordField(stringResource(R.string.password_label), password, { password = it; serverError = null }, passErr)
        if (strengthRes != null) { Spacer(Modifier.height(4.dp)); Text(stringResource(R.string.strength_label, stringResource(strengthRes)), style = MaterialTheme.typography.bodySmall, color = strengthColor) }
        Spacer(Modifier.height(16.dp))
        AuthPasswordField(stringResource(R.string.confirm_password_label), confirm, { confirm = it; serverError = null }, confirmErr)
        if (serverError != null) { Spacer(Modifier.height(10.dp)); Text(serverError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.height(20.dp))
        Button(enabled = !busy, onClick = {
            submitted = true; serverError = null
            if (Validation.validateEmail(email) == null && Validation.validatePassword(password) == null && Validation.validatePasswordConfirmation(password, confirm) == null) {
                busy = true
                vm.signUp(email, password) { r -> busy = false; when (r) { is AuthResult.Success -> onDone(); is AuthResult.Failure -> serverError = r.message } }
            }
        }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = com.app.myapplication.ui.theme.AppCardShapes.button) {
            if (busy) CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.height(20.dp)) else Text(stringResource(R.string.create_account_title))
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onBackToSignIn, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.already_have_account)) }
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
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back_label)) }
        }
        DemoBanner(vm)
        Text(stringResource(R.string.app_name).uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.reset_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.reset_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(email, { email = it; serverError = null }, label = { Text(stringResource(R.string.email_label)) }, singleLine = true, shape = authFieldShape, isError = emailErr != null, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary))
        FieldError(emailErr)
        if (serverError != null) { Spacer(Modifier.height(10.dp)); Text(serverError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.height(20.dp))
        Button(enabled = !busy, onClick = {
            submitted = true; serverError = null
            if (Validation.validateEmail(email) == null) {
                busy = true
                vm.sendPasswordReset(email) { r -> busy = false; when (r) { is AuthResult.Success -> { sentTo = r.user.email ?: email; showDialog = true }; is AuthResult.Failure -> serverError = r.message } }
            }
        }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = com.app.myapplication.ui.theme.AppCardShapes.button) {
            if (busy) CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.height(20.dp)) else Text(stringResource(R.string.send_reset_link))
        }
    }
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(stringResource(R.string.check_inbox_title)) },
            text = { Text(if (vm.isStubAuth) stringResource(R.string.reset_demo_body, sentTo) else stringResource(R.string.reset_sent_body, sentTo)) },
            confirmButton = { TextButton(onClick = { showDialog = false; onBack() }) { Text(stringResource(R.string.ok_label)) } }
        )
    }
}
