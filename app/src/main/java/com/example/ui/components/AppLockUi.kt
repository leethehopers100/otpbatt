package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import com.example.BuildConfig
import com.example.util.AppLockManager
import com.example.util.AppUpdateInfo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ChargeEmerald100
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.ScrapCrimson100
import com.example.ui.theme.ScrapCrimson600
import com.example.util.AppLockState

@Composable
fun AppLockedScreen(
    lockState: AppLockState,
    signedInEmail: String?,
    isSigningIn: Boolean,
    errorMessage: String?,
    onDeveloperSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    // Consume back press so users cannot dismiss the lock gate
    BackHandler {}

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0F1D),
                        Color(0xFF141B2D),
                        Color(0xFF241016)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color(0xFF111827).copy(alpha = 0.94f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, ScrapCrimson600.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .testTag("app_locked_gate")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Surface(
                        color = Color(0xFF0D1323),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.size(68.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_pb_logo),
                            contentDescription = stringResource(id = R.string.cd_app_logo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Surface(
                        color = ScrapCrimson600,
                        shape = CircleShape,
                        border = BorderStroke(2.dp, Color(0xFF111827)),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Application Locked",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    ),
                    textAlign = TextAlign.Center
                )

                Surface(
                    color = ScrapCrimson600.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ScrapCrimson600.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "ACCESS SUSPENDED",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = Color(0xFFFCA5A5),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Text(
                    text = lockState.lockMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )

                if (!signedInEmail.isNullOrBlank()) {
                    Text(
                        text = "Signed in: $signedInEmail",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.55f),
                        textAlign = TextAlign.Center
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        color = ScrapCrimson600.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFECACA),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                Button(
                    onClick = onDeveloperSignIn,
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0891B2),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("app_locked_developer_signin_button")
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Verifying...")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Developer Sign In",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (!signedInEmail.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = onSignOut,
                        enabled = !isSigningIn,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White.copy(alpha = 0.85f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("app_locked_signout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Switch Account / Sign Out")
                    }
                }
            }
        }
    }
}

