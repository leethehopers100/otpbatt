package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CautionAmber100
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.ChargeEmerald100
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.MonoFontFamily
import com.example.util.EmployerSecurityManager

private enum class EmployerAuthStep {
    SETUP,
    LOGIN,
    FORGOT_SEND,
    FORGOT_RESET
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmployerAuthDialog(
    branchName: String,
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val usingDefaultPassword = remember {
        EmployerSecurityManager.ensureDefaultPassword(context)
        EmployerSecurityManager.isUsingDefaultPassword(context)
    }
    var step by remember {
        mutableStateOf(EmployerAuthStep.LOGIN)
    }

    var passwordInput by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var whatsappInput by remember { mutableStateOf(EmployerSecurityManager.getWhatsAppNumber(context)) }
    var recoveryCodeInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }

    val configuredWa = EmployerSecurityManager.getWhatsAppNumber(context)

    fun copyToClipboard(text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Employer Password", text))
        Toast.makeText(context, "Password copied", Toast.LENGTH_SHORT).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = when (step) {
                    EmployerAuthStep.FORGOT_SEND, EmployerAuthStep.FORGOT_RESET -> Icons.Rounded.LockReset
                    else -> Icons.Rounded.Lock
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                when (step) {
                    EmployerAuthStep.SETUP -> "Set Up Employer Lock"
                    EmployerAuthStep.LOGIN -> "Employer Password"
                    EmployerAuthStep.FORGOT_SEND -> "Forgot Password"
                    EmployerAuthStep.FORGOT_RESET -> "Reset Employer Password"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (step) {
                    EmployerAuthStep.SETUP -> {
                        Text(
                            text = "Create a password to protect employer analytics, WhatsApp recovery, and reset settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it; errorMsg = null },
                            label = { Text("New Password (min 4 chars)") },
                            singleLine = true,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                Row {
                                    if (passwordInput.isNotEmpty()) {
                                        IconButton(onClick = { copyToClipboard(passwordInput) }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy password", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (showPassword) "Hide password" else "Show password"
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("employer_setup_password_input")
                        )
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it; errorMsg = null },
                            label = { Text("Confirm Password") },
                            singleLine = true,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("employer_setup_confirm_input")
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val gen = EmployerSecurityManager.generatePassword(
                                        length = 6,
                                        includeUppercase = false,
                                        includeLowercase = false,
                                        includeNumbers = true,
                                        includeSymbols = false
                                    )
                                    passwordInput = gen
                                    confirmPassword = gen
                                    showPassword = true
                                    errorMsg = null
                                },
                                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Generate 6-PIN") }
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val gen = EmployerSecurityManager.generatePassword(
                                        length = 10,
                                        includeUppercase = true,
                                        includeLowercase = true,
                                        includeNumbers = true,
                                        includeSymbols = true
                                    )
                                    passwordInput = gen
                                    confirmPassword = gen
                                    showPassword = true
                                    errorMsg = null
                                },
                                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Generate Strong") }
                            )
                        }
                        HorizontalDivider()
                        OutlinedTextField(
                            value = whatsappInput,
                            onValueChange = { whatsappInput = it; errorMsg = null },
                            label = { Text("Employer WhatsApp Number (for recovery)") },
                            placeholder = { Text("e.g. 0123456789") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("employer_setup_whatsapp_input")
                        )
                    }

                    EmployerAuthStep.LOGIN -> {
                        Text(
                            text = "Enter your employer password to access analytics, working hours, payroll, and reset settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (usingDefaultPassword) {
                            Surface(
                                color = CautionAmber100.copy(alpha = 0.75f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Default password: ${EmployerSecurityManager.DEFAULT_PASSWORD} (you can change it in Security tab)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CautionAmber600,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it; errorMsg = null },
                            label = { Text("Employer Password") },
                            singleLine = true,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showPassword) "Hide password" else "Show password"
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("employer_login_password_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    errorMsg = null
                                    infoMsg = null
                                    step = if (EmployerSecurityManager.hasPendingRecoveryCode(context)) {
                                        EmployerAuthStep.FORGOT_RESET
                                    } else {
                                        EmployerAuthStep.FORGOT_SEND
                                    }
                                },
                                modifier = Modifier.testTag("employer_forgot_password_button")
                            ) {
                                Text("Forgot Password?")
                            }
                        }
                    }

                    EmployerAuthStep.FORGOT_SEND -> {
                        if (configuredWa.isBlank()) {
                            Surface(
                                color = CautionAmber100,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No employer WhatsApp number is saved yet. Sign in with your password to add a recovery WhatsApp number inside Employer Settings.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CautionAmber600,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            Text(
                                text = "Send a 6-digit recovery code to your registered employer WhatsApp number:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                color = ChargeEmerald100.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ChargeEmerald600.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Chat,
                                        contentDescription = null,
                                        tint = ChargeEmerald600
                                    )
                                    Text(
                                        text = EmployerSecurityManager.maskPhoneNumber(configuredWa),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = ChargeEmerald600
                                    )
                                }
                            }
                            Text(
                                text = "Valid for 15 minutes. After opening WhatsApp, enter the 6-digit code to set a new password.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (EmployerSecurityManager.hasPendingRecoveryCode(context)) {
                                TextButton(onClick = { step = EmployerAuthStep.FORGOT_RESET }) {
                                    Text("I already have the recovery code")
                                }
                            }
                        }
                    }

                    EmployerAuthStep.FORGOT_RESET -> {
                        Text(
                            text = "Enter the 6-digit code from your WhatsApp message and choose a new password.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = recoveryCodeInput,
                            onValueChange = { recoveryCodeInput = it.filter(Char::isDigit).take(6); errorMsg = null },
                            label = { Text("6-Digit Recovery Code") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("employer_recovery_code_input")
                        )
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it; errorMsg = null },
                            label = { Text("New Password") },
                            singleLine = true,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showPassword) "Hide password" else "Show password"
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("employer_reset_new_password_input")
                        )
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it; errorMsg = null },
                            label = { Text("Confirm New Password") },
                            singleLine = true,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = {
                                val gen = EmployerSecurityManager.generatePassword(length = 8)
                                passwordInput = gen
                                confirmPassword = gen
                                showPassword = true
                                copyToClipboard(gen)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generate & Copy Password")
                        }
                    }
                }

                if (infoMsg != null) {
                    Surface(
                        color = ChargeEmerald100,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = infoMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = ChargeEmerald600,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (errorMsg != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    when (step) {
                        EmployerAuthStep.FORGOT_SEND, EmployerAuthStep.FORGOT_RESET -> {
                            errorMsg = null
                            infoMsg = null
                            step = EmployerAuthStep.LOGIN
                        }
                        else -> onDismiss()
                    }
                }
            ) {
                Text(
                    if (step == EmployerAuthStep.FORGOT_SEND || step == EmployerAuthStep.FORGOT_RESET) "Back" else "Cancel"
                )
            }
        },
        confirmButton = {
            when (step) {
                EmployerAuthStep.SETUP -> Button(
                    onClick = {
                        when {
                            passwordInput.trim().length < 4 -> errorMsg = "Password must be at least 4 characters."
                            passwordInput.trim() != confirmPassword.trim() -> errorMsg = "Passwords do not match."
                            else -> {
                                val waResult = if (whatsappInput.isNotBlank()) {
                                    EmployerSecurityManager.setWhatsAppNumber(context, whatsappInput)
                                } else Result.success("")
                                waResult.onFailure {
                                    errorMsg = it.message
                                    return@Button
                                }
                                EmployerSecurityManager.setPassword(context, passwordInput)
                                    .onSuccess { onUnlocked() }
                                    .onFailure { errorMsg = it.message }
                            }
                        }
                    },
                    modifier = Modifier.testTag("employer_setup_save_button")
                ) {
                    Text("Save & Enter")
                }

                EmployerAuthStep.LOGIN -> Button(
                    onClick = {
                        if (EmployerSecurityManager.verifyPassword(context, passwordInput)) {
                            onUnlocked()
                        } else {
                            errorMsg = "Incorrect password. Try again or tap Forgot Password."
                        }
                    },
                    modifier = Modifier.testTag("employer_login_button")
                ) {
                    Text("Unlock")
                }

                EmployerAuthStep.FORGOT_SEND -> Button(
                    enabled = configuredWa.isNotBlank(),
                    onClick = {
                        val code = EmployerSecurityManager.createRecoveryCode(context)
                        EmployerSecurityManager.openWhatsAppRecovery(
                            context = context,
                            phoneNumber = configuredWa,
                            branchName = branchName,
                            recoveryCode = code
                        ).onSuccess {
                            errorMsg = null
                            infoMsg = "Recovery code prepared in WhatsApp."
                            passwordInput = ""
                            confirmPassword = ""
                            recoveryCodeInput = ""
                            step = EmployerAuthStep.FORGOT_RESET
                        }.onFailure { err ->
                            errorMsg = err.message ?: "Unable to open WhatsApp."
                        }
                    },
                    modifier = Modifier.testTag("employer_send_wa_recovery_button")
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open WhatsApp")
                }

                EmployerAuthStep.FORGOT_RESET -> Button(
                    onClick = {
                        when {
                            recoveryCodeInput.length != 6 -> errorMsg = "Enter the 6-digit recovery code."
                            passwordInput.trim().length < 4 -> errorMsg = "New password must be at least 4 characters."
                            passwordInput.trim() != confirmPassword.trim() -> errorMsg = "Passwords do not match."
                            else -> {
                                EmployerSecurityManager.verifyAndResetWithRecoveryCode(
                                    context = context,
                                    code = recoveryCodeInput,
                                    newPassword = passwordInput
                                ).onSuccess {
                                    Toast.makeText(context, "Password reset successfully", Toast.LENGTH_SHORT).show()
                                    onUnlocked()
                                }.onFailure { err ->
                                    errorMsg = err.message ?: "Could not reset password."
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("employer_confirm_reset_password_button")
                ) {
                    Text("Reset & Unlock")
                }
            }
        }
    )
}
