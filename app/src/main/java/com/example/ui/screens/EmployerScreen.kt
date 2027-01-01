package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BranchSettings
import com.example.data.DailyJob
import com.example.data.JobType
import com.example.data.PaymentMethod
import com.example.data.ReportFormatter
import com.example.data.RiderDailySales
import com.example.data.RiderProfile
import com.example.data.ScrapItem
import com.example.data.StockItem
import com.example.data.WarrantyClaim
import androidx.compose.material.icons.rounded.AccessTime
import com.example.ui.components.DonutSlice
import com.example.ui.components.EmployerAttendanceTab
import com.example.ui.components.EmployerEditDataTab
import com.example.ui.components.EmployerPayrollTab
import com.example.ui.components.EmployerRiderJobsTab
import com.example.ui.components.JobsBarChart
import com.example.ui.components.PaymentDonutChart
import com.example.ui.components.RankedBarItem
import com.example.ui.components.RankedHorizontalBars
import com.example.ui.components.RevenueAreaChart
import com.example.ui.components.TrendPoint
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.CautionAmber100
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.ChargeEmerald100
import com.example.ui.theme.ChargeEmerald500
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.CheerSkyMid
import com.example.ui.theme.CheerTealEnd
import com.example.ui.theme.LocalAppTemplatePalette
import com.example.ui.theme.InfoSlateBlue
import com.example.ui.theme.InfoSlateBlue100
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ScrapCrimson100
import com.example.ui.theme.ScrapCrimson600
import com.example.ui.theme.VoltAmber500
import com.example.util.BuyTransactionRecord
import com.example.util.BuyTransactionStore
import com.example.util.BuyTransactionType
import com.example.util.EmployerSecurityManager
import java.util.Calendar
import java.util.Locale

private enum class EmployerSectionTab(val label: String) {
    ANALYTICS("Analytics"),
    PAYROLL("Payroll"),
    ATTENDANCE("Hours"),
    RIDER_JOBS("Rider Jobs"),
    JOBS_MONTHLY("Edit Data"),
    SECURITY_RESET("Security")
}

private enum class AnalyticsPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

