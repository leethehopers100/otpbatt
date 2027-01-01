package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.util.BuyTransactionStore
import com.example.util.BuyTransactionType
import com.example.R
import com.example.data.BranchSettings
import com.example.data.DailyJob
import com.example.data.JobType
import com.example.data.PaymentMethod
import com.example.data.ReportFormatter
import com.example.data.RiderCumulativeSummary
import com.example.data.ScrapItem
import com.example.data.SecondHandItem
import com.example.data.StockItem
import com.example.ui.components.CashflowSplitBar
import com.example.ui.components.ChartSegment
import com.example.ui.components.DonutRingChart
import com.example.ui.components.EmptyWorkspaceBanner
import com.example.ui.components.HeroCashflowGauge
import com.example.ui.components.HeroDualBars
import com.example.ui.components.HorizontalMeterBars
import com.example.ui.components.ProportionalBarChart
import com.example.ui.components.StatusPill
import com.example.ui.components.VerticalColumnChart
import com.example.ui.components.hudBracketOverlay
import com.example.ui.components.jobTypeColors
import com.example.ui.components.techGridBackground
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import com.example.ui.theme.CautionAmber100
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.ChargeEmerald100
import com.example.ui.theme.ChargeEmerald500
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.DashboardLayoutStyle
import com.example.ui.theme.LocalAppTemplatePalette
import com.example.ui.theme.InfoSlateBlue
import com.example.ui.theme.InfoSlateBlue100
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ScrapCrimson100
import com.example.ui.theme.ScrapCrimson600
import com.example.ui.theme.VoltAmber500