@Composable
fun DeveloperLockedBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ScrapCrimson600,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("developer_locked_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "APP LOCKED FOR ALL DEVICES • Tap to manage",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}

@Composable
fun DevelopControlDialog(
    lockState: AppLockState,
    isDeveloper: Boolean,
    isUpdatingLock: Boolean,
    isPublishingUpdate: Boolean = false,
    onDismiss: () -> Unit,
    onToggleLock: (lock: Boolean, message: String) -> Unit,
    onPublishUpdate: (versionCode: Int, versionName: String, notes: String, url: String) -> Unit = { _, _, _, _ -> }
) {
    var messageInput by remember(lockState.lockMessage) {
        mutableStateOf(lockState.lockMessage)
    }
    var confirmLockStep by remember { mutableStateOf(false) }
    var showPublishForm by remember { mutableStateOf(false) }
    var versionCodeInput by remember(lockState.updateInfo.latestVersionCode) {
        mutableStateOf(
            (if (lockState.updateInfo.latestVersionCode > 0) lockState.updateInfo.latestVersionCode else BuildConfig.VERSION_CODE).toString()
        )
    }
    var versionNameInput by remember(lockState.updateInfo.latestVersionName) {
        mutableStateOf(lockState.updateInfo.latestVersionName.ifBlank { BuildConfig.VERSION_NAME })
    }
    var updateNotesInput by remember(lockState.updateInfo.updateNotes) {
        mutableStateOf(lockState.updateInfo.updateNotes)
    }
    var updateUrlInput by remember(lockState.updateInfo.updateUrl) {
        mutableStateOf(lockState.updateInfo.updateUrl)
    }
    var publishError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = if (lockState.isLocked) Icons.Rounded.Lock else Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = if (lockState.isLocked) ScrapCrimson600 else MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Develop Controls") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = if (lockState.isLocked) ScrapCrimson100 else ChargeEmerald100,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (lockState.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = if (lockState.isLocked) ScrapCrimson600 else ChargeEmerald600,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (lockState.isLocked) "STATUS: LOCKED (ALL DEVICES)" else "STATUS: ACTIVE (UNLOCKED)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (lockState.isLocked) ScrapCrimson600 else ChargeEmerald600
                            )
                        }
                        Text(
                            text = if (lockState.isLocked) {
                                "All other phones running PB are blocked instantly. Only the Developer account can open and unlock."
                            } else {
                                "All phones can currently use the app normally."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (lockState.isLocked) ScrapCrimson600 else ChargeEmerald600
                        )
                    }
                }

                if (isDeveloper) {
                    OutlinedTextField(
                        value = messageInput,
                        onValueChange = { messageInput = it.take(240) },
                        label = { Text("Lock Screen Message") },
                        minLines = 2,
                        maxLines = 4,
                        enabled = !isUpdatingLock,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("develop_lock_message_input")
                    )

                    if (lockState.isLocked) {
                        Button(
                            onClick = { onToggleLock(false, messageInput) },
                            enabled = !isUpdatingLock,
                            colors = ButtonDefaults.buttonColors(containerColor = ChargeEmerald600),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("develop_unlock_all_button")
                        ) {
                            if (isUpdatingLock) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Unlock All Devices", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else if (!confirmLockStep) {
                        Button(
                            onClick = { confirmLockStep = true },
                            enabled = !isUpdatingLock,
                            colors = ButtonDefaults.buttonColors(containerColor = ScrapCrimson600),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("develop_lock_all_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lock All Devices", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Surface(
                            color = ScrapCrimson100.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Confirm locking every phone immediately? Only your Developer Google account will be able to open and unlock.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ScrapCrimson600
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { confirmLockStep = false },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Cancel") }
                                    Button(
                                        onClick = {
                                            confirmLockStep = false
                                            onToggleLock(true, messageInput)
                                        },
                                        enabled = !isUpdatingLock,
                                        colors = ButtonDefaults.buttonColors(containerColor = ScrapCrimson600),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("develop_confirm_lock_button")
                                    ) { Text("Lock Now") }
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Sign in with the Developer Google account to lock or unlock all devices remotely.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (isDeveloper) {
                    HorizontalDivider()
                    OutlinedButton(
                        onClick = { showPublishForm = !showPublishForm },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("develop_toggle_publish_update_button")
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (showPublishForm) "Hide Update Notice" else "Publish Update Notice")
                    }

                    if (showPublishForm) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Notify all devices when a new APK is ready (Current: v${BuildConfig.VERSION_NAME} • Build ${BuildConfig.VERSION_CODE}).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = versionCodeInput,
                                        onValueChange = { v ->
                                            versionCodeInput = v.filter { it.isDigit() }.take(6)
                                            publishError = null
                                        },
                                        label = { Text("Build") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        enabled = !isPublishingUpdate,
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .testTag("develop_update_version_code_input")
                                    )
                                    OutlinedTextField(
                                        value = versionNameInput,
                                        onValueChange = {
                                            versionNameInput = it.take(40)
                                            publishError = null
                                        },
                                        label = { Text("Version") },
                                        placeholder = { Text("1.1") },
                                        singleLine = true,
                                        enabled = !isPublishingUpdate,
                                        modifier = Modifier
                                            .weight(1.1f)
                                            .testTag("develop_update_version_name_input")
                                    )
                                }
                                OutlinedTextField(
                                    value = updateNotesInput,
                                    onValueChange = { updateNotesInput = it.take(500) },
                                    label = { Text("What's New / Bug Fixes") },
                                    minLines = 2,
                                    maxLines = 4,
                                    enabled = !isPublishingUpdate,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("develop_update_notes_input")
                                )
                                OutlinedTextField(
                                    value = updateUrlInput,
                                    onValueChange = {
                                        updateUrlInput = it.take(400)
                                        publishError = null
                                    },
                                    label = { Text("HTTPS Download Link (optional)") },
                                    placeholder = { Text("https://...") },
                                    singleLine = true,
                                    enabled = !isPublishingUpdate,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("develop_update_url_input")
                                )
                                if (publishError != null) {
                                    Text(
                                        text = publishError!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                Button(
                                    onClick = {
                                        val code = versionCodeInput.trim().toIntOrNull()
                                        val name = versionNameInput.trim()
                                        val url = updateUrlInput.trim()
                                        when {
                                            code == null || code < 1 -> {
                                                publishError = "Enter a valid build number (1 or higher)."
                                            }
                                            name.isEmpty() -> {
                                                publishError = "Enter a version name (e.g. 1.1)."
                                            }
                                            url.isNotEmpty() && !AppLockManager.isSafeHttpsUrl(url) -> {
                                                publishError = "Download link must start with https://"
                                            }
                                            else -> {
                                                publishError = null
                                                onPublishUpdate(code, name, updateNotesInput.trim(), url)
                                            }
                                        }
                                    },
                                    enabled = !isPublishingUpdate,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("develop_publish_update_button")
                                ) {
                                    if (isPublishingUpdate) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Publish Update", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun AppUpdateDialog(
    onFetchUpdateInfo: suspend () -> Result<AppUpdateInfo>,
    initialUpdateInfo: AppUpdateInfo,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var isChecking by remember { mutableStateOf(true) }
    var checkAttempt by remember { mutableStateOf(0) }
    var latestInfo by remember { mutableStateOf(initialUpdateInfo) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(checkAttempt) {
        isChecking = true
        errorMessage = null
        val result = onFetchUpdateInfo()
        result.onSuccess { info ->
            latestInfo = info
        }.onFailure { err ->
            errorMessage = err.message?.takeIf { it.isNotBlank() }
                ?: "Could not reach the update server. Check your internet connection."
        }
        isChecking = false
    }

    val currentCode = BuildConfig.VERSION_CODE
    val currentName = BuildConfig.VERSION_NAME
    val hasUpdate = !isChecking && errorMessage == null && latestInfo.isUpdateAvailable(currentCode)
    val safeUrl = latestInfo.updateUrl.takeIf { AppLockManager.isSafeHttpsUrl(it) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = when {
                    hasUpdate -> Icons.Rounded.SystemUpdate
                    errorMessage != null -> Icons.Rounded.ErrorOutline
                    else -> Icons.Rounded.CheckCircle
                },
                contentDescription = null,
                tint = when {
                    hasUpdate -> MaterialTheme.colorScheme.primary
                    errorMessage != null -> MaterialTheme.colorScheme.error
                    else -> ChargeEmerald600
                }
            )
        },
        title = {
            Text(
                when {
                    isChecking -> "Checking for Updates"
                    hasUpdate -> "Update Available"
                    errorMessage != null -> "Update Check Failed"
                    else -> "You're Up to Date"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Installed Version",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "v$currentName (Build $currentCode)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                when {
                    isChecking -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text(
                                text = "Checking latest release from server...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    errorMessage != null -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ScrapCrimson100,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = ScrapCrimson600,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    hasUpdate -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ChargeEmerald100,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "New: v${latestInfo.latestVersionName} (Build ${latestInfo.latestVersionCode})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ChargeEmerald600
                                )
                                if (latestInfo.updateNotes.isNotBlank()) {
                                    Text(
                                        text = latestInfo.updateNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChargeEmerald600
                                    )
                                }
                            }
                        }

                        if (safeUrl == null) {
                            Text(
                                text = "No download link has been attached yet. Ask the developer for the latest APK installer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    else -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ChargeEmerald100,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Your app is on the latest available version.",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = ChargeEmerald600
                                )
                                if (latestInfo.updateNotes.isNotBlank()) {
                                    Text(
                                        text = latestInfo.updateNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChargeEmerald600
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Bug fixes and new features require installing the new app version (in-app silent code patching is not supported on Android).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        dismissButton = {
            if (!isChecking) {
                TextButton(
                    onClick = { checkAttempt++ },
                    modifier = Modifier.testTag("app_update_retry_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (errorMessage != null) "Retry" else "Check Again")
                }
            }
        },
        confirmButton = {
            if (hasUpdate && safeUrl != null) {
                Button(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
                            context.startActivity(intent)
                        }.onFailure {
                            Toast.makeText(context, "Unable to open update link.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.testTag("app_update_download_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Get Update")
                }
            } else {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("app_update_close_button")
                ) {
                    Text("Close")
                }
            }
        }
    )
}
