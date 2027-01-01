package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private data class TutorialStep(
    val stepNumber: Int,
    val badge: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val gradientColors: List<Color>,
    val bullets: List<String>,
    val proTip: String
)

private val tutorialSteps = listOf(
    TutorialStep(
        stepNumber = 1,
        badge = "START HERE",
        title = "Welcome to PB",
        subtitle = "Your all-in-one battery depot daily sales, stock, rider, warranty, and payroll hub.",
        icon = Icons.Rounded.Assessment,
        gradientColors = listOf(Color(0xFF0284C7), Color(0xFF0D9488)),
        bullets = listOf(
            "Use the top branch pill to switch branches or add a new branch.",
            "Use the date bar arrows to check today or browse past days.",
            "Overview shows gross sales, deductions (Scrap/Refund/Expense), and net cashflow automatically."
        ),
        proTip = "Try Demo Mode from the Sign-In screen anytime — edits reset cleanly when you exit."
    ),
    TutorialStep(
        stepNumber = 2,
        badge = "DAILY SALES",
        title = "Jobs & Sales Logging",
        subtitle = "Record battery installations, 2nd-hand sales, and roadside services in seconds.",
        icon = Icons.Rounded.Build,
        gradientColors = listOf(Color(0xFF059669), Color(0xFF0EA5E9)),
        bullets = listOf(
            "Tap the + button to log New Battery, 2nd-Hand, Jumpstart, Troubleshoot, Charging, or Warranty jobs.",
            "Selecting a Rider and Cash/QR/Bank payment automatically updates Rider Totals and Payroll.",
            "Stock quantities deduct automatically when linked to a New Stock SKU."
        ),
        proTip = "Use Past Job Report inside the + menu to import previous days' WhatsApp notes in bulk."
    ),
    TutorialStep(
        stepNumber = 3,
        badge = "CASH OUT",
        title = "Buy, Refund & Expense",
        subtitle = "Track money going out directly from daily sales without mixing up job counts.",
        icon = Icons.Rounded.ReceiptLong,
        gradientColors = listOf(Color(0xFFD97706), Color(0xFFE11D48)),
        bullets = listOf(
            "Tap + → Buy to switch between Scrap, Refund, and Expense tabs.",
            "Log shop spending (topup, petrol, supplies) under Expense — it deducts from net sales.",
            "Select warranty duration when needed: 1 Month (2nd-Hand), 6, 12, or 18 Months."
        ),
        proTip = "Turn on 'Deduct from Rider Sale' if a rider paid cash out of their daily collection."
    ),
    TutorialStep(
        stepNumber = 4,
        badge = "INVENTORY",
        title = "Stock, 2nd-Hand & Scrap",
        subtitle = "Keep accurate battery counts and sync seamlessly with Excel spreadsheets.",
        icon = Icons.Rounded.Inventory2,
        gradientColors = listOf(Color(0xFF2563EB), Color(0xFF0284C7)),
        bullets = listOf(
            "New Stock: Tap Upload Stock to import .xlsx/.csv/notes, or tap Excel Format to export a sample template.",
            "2nd-Hand: Increasing Floating units automatically reduces Ready Stock (decreasing returns them).",
            "Scrap: Tap Clear Scrap to reset scrap count with a saved pickup date & history log."
        ),
        proTip = "Exported Stock Excel (.csv) files keep the exact same headers so you can edit and re-upload anytime."
    ),
    TutorialStep(
        stepNumber = 5,
        badge = "AFTER-SALES",
        title = "Warranty Claims",
        subtitle = "Manage replacements and spot pending warranty units right in your closing report.",
        icon = Icons.Rounded.VerifiedUser,
        gradientColors = listOf(Color(0xFF0D9488), Color(0xFF059669)),
        bullets = listOf(
            "Add warranty claims with battery size, brand, plate, serial no, and status (Pending / Completed).",
            "New Battery claims are shown beside the matching product in Stock Closing notes automatically.",
            "Use Customer Lookup to quickly check a customer's purchase date and warranty status."
        ),
        proTip = "Example in closing note: NS40ZL AMARON GO - 1 (warranty claim new - 1) = 2."
    ),
    TutorialStep(
        stepNumber = 6,
        badge = "TEAM & SHIFT",
        title = "Riders & Attendance",
        subtitle = "Daily rider performance stays synced with Payroll and shift hours stay private.",
        icon = Icons.Rounded.People,
        gradientColors = listOf(Color(0xFF4F46E5), Color(0xFF0EA5E9)),
        bullets = listOf(
            "Track each rider's daily sales, Extra, Other Extra, Advance, Medical, and Leave days.",
            "Toggle the Working switch ON or OFF to record live Clock-In / Clock-Out time automatically.",
            "Riders cannot change or view recorded shift times — only Employer can view and edit them."
        ),
        proTip = "Any Payroll edit made by Employer for a linked rider stays strictly in sync with the Riders tab."
    ),
    TutorialStep(
        stepNumber = 7,
        badge = "CLOSING",
        title = "Daily Report & Excel",
        subtitle = "Share clean WhatsApp closing reports and downloadable Excel files in one tap.",
        icon = Icons.Rounded.Share,
        gradientColors = listOf(Color(0xFF0284C7), Color(0xFF2563EB)),
        bullets = listOf(
            "Tap Share Report from Overview or Settings to preview, Copy, or Share to WhatsApp.",
            "Buy / Refund / Expense records appear at the very top of the Daily Report for quick checking.",
            "Tap Export Excel (.csv) in Share dialogs (Daily, Stock, 2nd-Hand, Scrap, and Hours)."
        ),
        proTip = "Branch phone numbers are automatically hidden from the Daily Closing Report text."
    ),
    TutorialStep(
        stepNumber = 8,
        badge = "EMPLOYER ONLY",
        title = "Employer Panel & Security",
        subtitle = "Unlock analytics, payroll, working hours reports, data editing, and reset tools.",
        icon = Icons.Rounded.AdminPanelSettings,
        gradientColors = listOf(Color(0xFF0F172A), Color(0xFF0284C7)),
        bullets = listOf(
            "Open Settings → Employer Panel. Default password is admin01 (change it anytime in Security tab).",
            "View Analytics charts, Payroll payslips (PDF), and Rider Working Hours (Hours tab + Excel export).",
            "Use Edit Data to adjust jobs/monthly totals, or Reset tools to clear individual branch sections."
        ),
        proTip = "Add an Employer WhatsApp number in the Security tab to enable 6-digit password recovery."
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTutorialScreen(
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { tutorialSteps.size })
    val isLastPage = pagerState.currentPage == tutorialSteps.lastIndex
    val currentStep = tutorialSteps[pagerState.currentPage]

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("tutorial_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close tutorial"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "App Guide",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Step ${pagerState.currentPage + 1} of ${tutorialSteps.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (!isLastPage) {
                        TextButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("tutorial_skip_button")
                        ) {
                            Text("Skip")
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Animated page indicator dots
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            tutorialSteps.indices.forEach { index ->
                                val active = pagerState.currentPage == index
                                val width by animateDpAsState(
                                    targetValue = if (active) 24.dp else 8.dp,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    label = "dot_w"
                                )
                                val color by animateColorAsState(
                                    targetValue = if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    label = "dot_c"
                                )
                                Box(
                                    modifier = Modifier
                                        .height(8.dp)
                                        .width(width)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (pagerState.currentPage > 0) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("tutorial_prev_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Back")
                                }
                            }
                            Button(
                                onClick = {
                                    if (isLastPage) {
                                        onClose()
                                    } else {
                                        scope.launch {
                                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(48.dp)
                                    .testTag(if (isLastPage) "tutorial_done_button" else "tutorial_next_button")
                            ) {
                                Text(if (isLastPage) "Start Using PB" else "Next")
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = if (isLastPage) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { pageIndex ->
            val step = tutorialSteps[pageIndex]
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Gradient Hero Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                brush = Brush.linearGradient(step.gradientColors),
                                shape = RoundedCornerShape(24.dp)
                            )
                            .padding(22.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = step.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.2.sp
                                        ),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    color = Color.White.copy(alpha = 0.20f),
                                    shape = CircleShape,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = step.icon,
                                            contentDescription = step.title,
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Text(
                                text = step.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }

                    // Key Points Card
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "How it works",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            step.bullets.forEach { bullet ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = step.gradientColors.first(),
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(18.dp)
                                    )
                                    Text(
                                        text = bullet,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Pro Tip Card
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Quick Tip",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = step.proTip,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}