@Composable
fun OverviewScreen(
    settings: BranchSettings,
    activeDate: String,
    jobs: List<DailyJob>,
    allBranchJobs: List<DailyJob> = jobs,
    stockItems: List<StockItem>,
    secondHandItems: List<SecondHandItem>,
    scrapItems: List<ScrapItem>,
    riderSummaries: List<RiderCumulativeSummary>,
    isWorkspaceEmpty: Boolean,
    onOpenNewJob: () -> Unit,
    onOpenOtherJob: () -> Unit,
    onOpenServiceType: (JobType) -> Unit,
    onOpenStockIn: () -> Unit,
    onOpenShareReport: () -> Unit,
    onEditMonthlyReport: () -> Unit,
    onGoToJobs: () -> Unit,
    onGoToStock: () -> Unit,
    onGoToRiders: () -> Unit,
    onPreviewReceipt: (DailyJob) -> Unit = {},
    onOpenCustomerLookup: () -> Unit = {},
    dashboardStyle: DashboardLayoutStyle = DashboardLayoutStyle.NEURAL_DONUT
) {
    val context = LocalContext.current
    val tpl = LocalAppTemplatePalette.current
    val buyTxVersion by BuyTransactionStore.version.collectAsStateWithLifecycle()
    val todayBuyTx = remember(buyTxVersion, settings.id, activeDate) {
        BuyTransactionStore.getForBranch(context, settings.id).filter { it.date == activeDate }
    }
    val todayScrapBuyOut = remember(todayBuyTx) {
        todayBuyTx.filter { it.type == BuyTransactionType.BUY_SCRAP }.sumOf { it.amountRm }
    }
    val todayRefundOut = remember(todayBuyTx) {
        todayBuyTx.filter { it.type == BuyTransactionType.REFUND }.sumOf { it.amountRm }
    }
    val todayExpenseOut = remember(todayBuyTx) {
        todayBuyTx.filter { it.type == BuyTransactionType.EXPENSE }.sumOf { it.amountRm }
    }
    val todayAdvanceOut = remember(riderSummaries) {
        riderSummaries.sumOf { it.dayRecord?.advanceRm ?: 0.0 }
    }
    val riderSalesCurrentRm = remember(riderSummaries) {
        riderSummaries.sumOf { it.dailySalesRm }
    }
    val walkInSalesRm = remember(jobs) {
        jobs.filter {
            (it.riderName.isBlank() || it.riderName.equals("WALK-IN", ignoreCase = true)) &&
                PaymentMethod.countsForRiderSales(it.paymentMethod)
        }.sumOf { it.netAmountRm }
    }
    val riderDeductedOutRm = remember(todayBuyTx) {
        todayBuyTx.sumOf { it.deductedAmountRm }
    }
    val totalDailySalesGrossRm = riderSalesCurrentRm + walkInSalesRm + riderDeductedOutRm
    val todayCashOutTotal = todayScrapBuyOut + todayRefundOut + todayExpenseOut + todayAdvanceOut
    val netCashflowToday = totalDailySalesGrossRm - todayCashOutTotal
    val totalDailyJobs = jobs.sumOf { it.quantity }
    val totalClosingStock = stockItems.sumOf { it.quantity }
    val lowOrOutCount = stockItems.count { it.quantity <= it.lowStockThreshold }
    val totalScrap = scrapItems.sumOf { it.quantity }
    val totalSecondHand = secondHandItems.sumOf { it.quantity }
    var selectedReportJobType by remember { mutableStateOf<JobType?>(null) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isWorkspaceEmpty) {
                item {
                    EmptyWorkspaceBanner(
                        title = stringResource(id = R.string.empty_workspace_title),
                        description = stringResource(id = R.string.empty_workspace_desc),
                        onPrimaryAction = onOpenNewJob,
                        primaryActionLabel = "Start With First Job"
                    )
                }
            }

            // Hero Summary Card — adapts layout & visuals to selected DashboardLayoutStyle
            item {
                val heroShape = when (dashboardStyle) {
                    DashboardLayoutStyle.HUD_METRICS -> RoundedCornerShape(14.dp)
                    DashboardLayoutStyle.SIGNAL_COLUMNS -> RoundedCornerShape(20.dp)
                    else -> RoundedCornerShape(26.dp)
                }
                Surface(
                    color = tpl.heroMid,
                    shape = heroShape,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(tpl.heroStart, tpl.heroMid, tpl.heroEnd)
                                )
                            )
                            .then(
                                when (dashboardStyle) {
                                    DashboardLayoutStyle.NEURAL_DONUT -> Modifier.techGridBackground(
                                        lineColor = tpl.heroBadge.copy(alpha = 0.08f),
                                        stepDp = 22.dp
                                    )
                                    DashboardLayoutStyle.HUD_METRICS -> Modifier
                                        .techGridBackground(
                                            lineColor = Color.White.copy(alpha = 0.06f),
                                            stepDp = 18.dp
                                        )
                                        .hudBracketOverlay(
                                            bracketColor = tpl.heroBadge.copy(alpha = 0.85f),
                                            cornerLength = 18.dp,
                                            strokeWidth = 2.5.dp
                                        )
                                    DashboardLayoutStyle.SIGNAL_COLUMNS -> Modifier.drawBehind {
                                        drawCircle(
                                            color = tpl.heroBadge.copy(alpha = 0.14f),
                                            radius = size.minDimension * 0.65f,
                                            center = Offset(size.width * 0.88f, size.height * 0.85f)
                                        )
                                    }
                                    DashboardLayoutStyle.CLASSIC_BAR -> Modifier.drawBehind {
                                        drawCircle(
                                            color = Color.White.copy(alpha = 0.14f),
                                            radius = size.minDimension * 0.72f,
                                            center = Offset(size.width * 0.92f, size.height * 0.12f)
                                        )
                                        drawCircle(
                                            color = tpl.heroBadge.copy(alpha = 0.16f),
                                            radius = size.minDimension * 0.48f,
                                            center = Offset(size.width * 0.08f, size.height * 0.95f)
                                        )
                                    }
                                }
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${settings.branchName.uppercase()} BRANCH  •  ${ReportFormatter.formatDisplayDate(activeDate)}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = tpl.heroBadge
                                    )
                                    Text(
                                        text = (if (netCashflowToday < 0.0) "-" else "") +
                                            ReportFormatter.formatRm(kotlin.math.abs(netCashflowToday)),
                                        style = MaterialTheme.typography.displayMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = when {
                                            todayCashOutTotal > 0.0 && walkInSalesRm > 0.0 ->
                                                "Net after -${ReportFormatter.formatRm(todayCashOutTotal)} out • Gross ${ReportFormatter.formatRm(totalDailySalesGrossRm)} (Walk-In ${ReportFormatter.formatRm(walkInSalesRm)})"
                                            todayCashOutTotal > 0.0 ->
                                                "Net after -${ReportFormatter.formatRm(todayCashOutTotal)} out • Gross ${ReportFormatter.formatRm(totalDailySalesGrossRm)}"
                                            walkInSalesRm > 0.0 ->
                                                "Daily Sales • incl. Walk-In ${ReportFormatter.formatRm(walkInSalesRm)}"
                                            else -> "Daily Rider Sales Revenue"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (dashboardStyle == DashboardLayoutStyle.NEURAL_DONUT) {
                                        HeroCashflowGauge(
                                            salesIn = totalDailySalesGrossRm,
                                            cashOut = todayCashOutTotal,
                                            accentColor = tpl.heroBadge
                                        )
                                    } else if (dashboardStyle == DashboardLayoutStyle.SIGNAL_COLUMNS) {
                                        HeroDualBars(
                                            salesIn = totalDailySalesGrossRm,
                                            cashOut = todayCashOutTotal,
                                            inColor = tpl.heroBadge
                                        )
                                    }
                                    FilledTonalIconButton(
                                        onClick = onOpenShareReport,
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = Color.White,
                                            contentColor = tpl.heroMid
                                        ),
                                        modifier = Modifier.testTag("hero_share_report_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = "Share daily report"
                                        )
                                    }
                                }
                            }

                            if (dashboardStyle == DashboardLayoutStyle.HUD_METRICS) {
                                // Crisp compact HUD divider readout bar
                                Surface(
                                    color = Color.Black.copy(alpha = 0.28f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, tpl.heroBadge.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("JOBS", style = MaterialTheme.typography.labelSmall, color = tpl.heroBadge)
                                            Text(totalDailyJobs.toString(), style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = Color.White)
                                        }
                                        Box(modifier = Modifier.width(1.dp).height(26.dp).background(Color.White.copy(alpha = 0.2f)))
                                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("STOCK", style = MaterialTheme.typography.labelSmall, color = tpl.heroBadge)
                                            Text("$totalClosingStock", style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = Color.White)
                                        }
                                        Box(modifier = Modifier.width(1.dp).height(26.dp).background(Color.White.copy(alpha = 0.2f)))
                                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                            Text("SCRAP", style = MaterialTheme.typography.labelSmall, color = tpl.heroBadge)
                                            Text(totalScrap.toString(), style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = Color.White)
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HeroMetricPill(
                                        label = "Daily Jobs",
                                        value = totalDailyJobs.toString(),
                                        modifier = Modifier.weight(1f)
                                    )
                                    HeroMetricPill(
                                        label = "Closing Stock",
                                        value = "$totalClosingStock",
                                        modifier = Modifier.weight(1.2f)
                                    )
                                    HeroMetricPill(
                                        label = "Scrap (${settings.reportMonthLabel.take(3)})",
                                        value = totalScrap.toString(),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Actions Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Rounded.Add,
                        label = "Add Job",
                        tint = ChargeEmerald600,
                        onClick = onOpenNewJob,
                        testTag = "quick_add_job",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Build,
                        label = "Add Service",
                        tint = CautionAmber600,
                        onClick = onOpenOtherJob,
                        testTag = "quick_add_service",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.LocalShipping,
                        label = "Stock In",
                        tint = InfoSlateBlue,
                        onClick = onOpenStockIn,
                        testTag = "quick_stock_in",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Search,
                        label = "Lookup",
                        tint = InfoSlateBlue,
                        onClick = onOpenCustomerLookup,
                        testTag = "quick_customer_lookup",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Daily Cashflow & Net Summary Card
            item {
                val netPositive = netCashflowToday >= 0.0
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        1.dp,
                        if (netPositive) ChargeEmerald600.copy(alpha = 0.35f)
                        else ScrapCrimson600.copy(alpha = 0.35f)
                    ),
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("overview_cashflow_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "DAILY CASHFLOW",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Sales In minus Scrap, Refund, Expense & Advance",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = (if (netPositive) "+" else "-") + ReportFormatter.formatRm(kotlin.math.abs(netCashflowToday)),
                                containerColor = if (netPositive) ChargeEmerald100 else ScrapCrimson100,
                                contentColor = if (netPositive) ChargeEmerald600 else ScrapCrimson600
                            )
                        }
                        if (dashboardStyle != DashboardLayoutStyle.CLASSIC_BAR) {
                            CashflowSplitBar(
                                salesIn = totalDailySalesGrossRm,
                                cashOut = todayCashOutTotal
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
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                    Text("Sales In", style = MaterialTheme.typography.labelSmall, color = ChargeEmerald600)
                                    Text(
                                        ReportFormatter.formatRm(totalDailySalesGrossRm),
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
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                    Text("Total Out", style = MaterialTheme.typography.labelSmall, color = ScrapCrimson600)
                                    Text(
                                        ReportFormatter.formatRm(todayCashOutTotal),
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
                                        ReportFormatter.formatRm(todayScrapBuyOut),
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
                                        ReportFormatter.formatRm(todayRefundOut),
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
                                        ReportFormatter.formatRm(todayExpenseOut),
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
                                        ReportFormatter.formatRm(todayAdvanceOut),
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

            // Quick Unlimited Services Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Quick Services",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            StatusPill(
                                text = "No stock limit",
                                containerColor = InfoSlateBlue100,
                                contentColor = InfoSlateBlue
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            JobType.coreServiceTypes.forEach { serviceType ->
                                val (bg, fg) = jobTypeColors(serviceType)
                                Surface(
                                    color = bg,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenServiceType(serviceType) }
                                        .testTag("quick_service_${serviceType.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = serviceType.shortLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = fg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "+ Add",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = fg.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Low Stock Alert Strip
            if (lowOrOutCount > 0) {
                item {
                    Surface(
                        color = ScrapCrimson100,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onGoToStock)
                            .testTag("low_stock_alert_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = ScrapCrimson600,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "$lowOrOutCount battery SKUs are low or out of stock. Tap to restock.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = ScrapCrimson600,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Overall Monthly Sales Report Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Overall Sales Report",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = settings.reportMonthLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${settings.totalMonthlyServices}",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                TextButton(
                                    onClick = onEditMonthlyReport,
                                    modifier = Modifier.testTag("edit_monthly_report_button")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Edit")
                                }
                            }
                        }

                        val chartSegments = listOf(
                            ChartSegment("Batteries", settings.batteriesSold.toFloat(), ChargeEmerald500),
                            ChartSegment("Warranty", (settings.warrantyCount + settings.freeWarrantyCount).toFloat(), CautionAmber600),
                            ChartSegment("Troubleshoot", settings.troubleshootCount.toFloat(), InfoSlateBlue),
                            ChartSegment("Jumpstart", settings.jumpstartCount.toFloat(), VoltAmber500),
                            ChartSegment("2nd-Hand", settings.secondHandCount.toFloat(), ScrapCrimson600)
                        )
                        val resolveSegmentJobType: (ChartSegment) -> JobType? = { seg ->
                            when (seg.label) {
                                "Batteries" -> JobType.BATTERY
                                "Warranty" -> if (settings.warrantyCount == 0L && settings.freeWarrantyCount > 0L) JobType.FREE_WARRANTY else JobType.WARRANTY
                                "Troubleshoot" -> JobType.TROUBLESHOOT
                                "Jumpstart" -> JobType.JUMPSTART
                                "2nd-Hand" -> JobType.SECOND_HAND
                                else -> null
                            }
                        }

                        when (dashboardStyle) {
                            DashboardLayoutStyle.CLASSIC_BAR -> {
                                ProportionalBarChart(segments = chartSegments)
                            }
                            DashboardLayoutStyle.NEURAL_DONUT -> {
                                DonutRingChart(
                                    segments = chartSegments,
                                    centerValue = settings.totalMonthlyServices.toString(),
                                    centerLabel = "Total Jobs",
                                    onSegmentClick = { seg -> resolveSegmentJobType(seg)?.let { selectedReportJobType = it } }
                                )
                            }
                            DashboardLayoutStyle.SIGNAL_COLUMNS -> {
                                VerticalColumnChart(
                                    segments = chartSegments,
                                    onSegmentClick = { seg -> resolveSegmentJobType(seg)?.let { selectedReportJobType = it } }
                                )
                            }
                            DashboardLayoutStyle.HUD_METRICS -> {
                                HorizontalMeterBars(
                                    segments = chartSegments,
                                    onSegmentClick = { seg -> resolveSegmentJobType(seg)?.let { selectedReportJobType = it } }
                                )
                            }
                        }

                        Text(
                            text = if (dashboardStyle == DashboardLayoutStyle.CLASSIC_BAR) {
                                "Tap any category below to view detailed records"
                            } else {
                                "Tap any chart item or category below for detailed records"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniStatBox(
                                label = "Batteries",
                                count = settings.batteriesSold,
                                accent = ChargeEmerald600,
                                onClick = { selectedReportJobType = JobType.BATTERY },
                                testTag = "overall_stat_batteries",
                                modifier = Modifier.weight(1f)
                            )
                            MiniStatBox(
                                label = "Warranty",
                                count = settings.warrantyCount,
                                accent = CautionAmber600,
                                onClick = { selectedReportJobType = JobType.WARRANTY },
                                testTag = "overall_stat_warranty",
                                modifier = Modifier.weight(1f)
                            )
                            MiniStatBox(
                                label = "Free Warr.",
                                count = settings.freeWarrantyCount,
                                accent = ScrapCrimson600,
                                onClick = { selectedReportJobType = JobType.FREE_WARRANTY },
                                testTag = "overall_stat_free_warranty",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniStatBox(
                                label = "Jumpstart",
                                count = settings.jumpstartCount,
                                accent = VoltAmber500,
                                onClick = { selectedReportJobType = JobType.JUMPSTART },
                                testTag = "overall_stat_jumpstart",
                                modifier = Modifier.weight(1f)
                            )
                            MiniStatBox(
                                label = "Troubleshoot",
                                count = settings.troubleshootCount,
                                accent = InfoSlateBlue,
                                onClick = { selectedReportJobType = JobType.TROUBLESHOOT },
                                testTag = "overall_stat_troubleshoot",
                                modifier = Modifier.weight(1f)
                            )
                            MiniStatBox(
                                label = "Charging",
                                count = settings.chargingCount,
                                accent = MaterialTheme.colorScheme.primary,
                                onClick = { selectedReportJobType = JobType.CHARGING },
                                testTag = "overall_stat_charging",
                                modifier = Modifier.weight(1f)
                            )
                            MiniStatBox(
                                label = "2nd-Hand",
                                count = settings.secondHandCount,
                                accent = MaterialTheme.colorScheme.onSurfaceVariant,
                                onClick = { selectedReportJobType = JobType.SECOND_HAND },
                                testTag = "overall_stat_second_hand",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Inventory Snapshot Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SnapshotCard(
                        icon = Icons.Rounded.Inventory2,
                        title = "2nd-Hand Stock",
                        value = "$totalSecondHand units",
                        subtitle = "${secondHandItems.sumOf { it.floatingQty }} floating",
                        onClick = onGoToStock,
                        modifier = Modifier.weight(1f)
                    )
                    SnapshotCard(
                        icon = Icons.Rounded.Recycling,
                        title = "Scrap Report",
                        value = "$totalScrap units",
                        subtitle = settings.reportMonthLabel,
                        onClick = onGoToStock,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Daily Jobs Preview Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daily Job List ($totalDailyJobs)",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(onClick = onGoToJobs) {
                        Text("See all")
                    }
                }
            }

            if (jobs.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "No jobs recorded on ${ReportFormatter.formatDisplayDate(activeDate)}. Tap Log Job to record sales.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(jobs.take(5), key = { it.id }) { job ->
                    val (bg, fg) = jobTypeColors(job.parsedJobType)
                    var isExpanded by remember(job.id) { mutableStateOf(false) }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        tonalElevation = 0.5.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { isExpanded = !isExpanded }
                            .testTag("overview_job_card_${job.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = job.batterySize,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = job.brandModel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "×${job.quantity}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (job.netAmountRm > 0.0 || job.discountRm > 0.0) {
                                        ReportFormatter.formatRm(job.netAmountRm)
                                    } else "-",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                    color = if (job.netAmountRm > 0.0) ChargeEmerald600 else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isExpanded) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(job.parsedJobType.shortLabel, bg, fg)
                                    Text(job.riderName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (job.discountRm > 0.0) {
                                        StatusPill("-${ReportFormatter.formatRm(job.discountRm)}", CautionAmber100, CautionAmber600)
                                    }
                                    if (job.extraRm > 0.0) {
                                        StatusPill("+${ReportFormatter.formatRm(job.extraRm)}", ChargeEmerald100, ChargeEmerald600)
                                    }
                                    if (job.otherExtraRm > 0.0) {
                                        StatusPill("O:${ReportFormatter.formatRm(job.otherExtraRm)}", InfoSlateBlue100, InfoSlateBlue)
                                    }
                                }
                                if (job.hasCustomerInfo) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DirectionsCar,
                                            contentDescription = "Customer",
                                            tint = InfoSlateBlue,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = listOfNotNull(
                                                job.customerPlate.takeIf { it.isNotBlank() },
                                                job.customerPhone.takeIf { it.isNotBlank() }
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (job.note.isNotBlank()) {
                                    Surface(
                                        color = CautionAmber100.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.StickyNote2,
                                                contentDescription = "Sales note",
                                                tint = CautionAmber600,
                                                modifier = Modifier.size(14.dp).padding(top = 1.dp)
                                            )
                                            Text(
                                                text = job.note,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = { onPreviewReceipt(job) },
                                        modifier = Modifier.testTag("overview_job_receipt_button_${job.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PictureAsPdf,
                                            contentDescription = "Preview PDF receipt",
                                            tint = ChargeEmerald600,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Preview PDF", color = ChargeEmerald600)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Riders quick card
            if (riderSummaries.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Rider Sales Snapshot",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(onClick = onGoToRiders) { Text("Details") }
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        riderSummaries.take(4).chunked(2).forEach { rowRiders ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                rowRiders.forEach { r ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(18.dp),
                                        tonalElevation = 1.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable(onClick = onGoToRiders)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(r.riderName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                StatusPill("${r.dailyBatteryJobs} jobs", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                            }
                                            Text(
                                                text = ReportFormatter.formatRm(r.dailySalesRm),
                                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                                                color = ChargeEmerald600
                                            )
                                            Text(
                                                text = "${r.monthlyJobsTotal} monthly jobs",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                if (rowRiders.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    selectedReportJobType?.let { jobType ->
        val monthPrefix = activeDate.take(7)
        val matchingJobs = remember(allBranchJobs, monthPrefix, jobType) {
            allBranchJobs
                .filter { it.date.startsWith(monthPrefix) && it.parsedJobType == jobType }
                .sortedWith(compareByDescending<DailyJob> { it.date }.thenByDescending { it.id })
        }
        val totalQty = matchingJobs.sumOf { it.quantity }
        val totalRm = matchingJobs.sumOf { it.netAmountRm }
        val (badgeBg, badgeFg) = jobTypeColors(jobType)

        AlertDialog(
            onDismissRequest = { selectedReportJobType = null },
            shape = RoundedCornerShape(24.dp),
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = jobType.label,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        StatusPill(
                            text = "$totalQty units",
                            containerColor = badgeBg,
                            contentColor = badgeFg
                        )
                    }
                    Text(
                        text = "${settings.reportMonthLabel}${if (totalRm > 0.0) " • ${ReportFormatter.formatRm(totalRm)}" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                if (matchingJobs.isEmpty()) {
                    Text(
                        text = "No ${jobType.label.lowercase()} job entries recorded for ${settings.reportMonthLabel}. Note: manual counter edits do not create individual job rows.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(matchingJobs, key = { it.id }) { job ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = listOf(job.batterySize, job.brandModel)
                                                .map { it.trim() }
                                                .filter { it.isNotBlank() }
                                                .joinToString(" ")
                                                .ifBlank { jobType.label.uppercase() },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            modifier = Modifier.weight(1f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "×${job.quantity}",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${ReportFormatter.formatDisplayDate(job.date)} • ${job.riderName.ifBlank { "WALK-IN" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (job.netAmountRm > 0.0) {
                                            Text(
                                                text = ReportFormatter.formatRm(job.netAmountRm),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = MonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = ChargeEmerald600
                                            )
                                        }
                                    }
                                    if (job.hasCustomerInfo) {
                                        Text(
                                            text = listOfNotNull(
                                                job.customerPlate.takeIf { it.isNotBlank() },
                                                job.customerPhone.takeIf { it.isNotBlank() }
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = InfoSlateBlue
                                        )
                                    }
                                    if (job.note.isNotBlank()) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        Text(
                                            text = job.note.trim(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedReportJobType = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun HeroMetricPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color.White.copy(alpha = 0.22f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.90f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniStatBox(
    label: String,
    count: Long,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Box(
                modifier = Modifier
                    .width(18.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SnapshotCard(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