private enum class ResetActionType(
    val title: String,
    val description: String,
    val buttonLabel: String,
    val icon: ImageVector
) {
    CLOSING(
        title = "Reset Closing & Sales",
        description = "Clears all jobs and resets monthly sales counters for this branch to 0.",
        buttonLabel = "Reset Closing",
        icon = Icons.Rounded.ReceiptLong
    ),
    STOCK(
        title = "Reset Stock Data",
        description = "Sets all new stock, 2nd-hand, and scrap quantities to 0 and clears stock movement logs for this branch.",
        buttonLabel = "Reset Stock",
        icon = Icons.Rounded.Inventory2
    ),
    RIDERS(
        title = "Reset Riders Data",
        description = "Clears daily rider sales history for this branch. Rider names remain intact.",
        buttonLabel = "Reset Riders",
        icon = Icons.Rounded.People
    ),
    WARRANTY(
        title = "Reset Warranty Claims",
        description = "Deletes all warranty claim records for this branch.",
        buttonLabel = "Reset Warranty",
        icon = Icons.Rounded.VerifiedUser
    ),
    ALL(
        title = "Reset All Data to 0",
        description = "Resets closing, stock, 2nd-hand, scrap, rider records, and warranty claims across all branches.",
        buttonLabel = "Reset All",
        icon = Icons.Rounded.DeleteSweep
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EmployerScreen(
    branch: BranchSettings,
    activeDate: String,
    jobs: List<DailyJob>,
    stockItems: List<StockItem>,
    scrapItems: List<ScrapItem>,
    riderRecords: List<RiderDailySales>,
    warrantyClaims: List<WarrantyClaim>,
    riderProfiles: List<RiderProfile> = emptyList(),
    onBack: () -> Unit,
    onLock: () -> Unit,
    onSaveMonthly: (BranchSettings) -> Unit = {},
    onEditJob: (DailyJob) -> Unit = {},
    onDeleteJob: (DailyJob) -> Unit = {},
    onSaveRiderDaily: (RiderDailySales, String?) -> Unit = { _, _ -> },
    onDeleteRiderDaily: (RiderDailySales) -> Unit = {},
    onResetClosing: () -> Unit,
    onResetStock: () -> Unit,
    onResetRiders: () -> Unit,
    onResetWarranty: () -> Unit,
    onResetAll: () -> Unit
) {
    val tpl = LocalAppTemplatePalette.current
    val context = LocalContext.current
    var sectionTab by remember { mutableStateOf(EmployerSectionTab.ANALYTICS) }
    var period by remember { mutableStateOf(AnalyticsPeriod.MONTHLY) }
    var pendingReset by remember { mutableStateOf<ResetActionType?>(null) }

    BackHandler(onBack = onBack)

    val buyTxVersion by BuyTransactionStore.version.collectAsStateWithLifecycle()
    val buyTransactions = remember(buyTxVersion, branch.id) {
        BuyTransactionStore.getForBranch(context, branch.id)
    }

    // Precompute analytics data for the selected period
    val analytics = remember(activeDate, period, jobs, riderRecords, warrantyClaims, stockItems, scrapItems, buyTransactions) {
        computeEmployerAnalytics(
            activeDate = activeDate,
            period = period,
            jobs = jobs,
            riderRecords = riderRecords,
            warrantyClaims = warrantyClaims,
            stockItems = stockItems,
            scrapItems = scrapItems,
            buyTransactions = buyTransactions
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("employer_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Employer Panel",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = branch.branchName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onLock,
                        modifier = Modifier.testTag("employer_lock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Lock employer panel"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ScrollableTabRow(
                selectedTabIndex = sectionTab.ordinal,
                edgePadding = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 820.dp)
            ) {
                EmployerSectionTab.entries.forEach { tab ->
                    Tab(
                        selected = sectionTab == tab,
                        onClick = { sectionTab = tab },
                        icon = {
                            Icon(
                                imageVector = when (tab) {
                                    EmployerSectionTab.ANALYTICS -> Icons.Rounded.Assessment
                                    EmployerSectionTab.PAYROLL -> Icons.Rounded.Payments
                                    EmployerSectionTab.ATTENDANCE -> Icons.Rounded.AccessTime
                                    EmployerSectionTab.RIDER_JOBS -> Icons.Rounded.People
                                    EmployerSectionTab.JOBS_MONTHLY -> Icons.Rounded.Edit
                                    EmployerSectionTab.SECURITY_RESET -> Icons.Rounded.Security
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        text = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("employer_tab_${tab.name.lowercase()}")
                    )
                }
            }

            if (sectionTab == EmployerSectionTab.ANALYTICS) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 820.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Period selector
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AnalyticsPeriod.entries.forEach { p ->
                                    FilterChip(
                                        selected = period == p,
                                        onClick = { period = p },
                                        label = { Text(p.label) },
                                        modifier = Modifier.testTag("employer_period_${p.name.lowercase()}")
                                    )
                                }
                            }
                            Text(
                                text = analytics.periodSubtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Gradient Hero Revenue Card
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    brush = Brush.linearGradient(
                                        listOf(tpl.heroStart, tpl.heroMid, tpl.heroEnd)
                                    ),
                                    shape = RoundedCornerShape(22.dp)
                                )
                                .padding(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${period.label.uppercase()} NET REVENUE",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                    Surface(
                                        color = tpl.heroBadge.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "${analytics.totalJobs} job(s)",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = (if (analytics.netRevenueRm < 0.0) "-" else "") +
                                        ReportFormatter.formatRm(kotlin.math.abs(analytics.netRevenueRm)),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = Color.White
                                )
                                if (analytics.totalDeductionsRm > 0.0) {
                                    Text(
                                        text = "Gross ${ReportFormatter.formatRm(analytics.grossRevenueRm)} • Out -${ReportFormatter.formatRm(analytics.totalDeductionsRm)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HeroMiniStat(
                                        label = "Batteries",
                                        value = "${analytics.batteriesSold}",
                                        modifier = Modifier.weight(1f)
                                    )
                                    HeroMiniStat(
                                        label = "Avg / Job",
                                        value = ReportFormatter.formatRm(analytics.avgJobValueRm),
                                        modifier = Modifier.weight(1f)
                                    )
                                    HeroMiniStat(
                                        label = "Claims",
                                        value = "${analytics.claimsCount}",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Gross vs Deductions breakdown card
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("employer_deductions_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "${period.label.uppercase()} REVENUE & DEDUCTIONS",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Gross Sales minus Scrap, Refund, Expense & Advance",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = ChargeEmerald100.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                            Text("Gross Sales", style = MaterialTheme.typography.labelSmall, color = ChargeEmerald600)
                                            Text(
                                                ReportFormatter.formatRm(analytics.grossRevenueRm),
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                                color = ChargeEmerald600,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Surface(
                                        color = ScrapCrimson100.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                            Text("Total Out", style = MaterialTheme.typography.labelSmall, color = ScrapCrimson600)
                                            Text(
                                                ReportFormatter.formatRm(analytics.totalDeductionsRm),
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                                color = ScrapCrimson600,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        color = CautionAmber100.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                            Text("Scrap", style = MaterialTheme.typography.labelSmall, color = CautionAmber600)
                                            Text(
                                                ReportFormatter.formatRm(analytics.scrapOutRm),
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                                color = CautionAmber600,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Surface(
                                        color = ScrapCrimson100.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                            Text("Refund", style = MaterialTheme.typography.labelSmall, color = ScrapCrimson600)
                                            Text(
                                                ReportFormatter.formatRm(analytics.refundOutRm),
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                                color = ScrapCrimson600,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Surface(
                                        color = InfoSlateBlue100.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                            Text("Expense", style = MaterialTheme.typography.labelSmall, color = InfoSlateBlue)
                                            Text(
                                                ReportFormatter.formatRm(analytics.expenseOutRm),
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                                color = InfoSlateBlue,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                            Text("Advance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                ReportFormatter.formatRm(analytics.advanceOutRm),
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Stock & Scrap quick strip
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            EmployerStatCard(
                                label = "Stock Value (Est.)",
                                value = ReportFormatter.formatRm(analytics.stockValueRm),
                                sub = "${analytics.stockUnits} units on hand",
                                accentColor = InfoSlateBlue,
                                modifier = Modifier.weight(1f)
                            )
                            EmployerStatCard(
                                label = "Scrap Total",
                                value = "${analytics.scrapUnits}",
                                sub = "units recorded",
                                accentColor = ScrapCrimson600,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Revenue Area Chart
                    item {
                        ChartCard(
                            title = "Net Revenue Trend (${period.label})",
                            subtitle = "Sales after Scrap, Refund, Expense & Advance"
                        ) {
                            RevenueAreaChart(points = analytics.revenueTrend)
                        }
                    }

                    // Jobs Bar Chart
                    item {
                        ChartCard(
                            title = "Jobs & Services Volume",
                            subtitle = "Total units completed per interval"
                        ) {
                            JobsBarChart(points = analytics.jobsTrend)
                        }
                    }

                    // Payment Breakdown Donut Chart
                    item {
                        ChartCard(
                            title = "Payment Method Breakdown",
                            subtitle = "Rider-counted (Cash/QR/Bank) vs Non-Rider"
                        ) {
                            PaymentDonutChart(slices = analytics.paymentSlices)
                        }
                    }

                    // Top Battery Sizes / Brands
                    item {
                        ChartCard(
                            title = "Top Battery Models",
                            subtitle = "Best-moving products in this period"
                        ) {
                            RankedHorizontalBars(
                                items = analytics.topProducts,
                                emptyText = "No battery sales recorded in this period."
                            )
                        }
                    }

                    // Rider Performance
                    item {
                        ChartCard(
                            title = "Rider Performance",
                            subtitle = "Sales & battery jobs by rider"
                        ) {
                            RankedHorizontalBars(
                                items = analytics.riderPerformance,
                                emptyText = "No rider sales recorded in this period."
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            } else if (sectionTab == EmployerSectionTab.PAYROLL) {
                EmployerPayrollTab(
                    branchId = branch.id,
                    branchName = branch.branchName,
                    activeDate = activeDate,
                    riderProfiles = riderProfiles,
                    riderRecords = riderRecords,
                    jobs = jobs,
                    onSaveRiderDaily = onSaveRiderDaily
                )
            } else if (sectionTab == EmployerSectionTab.ATTENDANCE) {
                EmployerAttendanceTab(
                    branchId = branch.id,
                    branchName = branch.branchName,
                    activeDate = activeDate,
                    riderProfiles = riderProfiles
                )
            } else if (sectionTab == EmployerSectionTab.RIDER_JOBS) {
                EmployerRiderJobsTab(
                    branch = branch,
                    activeDate = activeDate,
                    jobs = jobs,
                    riderRecords = riderRecords,
                    riderProfiles = riderProfiles,
                    onSaveRiderDaily = onSaveRiderDaily,
                    onDeleteRiderDaily = onDeleteRiderDaily
                )
            } else if (sectionTab == EmployerSectionTab.JOBS_MONTHLY) {
                EmployerEditDataTab(
                    branch = branch,
                    activeDate = activeDate,
                    jobs = jobs,
                    onSaveMonthly = onSaveMonthly,
                    onEditJob = onEditJob,
                    onDeleteJob = onDeleteJob
                )
            } else {
                // Security & Reset Tab
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 820.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        PasswordAndGeneratorCard(context = context)
                    }

                    item {
                        WhatsAppRecoveryCard(
                            context = context,
                            branchName = branch.branchName
                        )
                    }

                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = "Data Reset Settings",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                Text(
                                    text = "Reset individual sections for ${branch.branchName}, or reset all workspace data to 0.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                ResetActionType.entries.forEach { action ->
                                    val isDangerAll = action == ResetActionType.ALL
                                    Surface(
                                        color = if (isDangerAll) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = action.icon,
                                                contentDescription = null,
                                                tint = if (isDangerAll) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = action.title,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                                )
                                                Text(
                                                    text = action.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = { pendingReset = action },
                                                colors = if (isDangerAll) {
                                                    ButtonDefaults.outlinedButtonColors(
                                                        contentColor = MaterialTheme.colorScheme.error
                                                    )
                                                } else ButtonDefaults.outlinedButtonColors(),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.testTag("employer_reset_${action.name.lowercase()}_button")
                                            ) {
                                                Text(action.buttonLabel)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }

    pendingReset?.let { action ->
        AlertDialog(
            onDismissRequest = { pendingReset = null },
            shape = RoundedCornerShape(24.dp),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("${action.title}?") },
            text = { Text(action.description + "\n\nThis action cannot be undone.") },
            dismissButton = {
                TextButton(onClick = { pendingReset = null }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        when (action) {
                            ResetActionType.CLOSING -> onResetClosing()
                            ResetActionType.STOCK -> onResetStock()
                            ResetActionType.RIDERS -> onResetRiders()
                            ResetActionType.WARRANTY -> onResetWarranty()
                            ResetActionType.ALL -> onResetAll()
                        }
                        pendingReset = null
                    },
                    modifier = Modifier.testTag("employer_confirm_reset_button")
                ) {
                    Text("Confirm Reset")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PasswordAndGeneratorCard(context: Context) {
    var newPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var genLength by remember { mutableFloatStateOf(8f) }
    var includeUpper by remember { mutableStateOf(true) }
    var includeLower by remember { mutableStateOf(true) }
    var includeDigits by remember { mutableStateOf(true) }
    var includeSymbols by remember { mutableStateOf(false) }

    fun copyPassword(text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Employer Password", text))
        Toast.makeText(context, "Password copied", Toast.LENGTH_SHORT).show()
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Employer Password & Generator",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            Text(
                text = "Type a custom password or generate one with your preferred length and characters. Saved securely as a salted hash.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = newPassword,
                onValueChange = { newPassword = it },
                label = { Text("New Employer Password") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    Row {
                        if (newPassword.isNotEmpty()) {
                            IconButton(onClick = { copyPassword(newPassword) }) {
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
                    .testTag("employer_change_password_input")
            )

            // Generator options
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Generator Length: ${genLength.toInt()} characters",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = genLength,
                    onValueChange = { genLength = it },
                    valueRange = 4f..16f,
                    steps = 11
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(selected = includeUpper, onClick = { includeUpper = !includeUpper }, label = { Text("A–Z") })
                    FilterChip(selected = includeLower, onClick = { includeLower = !includeLower }, label = { Text("a–z") })
                    FilterChip(selected = includeDigits, onClick = { includeDigits = !includeDigits }, label = { Text("0–9") })
                    FilterChip(selected = includeSymbols, onClick = { includeSymbols = !includeSymbols }, label = { Text("@#$") })
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val generated = EmployerSecurityManager.generatePassword(
                            length = genLength.toInt(),
                            includeUppercase = includeUpper,
                            includeLowercase = includeLower,
                            includeNumbers = includeDigits,
                            includeSymbols = includeSymbols
                        )
                        newPassword = generated
                        showPassword = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("employer_generate_password_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Generate")
                }
                Button(
                    enabled = newPassword.trim().length >= 4,
                    onClick = {
                        EmployerSecurityManager.setPassword(context, newPassword)
                            .onSuccess {
                                Toast.makeText(context, "Employer password updated", Toast.LENGTH_SHORT).show()
                                newPassword = ""
                            }
                            .onFailure { err ->
                                Toast.makeText(context, err.message ?: "Invalid password", Toast.LENGTH_SHORT).show()
                            }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("employer_save_password_button")
                ) {
                    Text("Save Password")
                }
            }
        }
    }
}

@Composable
private fun WhatsAppRecoveryCard(
    context: Context,
    branchName: String
) {
    var phoneInput by remember { mutableStateOf(EmployerSecurityManager.getWhatsAppNumber(context)) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Chat, contentDescription = null, tint = ChargeEmerald600)
                Text(
                    text = "Forgot Password WhatsApp",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            Text(
                text = "If you forget your employer password, a recovery code is sent directly to this WhatsApp number.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = phoneInput,
                onValueChange = { phoneInput = it },
                label = { Text("Employer WhatsApp Number") },
                placeholder = { Text("e.g. 0123456789 or 60123456789") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(18.dp)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("employer_whatsapp_number_input")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    enabled = phoneInput.isNotBlank(),
                    onClick = {
                        EmployerSecurityManager.openWhatsAppRecovery(
                            context = context,
                            phoneNumber = phoneInput,
                            branchName = branchName,
                            recoveryCode = null
                        ).onFailure { err ->
                            Toast.makeText(context, err.message ?: "Unable to open WhatsApp", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test WhatsApp")
                }
                Button(
                    onClick = {
                        EmployerSecurityManager.setWhatsAppNumber(context, phoneInput)
                            .onSuccess {
                                Toast.makeText(context, "WhatsApp recovery number saved", Toast.LENGTH_SHORT).show()
                            }
                            .onFailure { err ->
                                Toast.makeText(context, err.message ?: "Invalid phone number", Toast.LENGTH_SHORT).show()
                            }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("employer_save_whatsapp_button")
                ) {
                    Text("Save Number")
                }
            }
        }
    }
}

@Composable
private fun HeroMiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.18f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmployerStatCard(
    label: String,
    value: String,
    sub: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChartCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            content()
        }
    }
}

private data class EmployerAnalyticsData(
    val periodSubtitle: String,
    val grossRevenueRm: Double,
    val netRevenueRm: Double,
    val scrapOutRm: Double,
    val refundOutRm: Double,
    val expenseOutRm: Double,
    val advanceOutRm: Double,
    val totalDeductionsRm: Double,
    val totalJobs: Long,
    val batteriesSold: Long,
    val avgJobValueRm: Double,
    val claimsCount: Int,
    val stockValueRm: Double,
    val stockUnits: Long,
    val scrapUnits: Long,
    val revenueTrend: List<TrendPoint>,
    val jobsTrend: List<TrendPoint>,
    val paymentSlices: List<DonutSlice>,
    val topProducts: List<RankedBarItem>,
    val riderPerformance: List<RankedBarItem>
)

private fun computeEmployerAnalytics(
    activeDate: String,
    period: AnalyticsPeriod,
    jobs: List<DailyJob>,
    riderRecords: List<RiderDailySales>,
    warrantyClaims: List<WarrantyClaim>,
    stockItems: List<StockItem>,
    scrapItems: List<ScrapItem>,
    buyTransactions: List<BuyTransactionRecord> = emptyList()
): EmployerAnalyticsData {
    val year = activeDate.take(4).toIntOrNull() ?: 2026
    val monthStr = activeDate.take(7)
    val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    val weekStart = ReportFormatter.shiftIsoDate(activeDate, -6)
    val inPeriod: (String) -> Boolean = when (period) {
        AnalyticsPeriod.DAILY -> { d -> d == activeDate }
        AnalyticsPeriod.WEEKLY -> { d -> d in weekStart..activeDate }
        AnalyticsPeriod.MONTHLY -> { d -> d.startsWith(monthStr) }
        AnalyticsPeriod.YEARLY -> { d -> d.startsWith("$year-") }
    }

    val periodSubtitle = when (period) {
        AnalyticsPeriod.DAILY -> ReportFormatter.formatDisplayDate(activeDate)
        AnalyticsPeriod.WEEKLY -> "${ReportFormatter.formatDisplayDate(ReportFormatter.shiftIsoDate(activeDate, -6))} – ${ReportFormatter.formatDisplayDate(activeDate)}"
        AnalyticsPeriod.MONTHLY -> ReportFormatter.isoDateToMonthLabel(activeDate)
        AnalyticsPeriod.YEARLY -> "Year $year (Jan – Dec)"
    }

    val pJobs = jobs.filter { inPeriod(it.date) }
    val pRiders = riderRecords.filter { inPeriod(it.reportDate) }
    val pClaims = warrantyClaims.filter { inPeriod(it.date) }
    val pTx = buyTransactions.filter { inPeriod(it.date) }

    // Per-day gross revenue avoids double-counting jobs vs rider daily sales AND restores rider-deducted Buy/Refund/Expense before subtracting outflows
    val allDates = (pJobs.map { it.date } + pRiders.map { it.reportDate } + pTx.map { it.date }).distinct()
    val grossRevByDate = allDates.associateWith { d ->
        val jobRev = pJobs.filter { it.date == d }.sumOf { it.netAmountRm }
        val riderRev = pRiders.filter { it.reportDate == d }.sumOf { it.dailySalesRm }
        val riderDeductedOnDay = pTx.filter { it.date == d }.sumOf { it.deductedAmountRm }
        maxOf(jobRev, riderRev + riderDeductedOnDay)
    }
    val dailyRevByDate = allDates.associateWith { d ->
        val gross = grossRevByDate[d] ?: 0.0
        val txOut = pTx.filter { it.date == d }.sumOf { it.amountRm }
        val advOut = pRiders.filter { it.reportDate == d }.sumOf { it.advanceRm }
        (gross - txOut - advOut).coerceAtLeast(0.0)
    }
    val grossRevenue = grossRevByDate.values.sum()
    val scrapOut = pTx.filter { it.type == BuyTransactionType.BUY_SCRAP }.sumOf { it.amountRm }
    val refundOut = pTx.filter { it.type == BuyTransactionType.REFUND }.sumOf { it.amountRm }
    val expenseOut = pTx.filter { it.type == BuyTransactionType.EXPENSE }.sumOf { it.amountRm }
    val advanceOut = pRiders.sumOf { it.advanceRm }
    val totalDeductions = scrapOut + refundOut + expenseOut + advanceOut
    val netRevenue = grossRevenue - totalDeductions
    val totalJobs = pJobs.sumOf { it.quantity }
    val batteriesSold = pJobs.filter { it.parsedJobType == JobType.BATTERY }.sumOf { it.quantity }
    val avgJob = if (totalJobs > 0L) grossRevenue / totalJobs else 0.0

    // Trend series
    val (revTrend, jobTrend) = when (period) {
        AnalyticsPeriod.DAILY -> {
            val label = activeDate.takeLast(2)
            val full = ReportFormatter.formatDisplayDate(activeDate)
            val types = listOf(
                JobType.BATTERY to "Bat",
                JobType.JUMPSTART to "Jump",
                JobType.TROUBLESHOOT to "Fix",
                JobType.CHARGING to "Chg",
                JobType.SECOND_HAND to "2nd"
            )
            val revPoints = types.map { (jt, short) ->
                val v = pJobs.filter { it.parsedJobType == jt }.sumOf { it.netAmountRm }
                TrendPoint(short, "${jt.label} ($full)", v)
            }.let { list ->
                if (list.all { it.value == 0.0 } && netRevenue > 0.0) {
                    listOf(TrendPoint(label, full, netRevenue))
                } else list
            }
            val jobPoints = types.map { (jt, short) ->
                TrendPoint(short, "${jt.label} ($full)", pJobs.filter { it.parsedJobType == jt }.sumOf { it.quantity }.toDouble())
            }
            revPoints to jobPoints
        }
        AnalyticsPeriod.WEEKLY -> {
            val days = (6 downTo 0).map { ReportFormatter.shiftIsoDate(activeDate, -it) }
            val rPts = days.map { d ->
                TrendPoint(
                    label = d.takeLast(2),
                    fullLabel = ReportFormatter.formatDisplayDate(d),
                    value = dailyRevByDate[d] ?: 0.0
                )
            }
            val jPts = days.map { d ->
                TrendPoint(
                    label = d.takeLast(2),
                    fullLabel = ReportFormatter.formatDisplayDate(d),
                    value = pJobs.filter { it.date == d }.sumOf { it.quantity }.toDouble()
                )
            }
            rPts to jPts
        }
        AnalyticsPeriod.MONTHLY -> {
            val cal = Calendar.getInstance().apply {
                val mIdx = (activeDate.substring(5, 7).toIntOrNull() ?: 1) - 1
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, mIdx)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val buckets = listOf(1..5, 6..10, 11..15, 16..20, 21..25, 26..maxDay)
            val rPts = buckets.map { range ->
                val keyPrefix = "$monthStr-"
                val sum = dailyRevByDate.entries.filter { (d, _) ->
                    d.startsWith(keyPrefix) && (d.takeLast(2).toIntOrNull() ?: 0) in range
                }.sumOf { it.value }
                TrendPoint("${range.first}-${range.last}", "Days ${range.first}–${range.last}", sum)
            }
            val jPts = buckets.map { range ->
                val sum = pJobs.filter { (it.date.takeLast(2).toIntOrNull() ?: 0) in range }
                    .sumOf { it.quantity }.toDouble()
                TrendPoint("${range.first}-${range.last}", "Days ${range.first}–${range.last}", sum)
            }
            rPts to jPts
        }
        AnalyticsPeriod.YEARLY -> {
            val rPts = (1..12).map { m ->
                val mPrefix = "%04d-%02d".format(year, m)
                val sum = dailyRevByDate.entries.filter { it.key.startsWith(mPrefix) }.sumOf { it.value }
                TrendPoint(monthNames[m - 1].take(1), "${monthNames[m - 1]} $year", sum)
            }
            val jPts = (1..12).map { m ->
                val mPrefix = "%04d-%02d".format(year, m)
                val sum = pJobs.filter { it.date.startsWith(mPrefix) }.sumOf { it.quantity }.toDouble()
                TrendPoint(monthNames[m - 1].take(1), "${monthNames[m - 1]} $year", sum)
            }
            rPts to jPts
        }
    }

    // Payment method donut
    val palette = listOf(
        ChargeEmerald500,
        CheerSkyMid,
        InfoSlateBlue,
        VoltAmber500,
        ScrapCrimson600,
        CautionAmber600
    )
    val paymentSlices = pJobs
        .filter { it.netAmountRm > 0.0 }
        .groupBy { it.parsedPaymentMethod?.label ?: it.paymentMethod.ifBlank { "Unspecified" } }
        .entries
        .sortedByDescending { e -> e.value.sumOf { it.netAmountRm } }
        .mapIndexed { idx, (label, list) ->
            val countsRider = PaymentMethod.countsForRiderSales(list.firstOrNull()?.paymentMethod)
            DonutSlice(
                label = label,
                value = list.sumOf { it.netAmountRm },
                count = list.sumOf { it.quantity },
                color = palette[idx % palette.size],
                badge = if (countsRider) "Rider Sales" else "Non-Rider"
            )
        }

    // Top products
    val topProducts = pJobs
        .filter { it.parsedJobType == JobType.BATTERY }
        .groupBy {
            listOf(it.batterySize, it.brandModel).filter { s -> s.isNotBlank() }.joinToString(" ").ifBlank { "Battery" }
        }
        .entries
        .map { (name, list) ->
            val qty = list.sumOf { it.quantity }
            val rev = list.sumOf { it.netAmountRm }
            Triple(name, qty, rev)
        }
        .sortedByDescending { it.second }
        .take(5)
        .mapIndexed { idx, (name, qty, rev) ->
            RankedBarItem(
                label = name,
                primaryValue = qty.toDouble(),
                displayText = "$qty unit(s)",
                subText = if (rev > 0.0) ReportFormatter.formatRm(rev) else "",
                color = if (idx == 0) ChargeEmerald500 else CheerSkyMid
            )
        }

    // Rider performance (combine daily records and assigned jobs)
    val riderNames = (pRiders.map { it.riderName } + pJobs.map { it.riderName })
        .map { it.trim().uppercase(Locale.US) }
        .filter { it.isNotBlank() && it != "WALK-IN" }
        .distinct()
    val riderPerf = riderNames.map { rName ->
        val rSales = pRiders.filter { it.riderName.equals(rName, ignoreCase = true) }.sumOf { it.dailySalesRm }
        val rDeducted = pTx.filter { it.deductedRiderName.equals(rName, ignoreCase = true) }.sumOf { it.deductedAmountRm }
        val jSales = pJobs.filter {
            it.riderName.equals(rName, ignoreCase = true) && PaymentMethod.countsForRiderSales(it.paymentMethod)
        }.sumOf { it.netAmountRm }
        val jobsCount = maxOf(
            pRiders.filter { it.riderName.equals(rName, ignoreCase = true) }.sumOf { it.dailyBatteryJobs },
            pJobs.filter {
                it.riderName.equals(rName, ignoreCase = true) &&
                    (it.parsedJobType == JobType.BATTERY || it.parsedJobType == JobType.SECOND_HAND)
            }.sumOf { it.quantity }
        )
        val bestSales = (maxOf(rSales + rDeducted, jSales) - rDeducted).coerceAtLeast(0.0)
        Triple(rName, bestSales, jobsCount)
    }.sortedByDescending { if (it.second > 0.0) it.second else it.third.toDouble() }
        .take(6)
        .mapIndexed { idx, (name, sales, cnt) ->
            RankedBarItem(
                label = name,
                primaryValue = if (sales > 0.0) sales else cnt.toDouble(),
                displayText = if (sales > 0.0) ReportFormatter.formatRm(sales) else "$cnt job(s)",
                subText = "$cnt battery job(s)",
                color = if (idx == 0) VoltAmber500 else CheerTealEnd
            )
        }

    return EmployerAnalyticsData(
        periodSubtitle = periodSubtitle,
        grossRevenueRm = grossRevenue,
        netRevenueRm = netRevenue,
        scrapOutRm = scrapOut,
        refundOutRm = refundOut,
        expenseOutRm = expenseOut,
        advanceOutRm = advanceOut,
        totalDeductionsRm = totalDeductions,
        totalJobs = totalJobs,
        batteriesSold = batteriesSold,
        avgJobValueRm = avgJob,
        claimsCount = pClaims.size,
        stockValueRm = stockItems.sumOf { (it.unitPriceRm ?: 0.0) * it.quantity },
        stockUnits = stockItems.sumOf { it.quantity },
        scrapUnits = scrapItems.sumOf { it.quantity },
        revenueTrend = revTrend,
        jobsTrend = jobTrend,
        paymentSlices = paymentSlices,
        topProducts = topProducts,
        riderPerformance = riderPerf
    )
}
