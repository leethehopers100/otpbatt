package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AppThemeMode
import com.example.ui.theme.AppTemplate
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.DashboardLayoutStyle
import com.example.ui.theme.NavBarStyle
import com.example.ui.theme.ReceiptPaperSize
import com.example.ui.theme.ReceiptTemplate
import com.example.util.AppUpdateInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    userDisplayName: String,
    userEmail: String,
    branchName: String,
    branchAddress: String = "",
    branchPhone: String = "",
    isTrialMode: Boolean,
    themeMode: AppThemeMode,
    appTemplate: AppTemplate = AppTemplate.NEURAL_CYAN,
    dashboardStyle: DashboardLayoutStyle = DashboardLayoutStyle.NEURAL_DONUT,
    navBarStyle: NavBarStyle = NavBarStyle.FLOATING_PILL,
    receiptTemplate: ReceiptTemplate = ReceiptTemplate.CLASSIC_GRADIENT,
    receiptPaperSize: ReceiptPaperSize = ReceiptPaperSize.COMPACT,
    isSharingApk: Boolean,
    latestUpdateInfo: AppUpdateInfo = AppUpdateInfo(),
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectAppTemplate: (AppTemplate) -> Unit = {},
    onSelectDashboardStyle: (DashboardLayoutStyle) -> Unit = {},
    onSelectNavBarStyle: (NavBarStyle) -> Unit = {},
    onSelectReceiptTemplate: (ReceiptTemplate) -> Unit = {},
    onSelectReceiptPaperSize: (ReceiptPaperSize) -> Unit = {},
    onSaveBranchProfile: (name: String, address: String, phone: String) -> Unit = { _, _, _ -> },
    onOpenShareReport: () -> Unit,
    onOpenEmployer: () -> Unit,
    onOpenAiSupport: () -> Unit,
    onOpenTutorial: () -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var showBranchProfileDialog by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Account Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = userDisplayName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userDisplayName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (isTrialMode) "Demo Mode (resets on exit)" else userEmail.ifBlank { "Signed in" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Store,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = branchName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (isTrialMode) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CautionAmber600.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, CautionAmber600.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "LOCAL",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CautionAmber600,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Branch Profile Card (Name, Address, Phone printed on receipts & reports)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Store,
                        title = "Branch Name, Address & Phone",
                        subtitle = buildString {
                            append(branchName.ifBlank { "Set branch name" })
                            if (branchAddress.isNotBlank()) append(" • ${branchAddress.take(40)}")
                            if (branchPhone.isNotBlank()) append(" • $branchPhone")
                        },
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = { showBranchProfileDialog = true },
                        testTag = "settings_branch_profile_item"
                    )
                }

                // Appearance & Templates Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Appearance & AI Themes",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            AppThemeMode.entries.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = themeMode == mode,
                                    onClick = { onSelectThemeMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = AppThemeMode.entries.size
                                    ),
                                    icon = {
                                        Icon(
                                            imageVector = when (mode) {
                                                AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                                AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                                                AppThemeMode.DARK -> Icons.Rounded.DarkMode
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = when (mode) {
                                            AppThemeMode.SYSTEM -> "Auto"
                                            AppThemeMode.LIGHT -> "Light"
                                            AppThemeMode.DARK -> "Dark"
                                        },
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }

                        Text(
                            text = "AI Theme",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Visual AI Theme Cards Carousel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppTemplate.entries.forEach { tpl ->
                                TemplatePreviewCard(
                                    template = tpl,
                                    selected = appTemplate == tpl,
                                    onClick = { onSelectAppTemplate(tpl) }
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                        Text(
                            text = "Dashboard & Chart Design",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DashboardLayoutStyle.entries.forEach { style ->
                                DashboardStylePreviewCard(
                                    style = style,
                                    selected = dashboardStyle == style,
                                    onClick = { onSelectDashboardStyle(style) }
                                )
                            }
                        }

                        Text(
                            text = "Navigation Bar Design",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NavBarStyle.entries.forEach { navStyle ->
                                NavBarStylePreviewCard(
                                    style = navStyle,
                                    selected = navBarStyle == navStyle,
                                    onClick = { onSelectNavBarStyle(navStyle) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                        // Receipt PDF Template Default
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Default Customer Receipt Template",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReceiptTemplate.entries.forEach { tpl ->
                                val selected = receiptTemplate == tpl
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectReceiptTemplate(tpl) },
                                    label = {
                                        Text(
                                            text = tpl.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                    },
                                    modifier = Modifier.testTag("settings_receipt_tpl_${tpl.name.lowercase()}")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReceiptPaperSize.entries.forEach { sz ->
                                val selected = receiptPaperSize == sz
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectReceiptPaperSize(sz) },
                                    label = {
                                        Text(
                                            text = "${sz.label} (${sz.subtitle})",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_receipt_size_${sz.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Tools & Actions Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            title = "App Tutorial & Guide",
                            subtitle = "Step-by-step guide to sales, stock, riders & reports",
                            iconTint = MaterialTheme.colorScheme.primary,
                            onClick = onOpenTutorial,
                            testTag = "settings_tutorial_item"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsActionRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "AI Help & Diagnostics",
                            subtitle = "Ask about bugs & run safe data auto-repairs",
                            iconTint = MaterialTheme.colorScheme.tertiary,
                            onClick = onOpenAiSupport,
                            testTag = "settings_ai_support_item"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsActionRow(
                            icon = Icons.Rounded.Share,
                            title = "Share Daily Report",
                            subtitle = "Format & copy today's report for WhatsApp",
                            iconTint = MaterialTheme.colorScheme.secondary,
                            onClick = onOpenShareReport,
                            testTag = "settings_share_report_item"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsActionRow(
                            icon = Icons.Rounded.AdminPanelSettings,
                            title = "Employer Panel",
                            subtitle = "Analytics, payroll, edit jobs/monthly & security",
                            iconTint = MaterialTheme.colorScheme.primary,
                            onClick = onOpenEmployer,
                            testTag = "settings_employer_item"
                        )
                    }
                }

                // App Distribution & Updates Card
                val hasUpdate = latestUpdateInfo.isUpdateAvailable(BuildConfig.VERSION_CODE)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsActionRow(
                            icon = Icons.Rounded.SystemUpdate,
                            title = if (hasUpdate) "Update Available (v${latestUpdateInfo.latestVersionName})" else "Check for Updates",
                            subtitle = if (hasUpdate) {
                                "New build ready • Current: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
                            } else {
                                "Current: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
                            },
                            iconTint = if (hasUpdate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            onClick = onCheckForUpdates,
                            testTag = "settings_check_update_item"
                        )
                    }
                }

                // Sign Out Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SettingsActionRow(
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        title = if (isTrialMode) "Exit Demo Mode" else "Sign Out",
                        subtitle = if (isTrialMode) "Reset sample data & return to sign-in" else "Switch Google account",
                        iconTint = MaterialTheme.colorScheme.error,
                        titleColor = MaterialTheme.colorScheme.error,
                        showChevron = false,
                        onClick = onSignOut,
                        testTag = "settings_sign_out_item"
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showBranchProfileDialog) {
        BranchProfileDialog(
            initialName = branchName,
            initialAddress = branchAddress,
            initialPhone = branchPhone,
            onDismiss = { showBranchProfileDialog = false },
            onSave = { name, address, phone ->
                onSaveBranchProfile(name, address, phone)
                showBranchProfileDialog = false
            }
        )
    }
}

@Composable
private fun BranchProfileDialog(
    initialName: String,
    initialAddress: String,
    initialPhone: String,
    onDismiss: () -> Unit,
    onSave: (name: String, address: String, phone: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var address by remember { mutableStateOf(initialAddress) }
    var phone by remember { mutableStateOf(initialPhone) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Store, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Branch Profile")
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Printed on customer PDF receipts (Compact & A4) and WhatsApp reports.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Branch Name") },
                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("branch_profile_name_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Branch Address") },
                    placeholder = { Text("No. 12, Jalan ..., Selangor") },
                    leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("branch_profile_address_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    placeholder = { Text("012-3456789") },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("branch_profile_phone_input")
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isEmpty()) {
                        errorMsg = "Branch name is required."
                        return@Button
                    }
                    onSave(cleanName.uppercase(), address.trim(), phone.trim())
                },
                modifier = Modifier.testTag("branch_profile_save_button")
            ) {
                Text("Save")
            }
        }
    )
}

@Composable
private fun TemplatePreviewCard(
    template: AppTemplate,
    selected: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.0f else 0.96f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tpl_scale_${template.name}"
    )
    val accentHighlight = template.palette.heroBadge
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(220),
        label = "tpl_border_${template.name}"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(if (selected) 2.2.dp else 1.dp, borderColor),
        tonalElevation = if (selected) 4.dp else 0.dp,
        modifier = Modifier
            .scale(scale)
            .width(140.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("settings_app_tpl_${template.name.lowercase()}")
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Mini AI HUD hero preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                template.palette.heroStart,
                                template.palette.heroMid,
                                template.palette.heroEnd
                            )
                        )
                    )
                    .padding(8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(accentHighlight.copy(alpha = 0.95f))
                    )
                    Box(
                        modifier = Modifier
                            .width(62.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.92f))
                    )
                }
                if (selected) {
                    Surface(
                        shape = CircleShape,
                        color = accentHighlight,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(20.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected AI theme",
                                tint = template.palette.heroStart,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.BottomStart),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White.copy(alpha = 0.4f))
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = template.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = template.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DashboardStylePreviewCard(
    style: DashboardLayoutStyle,
    selected: Boolean,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val borderColor by animateColorAsState(
        targetValue = if (selected) primary else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(220),
        label = "dash_style_border_${style.name}"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(if (selected) 2.2.dp else 1.dp, borderColor),
        tonalElevation = if (selected) 4.dp else 0.dp,
        modifier = Modifier
            .width(136.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("settings_dash_style_${style.name.lowercase()}")
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    when (style) {
                        DashboardLayoutStyle.CLASSIC_BAR -> {
                            // Stacked pill bar preview
                            val barH = 12.dp.toPx()
                            val y = size.height * 0.28f
                            drawRoundRect(track, Offset(0f, y), Size(size.width, barH), CornerRadius(barH / 2f, barH / 2f))
                            drawRoundRect(primary, Offset(0f, y), Size(size.width * 0.45f, barH), CornerRadius(barH / 2f, barH / 2f))
                            drawRoundRect(secondary, Offset(size.width * 0.48f, y), Size(size.width * 0.28f, barH), CornerRadius(barH / 2f, barH / 2f))
                            drawRoundRect(tertiary, Offset(size.width * 0.79f, y), Size(size.width * 0.21f, barH), CornerRadius(barH / 2f, barH / 2f))
                            // Mini stat pills underneath
                            val py = size.height * 0.68f
                            val pw = (size.width - 10f) / 3f
                            drawRoundRect(track, Offset(0f, py), Size(pw, 12.dp.toPx()), CornerRadius(6f, 6f))
                            drawRoundRect(track, Offset(pw + 5f, py), Size(pw, 12.dp.toPx()), CornerRadius(6f, 6f))
                            drawRoundRect(track, Offset((pw + 5f) * 2f, py), Size(pw, 12.dp.toPx()), CornerRadius(6f, 6f))
                        }
                        DashboardLayoutStyle.NEURAL_DONUT -> {
                            // Donut ring on left + legend bars on right
                            val r = size.height * 0.42f
                            val center = Offset(size.height * 0.48f, size.height * 0.5f)
                            val sw = 7.dp.toPx()
                            drawCircle(track, r, center, style = Stroke(sw))
                            drawArc(primary, -90f, 155f, false, Offset(center.x - r, center.y - r), Size(r * 2f, r * 2f), style = Stroke(sw, cap = StrokeCap.Round))
                            drawArc(secondary, 75f, 105f, false, Offset(center.x - r, center.y - r), Size(r * 2f, r * 2f), style = Stroke(sw, cap = StrokeCap.Round))
                            drawArc(tertiary, 190f, 65f, false, Offset(center.x - r, center.y - r), Size(r * 2f, r * 2f), style = Stroke(sw, cap = StrokeCap.Round))
                            val lx = size.width * 0.56f
                            val lw = size.width * 0.42f
                            drawRoundRect(primary, Offset(lx, size.height * 0.22f), Size(lw, 5.dp.toPx()), CornerRadius(4f, 4f))
                            drawRoundRect(secondary, Offset(lx, size.height * 0.46f), Size(lw * 0.75f, 5.dp.toPx()), CornerRadius(4f, 4f))
                            drawRoundRect(tertiary, Offset(lx, size.height * 0.70f), Size(lw * 0.55f, 5.dp.toPx()), CornerRadius(4f, 4f))
                        }
                        DashboardLayoutStyle.SIGNAL_COLUMNS -> {
                            // Vertical equalizer columns
                            val ratios = listOf(0.85f, 0.52f, 0.96f, 0.38f, 0.68f)
                            val colors = listOf(primary, secondary, primary, tertiary, secondary)
                            val gap = 6.dp.toPx()
                            val bw = (size.width - gap * (ratios.size - 1)) / ratios.size
                            ratios.forEachIndexed { i, ratio ->
                                val h = size.height * ratio
                                val x = i * (bw + gap)
                                drawRoundRect(track, Offset(x, 0f), Size(bw, size.height), CornerRadius(5f, 5f))
                                drawRoundRect(colors[i], Offset(x, size.height - h), Size(bw, h), CornerRadius(5f, 5f))
                            }
                        }
                        DashboardLayoutStyle.HUD_METRICS -> {
                            // Horizontal meter bars with HUD ticks
                            val ratios = listOf(0.92f, 0.68f, 0.46f)
                            val colors = listOf(primary, secondary, tertiary)
                            val rowH = 8.dp.toPx()
                            val step = size.height / 3f
                            ratios.forEachIndexed { i, ratio ->
                                val y = i * step + (step - rowH) / 2f
                                drawRoundRect(track, Offset(0f, y), Size(size.width, rowH), CornerRadius(rowH / 2f, rowH / 2f))
                                drawRoundRect(colors[i], Offset(0f, y), Size(size.width * ratio, rowH), CornerRadius(rowH / 2f, rowH / 2f))
                            }
                            // Corner HUD bracket hint
                            drawLine(primary, Offset(0f, 0f), Offset(12f, 0f), 2.5f)
                            drawLine(primary, Offset(0f, 0f), Offset(0f, 12f), 2.5f)
                            drawLine(primary, Offset(size.width, size.height), Offset(size.width - 12f, size.height), 2.5f)
                            drawLine(primary, Offset(size.width, size.height), Offset(size.width, size.height - 12f), 2.5f)
                        }
                    }
                }
                if (selected) {
                    Surface(
                        shape = CircleShape,
                        color = primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(18.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected layout",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = style.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = style.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun NavBarStylePreviewCard(
    style: NavBarStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val borderColor by animateColorAsState(
        targetValue = if (selected) primary else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(220),
        label = "nav_style_border_${style.name}"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("settings_nav_style_${style.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
            ) {
                when (style) {
                    NavBarStyle.CLASSIC -> {
                        drawRoundRect(track, Offset(0f, 6f), Size(size.width, size.height - 6f), CornerRadius(4f, 4f))
                        drawRoundRect(primary.copy(alpha = 0.25f), Offset(6f, 10f), Size(size.width * 0.28f, size.height - 14f), CornerRadius(8f, 8f))
                        drawCircle(primary, 4.dp.toPx(), Offset(6f + size.width * 0.14f, size.height * 0.54f))
                        drawCircle(Color.Gray.copy(alpha = 0.4f), 3.dp.toPx(), Offset(size.width * 0.52f, size.height * 0.54f))
                        drawCircle(Color.Gray.copy(alpha = 0.4f), 3.dp.toPx(), Offset(size.width * 0.78f, size.height * 0.54f))
                    }
                    NavBarStyle.FLOATING_PILL -> {
                        val h = size.height - 6f
                        drawRoundRect(track, Offset(4f, 2f), Size(size.width - 8f, h), CornerRadius(h / 2f, h / 2f))
                        drawRoundRect(primary, Offset(8f, 5f), Size(size.width * 0.26f, h - 6f), CornerRadius((h - 6f) / 2f, (h - 6f) / 2f))
                        drawCircle(Color.Gray.copy(alpha = 0.4f), 3.dp.toPx(), Offset(size.width * 0.54f, 2f + h / 2f))
                        drawCircle(Color.Gray.copy(alpha = 0.4f), 3.dp.toPx(), Offset(size.width * 0.78f, 2f + h / 2f))
                    }
                    NavBarStyle.NEON_LINE -> {
                        drawRoundRect(track, Offset(0f, 6f), Size(size.width, size.height - 6f), CornerRadius(4f, 4f))
                        drawRoundRect(primary, Offset(6f, 6f), Size(size.width * 0.24f, 3.dp.toPx()), CornerRadius(3f, 3f))
                        drawCircle(primary, 3.5.dp.toPx(), Offset(6f + size.width * 0.12f, size.height * 0.6f))
                        drawCircle(Color.Gray.copy(alpha = 0.4f), 3.dp.toPx(), Offset(size.width * 0.52f, size.height * 0.6f))
                        drawCircle(Color.Gray.copy(alpha = 0.4f), 3.dp.toPx(), Offset(size.width * 0.78f, size.height * 0.6f))
                    }
                }
            }
            Text(
                text = style.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (selected) primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    showChevron: Boolean = true,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = iconTint.copy(alpha = 0.14f),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) titleColor else titleColor.copy(alpha = 0.5f)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
