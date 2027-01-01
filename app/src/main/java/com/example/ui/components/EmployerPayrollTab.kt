package com.example.ui.components

import android.widget.Toast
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DailyJob
import com.example.data.ReportFormatter
import com.example.data.RiderDailySales
import com.example.data.RiderProfile
import com.example.ui.theme.CautionAmber100
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.ChargeEmerald100
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.InfoSlateBlue
import com.example.ui.theme.LocalAppTemplatePalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ScrapCrimson600
import com.example.util.CalculatedPayslip
import com.example.util.EmployeeMonthlyAutoData
import com.example.util.EmployeePayrollProfile
import com.example.util.EpfWageBase
import com.example.util.PayrollStore
import com.example.util.PayslipPdfHelper
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToLong

@Composable
fun EmployerPayrollTab(
    branchId: String,
    branchName: String,
    activeDate: String,
    riderProfiles: List<RiderProfile>,
    riderRecords: List<RiderDailySales>,
    jobs: List<DailyJob>,
    onSaveRiderDaily: (RiderDailySales, String?) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tpl = LocalAppTemplatePalette.current

    var monthKey by remember(activeDate) {
        mutableStateOf(activeDate.take(7).ifBlank { ReportFormatter.todayIsoDate().take(7) })
    }
    var refreshTick by remember { mutableIntStateOf(0) }
    var showRateDialog by remember { mutableStateOf(false) }
    var showAddStaffDialog by remember { mutableStateOf(false) }
    var editingPayslip by remember { mutableStateOf<CalculatedPayslip?>(null) }
    var shareNotePayload by remember { mutableStateOf<Pair<String, String>?>(null) }

    val branchBatteryRate = remember(branchId, refreshTick) {
        PayrollStore.getBatteryRate(context, branchId)
    }
    val customStaff = remember(branchId, refreshTick) {
        PayrollStore.getCustomStaff(context, branchId)
    }
    val autoList = remember(monthKey, riderProfiles, customStaff, riderRecords, jobs) {
        PayrollStore.computeAutoMonthlyData(
            monthKey = monthKey,
            riderProfiles = riderProfiles,
            customStaff = customStaff,
            riderRecords = riderRecords,
            jobs = jobs
        )
    }
    // One-time migration: if a linked rider already had legacy Payroll overrides saved locally,
    // push them into RiderDailySales so Riders and Payroll match immediately with zero data loss.
    LaunchedEffect(branchId, monthKey, autoList) {
        if (riderProfiles.isEmpty() && riderRecords.isEmpty()) return@LaunchedEffect
        var migratedAny = false
        autoList.filter { it.isLinkedRider }.forEach { auto ->
            val profile = PayrollStore.loadEmployeeProfile(
                context = context,
                branchId = branchId,
                monthKey = monthKey,
                displayName = auto.displayName
            )
            val hasOverride = profile.overrideBatteryQty != null ||
                profile.overrideExtraRm != null ||
                profile.overrideOtherExtraRm != null ||
                profile.overrideMedicalRm != null ||
                profile.overrideAdvanceRm != null
            if (hasOverride) {
                syncRiderMonthlyTargets(
                    branchId = branchId,
                    activeDate = activeDate,
                    monthKey = monthKey,
                    auto = auto,
                    targetBatteryUnits = profile.overrideBatteryQty ?: auto.batteryUnits,
                    targetExtraRm = profile.overrideExtraRm ?: auto.extraRm,
                    targetOtherExtraRm = profile.overrideOtherExtraRm ?: auto.otherExtraRm,
                    targetMedicalRm = profile.overrideMedicalRm ?: auto.medicalRm,
                    targetAdvanceRm = profile.overrideAdvanceRm ?: auto.advanceRm,
                    riderRecords = riderRecords,
                    onSaveRiderDaily = onSaveRiderDaily
                )
                PayrollStore.saveEmployeeProfile(
                    context = context,
                    branchId = branchId,
                    monthKey = monthKey,
                    profile = profile.copy(
                        overrideBatteryQty = null,
                        overrideExtraRm = null,
                        overrideOtherExtraRm = null,
                        overrideMedicalRm = null,
                        overrideAdvanceRm = null
                    )
                )
                migratedAny = true
            }
        }
        if (migratedAny) {
            refreshTick++
        }
    }

    val payslips = remember(branchId, monthKey, branchBatteryRate, autoList, refreshTick) {
        autoList.map { auto ->
            val profile = PayrollStore.loadEmployeeProfile(
                context = context,
                branchId = branchId,
                monthKey = monthKey,
                displayName = auto.displayName
            )
            PayrollStore.calculatePayslip(
                monthKey = monthKey,
                branchBatteryRateRm = branchBatteryRate,
                auto = auto,
                profile = profile,
                applyOverrides = !auto.isLinkedRider
            )
        }
    }

    val monthLabel = remember(monthKey) { ReportFormatter.isoDateToMonthLabel("$monthKey-01") }
    val totalNetPay = remember(payslips) { payslips.sumOf { it.netPayRm } }
    val totalGrossPay = remember(payslips) { payslips.sumOf { it.grossPayRm } }
    val totalEpfAll = remember(payslips) { payslips.sumOf { it.epfEmployeeRm + it.epfEmployerRm } }
    val totalSocsoAll = remember(payslips) { payslips.sumOf { it.socsoEmployeeRm + it.socsoEmployerRm } }
    val totalEmployerCost = remember(payslips) { payslips.sumOf { it.totalEmployerCostRm } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 820.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Month Switcher
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { monthKey = PayrollStore.shiftMonthKey(monthKey, -1) },
                        modifier = Modifier.testTag("payroll_prev_month")
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = monthLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${payslips.size} employee${if (payslips.size == 1) "" else "s"} • Auto-synced",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { monthKey = PayrollStore.shiftMonthKey(monthKey, 1) },
                        modifier = Modifier.testTag("payroll_next_month")
                    ) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                    }
                }
            }
        }

        // Hero Summary Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.linearGradient(
                            listOf(tpl.heroStart, tpl.heroMid, tpl.heroEnd)
                        ),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TOTAL NET PAYABLE",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        Surface(
                            color = tpl.heroBadge.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Cost: ${ReportFormatter.formatRm(totalEmployerCost)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = ReportFormatter.formatRm(totalNetPay),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color.White
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PayrollHeroMini("Gross", ReportFormatter.formatRm(totalGrossPay), Modifier.weight(1f))
                        PayrollHeroMini("KWSP/EPF", ReportFormatter.formatRm(totalEpfAll), Modifier.weight(1f))
                        PayrollHeroMini("SOCSO", ReportFormatter.formatRm(totalSocsoAll), Modifier.weight(1f))
                    }
                }
            }
        }

        // Editable Battery Rate Card + Action buttons
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryChargingFull,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Battery Sales Pay Rate",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${ReportFormatter.formatRm(branchBatteryRate)} per battery unit",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    OutlinedButton(
                        onClick = { showRateDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("payroll_edit_rate_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit Rate")
                    }
                }
            }
        }

        // Add Staff + Share Summary row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showAddStaffDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("payroll_add_staff_button")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Staff", maxLines = 1)
                }
                Button(
                    enabled = payslips.isNotEmpty(),
                    onClick = {
                        val note = PayrollStore.buildSummaryNote(branchName, monthLabel, payslips)
                        shareNotePayload = "Payroll Summary" to note
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("payroll_share_summary_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Summary", maxLines = 1)
                }
            }
        }

        if (payslips.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No employees yet",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Riders appear here automatically. Tap Add Staff to add office or workshop employees.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(payslips, key = { "${monthKey}_${it.employeeKey}" }) { p ->
                EmployeePayslipCard(
                    payslip = p,
                    onEdit = { editingPayslip = p },
                    onShare = {
                        val note = PayrollStore.buildPayslipNote(branchName, p)
                        shareNotePayload = "Payslip — ${p.displayName}" to note
                    },
                    onSharePdf = {
                        scope.launch {
                            val res = PayslipPdfHelper.generateAndSharePayslip(context, branchName, p)
                            if (res.isFailure) {
                                Toast.makeText(
                                    context,
                                    "Could not generate PDF: ${res.exceptionOrNull()?.message ?: "error"}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showRateDialog) {
        EditBatteryRateDialog(
            currentRate = branchBatteryRate,
            onDismiss = { showRateDialog = false },
            onSave = { newRate ->
                PayrollStore.setBatteryRate(context, branchId, newRate)
                refreshTick++
                showRateDialog = false
                Toast.makeText(
                    context,
                    "Battery rate set to ${ReportFormatter.formatRm(newRate)} / unit",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    if (showAddStaffDialog) {
        AddStaffDialog(
            onDismiss = { showAddStaffDialog = false },
            onAdd = { name ->
                val updated = (customStaff + name.trim().uppercase())
                    .distinctBy { PayrollStore.normalizeKey(it) }
                PayrollStore.saveCustomStaff(context, branchId, updated)
                refreshTick++
                showAddStaffDialog = false
                Toast.makeText(context, "Added ${name.trim().uppercase()}", Toast.LENGTH_SHORT).show()
            }
        )
    }

    editingPayslip?.let { target ->
        EditPayslipDialog(
            payslip = target,
            branchBatteryRate = branchBatteryRate,
            onDismiss = { editingPayslip = null },
            onSave = { updatedProfile ->
                if (target.auto.isLinkedRider) {
                    val auto = target.auto
                    syncRiderMonthlyTargets(
                        branchId = branchId,
                        activeDate = activeDate,
                        monthKey = monthKey,
                        auto = auto,
                        targetBatteryUnits = updatedProfile.overrideBatteryQty ?: auto.batteryUnits,
                        targetExtraRm = updatedProfile.overrideExtraRm ?: auto.extraRm,
                        targetOtherExtraRm = updatedProfile.overrideOtherExtraRm ?: auto.otherExtraRm,
                        targetMedicalRm = updatedProfile.overrideMedicalRm ?: auto.medicalRm,
                        targetAdvanceRm = updatedProfile.overrideAdvanceRm ?: auto.advanceRm,
                        riderRecords = riderRecords,
                        onSaveRiderDaily = onSaveRiderDaily
                    )
                    PayrollStore.saveEmployeeProfile(
                        context = context,
                        branchId = branchId,
                        monthKey = monthKey,
                        profile = updatedProfile.copy(
                            overrideBatteryQty = null,
                            overrideExtraRm = null,
                            overrideOtherExtraRm = null,
                            overrideMedicalRm = null,
                            overrideAdvanceRm = null
                        )
                    )
                    refreshTick++
                    editingPayslip = null
                    Toast.makeText(
                        context,
                        "Payslip & Rider synced for ${target.displayName}",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    PayrollStore.saveEmployeeProfile(
                        context = context,
                        branchId = branchId,
                        monthKey = monthKey,
                        profile = updatedProfile
                    )
                    refreshTick++
                    editingPayslip = null
                    Toast.makeText(context, "Payslip saved for ${target.displayName}", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    shareNotePayload?.let { (title, note) ->
        ShareReportDialog(
            reportText = note,
            onDismiss = { shareNotePayload = null },
            onCopied = {
                shareNotePayload = null
                Toast.makeText(context, "$title copied", Toast.LENGTH_SHORT).show()
            },
            title = title,
            subtitle = monthLabel
        )
    }
}

@Composable
private fun PayrollHeroMini(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color.White.copy(alpha = 0.16f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmployeePayslipCard(
    payslip: CalculatedPayslip,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onSharePdf: () -> Unit = {}
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payroll_card_${payslip.employeeKey}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = payslip.displayName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${payslip.batteryUnits} batteries × ${ReportFormatter.formatRm(payslip.effectiveBatteryRateRm)} = ${ReportFormatter.formatRm(payslip.batteryPayRm)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Surface(
                    color = ChargeEmerald100,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = ReportFormatter.formatRm(payslip.netPayRm),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = ChargeEmerald600,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Earnings & Deductions pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PayrollMiniChip("Basic ${fmtShort(payslip.basicSalaryRm)}", MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.colorScheme.onSurface)
                if (payslip.commissionRm > 0.0) PayrollMiniChip("Comm ${fmtShort(payslip.commissionRm)}", ChargeEmerald100, ChargeEmerald600)
                if (payslip.otPayRm > 0.0) PayrollMiniChip("OT ${fmtShort(payslip.otPayRm)}", ChargeEmerald100, ChargeEmerald600)
                if (payslip.extraRm > 0.0) PayrollMiniChip("Extra ${fmtShort(payslip.extraRm)}", ChargeEmerald100, ChargeEmerald600)
                if (payslip.otherExtraRm > 0.0) PayrollMiniChip("Other ${fmtShort(payslip.otherExtraRm)}", ChargeEmerald100, ChargeEmerald600)
                if (payslip.medicalRm > 0.0) PayrollMiniChip("Med ${fmtShort(payslip.medicalRm)}", ChargeEmerald100, ChargeEmerald600)
                if (payslip.epfEmployeeRm > 0.0) PayrollMiniChip("EPF -${fmtShort(payslip.epfEmployeeRm)}", CautionAmber100, CautionAmber600)
                if (payslip.socsoEmployeeRm > 0.0) PayrollMiniChip("SOCSO -${fmtShort(payslip.socsoEmployeeRm)}", CautionAmber100, CautionAmber600)
                if (payslip.advanceRm > 0.0) PayrollMiniChip("Adv -${fmtShort(payslip.advanceRm)}", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Er Cost: EPF ${fmtShort(payslip.epfEmployerRm)} • SOCSO ${fmtShort(payslip.socsoEmployerRm)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onSharePdf,
                        modifier = Modifier.testTag("payroll_pdf_${payslip.employeeKey}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = "Share PDF payslip for ${payslip.displayName}",
                            tint = ScrapCrimson600,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share payslip for ${payslip.displayName}",
                            tint = InfoSlateBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit payslip for ${payslip.displayName}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PayrollMiniChip(text: String, bg: Color, fg: Color) {
    Surface(color = bg, shape = RoundedCornerShape(6.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFontFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = fg,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun EditBatteryRateDialog(
    currentRate: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var rateText by remember { mutableStateOf(formatNumInput(currentRate)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = { Text("Battery Sales Pay Rate") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Amount paid to the worker for every 1 battery sold. Applies to all employees unless individually overridden.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("RM per 1 Battery") },
                    prefix = { Text("RM ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payroll_rate_input")
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                onClick = { onSave((rateText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)) },
                modifier = Modifier.testTag("payroll_save_rate_button")
            ) { Text("Save Rate") }
        }
    )
}

@Composable
private fun AddStaffDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = { Text("Add Staff Member") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Staff Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payroll_staff_name_input")
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                enabled = name.trim().isNotEmpty(),
                onClick = { onAdd(name) },
                modifier = Modifier.testTag("payroll_confirm_add_staff_button")
            ) { Text("Add") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditPayslipDialog(
    payslip: CalculatedPayslip,
    branchBatteryRate: Double,
    onDismiss: () -> Unit,
    onSave: (EmployeePayrollProfile) -> Unit
) {
    val p = payslip.profile
    val auto = payslip.auto

    var basicText by remember { mutableStateOf(formatNumInput(p.basicSalaryRm)) }
    var customBatRateText by remember { mutableStateOf(p.customBatteryRateRm?.let(::formatNumInput).orEmpty()) }
    var batteryQtyText by remember { mutableStateOf((p.overrideBatteryQty ?: auto.batteryUnits).toString()) }
    var commissionText by remember { mutableStateOf(formatNumInput(p.commissionRm)) }
    var otHoursText by remember { mutableStateOf(formatNumInput(p.otHours)) }
    var otRateText by remember { mutableStateOf(formatNumInput(p.otRatePerHourRm)) }
    var extraText by remember { mutableStateOf(formatNumInput(p.overrideExtraRm ?: auto.extraRm)) }
    var otherExtraText by remember { mutableStateOf(formatNumInput(p.overrideOtherExtraRm ?: auto.otherExtraRm)) }
    var medicalText by remember { mutableStateOf(formatNumInput(p.overrideMedicalRm ?: auto.medicalRm)) }
    var advanceText by remember { mutableStateOf(formatNumInput(p.overrideAdvanceRm ?: auto.advanceRm)) }

    var epfEnabled by remember { mutableStateOf(p.epfEnabled) }
    var epfBase by remember { mutableStateOf(p.epfWageBase) }
    var epfEmpPctText by remember { mutableStateOf(formatNumInput(p.epfEmployeePercent)) }
    var epfErPctText by remember { mutableStateOf(formatNumInput(p.epfEmployerPercent)) }

    var socsoEnabled by remember { mutableStateOf(p.socsoEnabled) }
    var socsoAuto by remember { mutableStateOf(p.socsoAutoEstimate) }
    var socsoEmpText by remember { mutableStateOf(formatNumInput(p.manualSocsoEmployeeRm)) }
    var socsoErText by remember { mutableStateOf(formatNumInput(p.manualSocsoEmployerRm)) }

    fun buildCandidate(): EmployeePayrollProfile {
        val batQtyParsed = if (batteryQtyText.isBlank()) 0L else batteryQtyText.toLongOrNull()
        val extraParsed = if (extraText.isBlank()) 0.0 else extraText.toDoubleOrNull()
        val otherParsed = if (otherExtraText.isBlank()) 0.0 else otherExtraText.toDoubleOrNull()
        val medParsed = if (medicalText.isBlank()) 0.0 else medicalText.toDoubleOrNull()
        val advParsed = if (advanceText.isBlank()) 0.0 else advanceText.toDoubleOrNull()
        return p.copy(
            basicSalaryRm = (basicText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
            customBatteryRateRm = customBatRateText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()?.coerceAtLeast(0.0),
            overrideBatteryQty = if (batQtyParsed != null && batQtyParsed != auto.batteryUnits) batQtyParsed.coerceAtLeast(0L) else null,
            commissionRm = (commissionText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
            otHours = (otHoursText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
            otRatePerHourRm = (otRateText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
            overrideExtraRm = if (extraParsed != null && abs(extraParsed - auto.extraRm) > 0.005) extraParsed.coerceAtLeast(0.0) else null,
            overrideOtherExtraRm = if (otherParsed != null && abs(otherParsed - auto.otherExtraRm) > 0.005) otherParsed.coerceAtLeast(0.0) else null,
            overrideMedicalRm = if (medParsed != null && abs(medParsed - auto.medicalRm) > 0.005) medParsed.coerceAtLeast(0.0) else null,
            overrideAdvanceRm = if (advParsed != null && abs(advParsed - auto.advanceRm) > 0.005) advParsed.coerceAtLeast(0.0) else null,
            epfEnabled = epfEnabled,
            epfWageBase = epfBase,
            epfEmployeePercent = (epfEmpPctText.toDoubleOrNull() ?: 11.0).coerceIn(0.0, 50.0),
            epfEmployerPercent = (epfErPctText.toDoubleOrNull() ?: 13.0).coerceIn(0.0, 50.0),
            socsoEnabled = socsoEnabled,
            socsoAutoEstimate = socsoAuto,
            manualSocsoEmployeeRm = (socsoEmpText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
            manualSocsoEmployerRm = (socsoErText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        )
    }

    val preview = PayrollStore.calculatePayslip(
        monthKey = payslip.monthKey,
        branchBatteryRateRm = branchBatteryRate,
        auto = auto,
        profile = buildCandidate(),
        applyOverrides = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text(payslip.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${payslip.monthLabel} • Net: ${ReportFormatter.formatRm(preview.netPayRm)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = ChargeEmerald600
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (auto.isLinkedRider) {
                    Text(
                        text = "Battery Units, Extra, Other Extra, Medical & Advance sync directly with the Riders tab.",
                        style = MaterialTheme.typography.labelSmall,
                        color = InfoSlateBlue
                    )
                }
                SectionHeader("Earnings")
                NumField("Basic Salary (RM)", basicText) { basicText = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField("Battery Units", batteryQtyText, isInt = true, modifier = Modifier.weight(1f)) { batteryQtyText = it }
                    NumField(
                        "RM / Bat (${formatNumInput(branchBatteryRate)})",
                        customBatRateText,
                        modifier = Modifier.weight(1.2f)
                    ) { customBatRateText = it }
                }
                Text(
                    text = "Battery Pay: ${ReportFormatter.formatRm(preview.batteryPayRm)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
                NumField("Commission (RM)", commissionText) { commissionText = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField("OT Hours", otHoursText, modifier = Modifier.weight(1f)) { otHoursText = it }
                    NumField("OT Rate / hr (RM)", otRateText, modifier = Modifier.weight(1.2f)) { otRateText = it }
                }
                Text(
                    text = "OT Pay: ${ReportFormatter.formatRm(preview.otPayRm)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField("Extra (RM)", extraText, modifier = Modifier.weight(1f)) { extraText = it }
                    NumField("Other Extra (RM)", otherExtraText, modifier = Modifier.weight(1f)) { otherExtraText = it }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField("Medical Claim (RM)", medicalText, modifier = Modifier.weight(1f)) { medicalText = it }
                    NumField("Advance - (RM)", advanceText, modifier = Modifier.weight(1f)) { advanceText = it }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader("KWSP / EPF")
                    Switch(checked = epfEnabled, onCheckedChange = { epfEnabled = it })
                }
                if (epfEnabled) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EpfWageBase.entries.forEach { base ->
                            FilterChip(
                                selected = epfBase == base,
                                onClick = { epfBase = base },
                                label = { Text(base.label) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField("Employee %", epfEmpPctText, modifier = Modifier.weight(1f)) { epfEmpPctText = it }
                        NumField("Employer %", epfErPctText, modifier = Modifier.weight(1f)) { epfErPctText = it }
                    }
                    Text(
                        text = "Base ${ReportFormatter.formatRm(preview.epfWageBaseRm)} • Emp -${ReportFormatter.formatRm(preview.epfEmployeeRm)} | Er ${ReportFormatter.formatRm(preview.epfEmployerRm)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = CautionAmber600
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader("SOCSO / PERKESO")
                    Switch(checked = socsoEnabled, onCheckedChange = { socsoEnabled = it })
                }
                if (socsoEnabled) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = socsoAuto,
                            onClick = { socsoAuto = true },
                            label = { Text("Auto-est.") }
                        )
                        FilterChip(
                            selected = !socsoAuto,
                            onClick = { socsoAuto = false },
                            label = { Text("Manual RM") }
                        )
                    }
                    if (!socsoAuto) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("Emp SOCSO (RM)", socsoEmpText, modifier = Modifier.weight(1f)) { socsoEmpText = it }
                            NumField("Er SOCSO (RM)", socsoErText, modifier = Modifier.weight(1f)) { socsoErText = it }
                        }
                    }
                    Text(
                        text = "Emp -${ReportFormatter.formatRm(preview.socsoEmployeeRm)} | Er ${ReportFormatter.formatRm(preview.socsoEmployerRm)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = CautionAmber600
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        SummaryLine("Gross Pay", ReportFormatter.formatRm(preview.grossPayRm), MaterialTheme.colorScheme.onSurface)
                        SummaryLine("Total Deductions", "-${ReportFormatter.formatRm(preview.totalDeductionsRm)}", ScrapCrimson600)
                        SummaryLine("Net Take-Home", ReportFormatter.formatRm(preview.netPayRm), ChargeEmerald600, bold = true)
                        SummaryLine("Employer Total Cost", ReportFormatter.formatRm(preview.totalEmployerCostRm), InfoSlateBlue)
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                onClick = { onSave(buildCandidate()) },
                modifier = Modifier.testTag("payroll_save_payslip_button")
            ) { Text("Save Payslip") }
        }
    )
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun NumField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    isInt: Boolean = false,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val cleaned = if (isInt) raw.filter(Char::isDigit) else raw.filter { it.isDigit() || it == '.' }
            onChange(cleaned)
        },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (isInt) KeyboardType.Number else KeyboardType.Decimal
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun SummaryLine(label: String, value: String, valueColor: Color, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            else MaterialTheme.typography.labelSmall
        )
        Text(
            text = value,
            style = (if (bold) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall).copy(
                fontFamily = MonoFontFamily,
                fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold
            ),
            color = valueColor
        )
    }
}

private fun formatNumInput(v: Double): String =
    when {
        v == 0.0 -> ""
        v % 1.0 == 0.0 -> v.toLong().toString()
        else -> String.format(java.util.Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
    }

private fun fmtShort(v: Double): String =
    if (v % 1.0 == 0.0) "RM ${v.toLong()}" else String.format(java.util.Locale.US, "RM %.2f", v)

private fun round2(v: Double): Double = (v * 100.0).roundToLong() / 100.0

/**
 * Applies monthly Payroll edits for a linked rider directly back into RiderDailySales
 * so Riders tab, Employer Rider Jobs, Share Closing Note, and Payroll stay 100% identical.
 * Batches all 5 field updates per document so each modified record is saved exactly once.
 */
private fun syncRiderMonthlyTargets(
    branchId: String,
    activeDate: String,
    monthKey: String,
    auto: EmployeeMonthlyAutoData,
    targetBatteryUnits: Long,
    targetExtraRm: Double,
    targetOtherExtraRm: Double,
    targetMedicalRm: Double,
    targetAdvanceRm: Double,
    riderRecords: List<RiderDailySales>,
    onSaveRiderDaily: (RiderDailySales, String?) -> Unit
) {
    val monthDocs = riderRecords.filter { r ->
        r.reportDate.startsWith(monthKey) &&
            ((auto.riderProfileId.isNotBlank() && r.riderProfileId == auto.riderProfileId) ||
                PayrollStore.normalizeKey(r.riderName) == auto.employeeKey)
    }.sortedByDescending { it.reportDate }

    val targetDate = when {
        activeDate.startsWith(monthKey) -> activeDate
        monthDocs.isNotEmpty() -> monthDocs.first().reportDate
        else -> "$monthKey-01"
    }

    val workingById = monthDocs
        .filter { it.id.isNotBlank() }
        .associate { it.id to it }
        .toMutableMap()
    val dirtyIds = linkedSetOf<String>()
    var newDoc: RiderDailySales? = null

    fun getOrCreateTargetDoc(): RiderDailySales {
        val existingTarget = workingById.values.firstOrNull { it.reportDate == targetDate }
        if (existingTarget != null) return existingTarget
        newDoc?.let { return it }
        return RiderDailySales(
            branchId = branchId,
            riderProfileId = auto.riderProfileId,
            riderName = auto.displayName,
            reportDate = targetDate,
            monthlyPeriodLabel = ReportFormatter.monthPeriodLabel(targetDate)
        ).also { newDoc = it }
    }

    fun putDoc(updated: RiderDailySales) {
        if (updated.id.isNotBlank()) {
            workingById[updated.id] = updated
            dirtyIds.add(updated.id)
        } else {
            newDoc = updated
        }
    }

    fun candidatesDescending(): List<RiderDailySales> =
        workingById.values.sortedWith(
            compareByDescending<RiderDailySales> { it.reportDate == targetDate }
                .thenByDescending { it.reportDate }
        )

    // 1. Monthly Battery Units (monthlyJobs + dailyBatteryJobs on activeDate)
    val currentBatUnits = monthDocs.sumOf { it.monthlyJobs }
    val batDelta = targetBatteryUnits.coerceIn(0L, 5000L) - currentBatUnits
    if (batDelta > 0L) {
        val doc = getOrCreateTargetDoc()
        putDoc(
            doc.copy(
                monthlyJobs = (doc.monthlyJobs + batDelta).coerceIn(0L, 5000L),
                dailyBatteryJobs = if (doc.reportDate == activeDate) {
                    (doc.dailyBatteryJobs + batDelta).coerceIn(0L, 500L)
                } else {
                    doc.dailyBatteryJobs
                }
            )
        )
    } else if (batDelta < 0L) {
        var remaining = -batDelta
        for (doc in candidatesDescending()) {
            if (remaining <= 0L) break
            if (doc.monthlyJobs <= 0L) continue
            val subtract = minOf(remaining, doc.monthlyJobs)
            putDoc(
                doc.copy(
                    monthlyJobs = (doc.monthlyJobs - subtract).coerceAtLeast(0L),
                    dailyBatteryJobs = if (doc.reportDate == activeDate) {
                        (doc.dailyBatteryJobs - subtract).coerceAtLeast(0L)
                    } else {
                        doc.dailyBatteryJobs
                    }
                )
            )
            remaining -= subtract
        }
    }

    // Helper for Double cumulative fields
    fun applyAmountDelta(
        targetValue: Double,
        getter: (RiderDailySales) -> Double,
        setter: (RiderDailySales, Double) -> RiderDailySales
    ) {
        val clampedTarget = targetValue.coerceIn(0.0, 100000.0)
        val currentTotal = workingById.values.sumOf(getter) + (newDoc?.let(getter) ?: 0.0)
        val delta = round2(clampedTarget - currentTotal)
        if (delta > 0.004) {
            val doc = getOrCreateTargetDoc()
            val next = round2((getter(doc) + delta).coerceIn(0.0, 100000.0))
            putDoc(setter(doc, next))
        } else if (delta < -0.004) {
            var remaining = round2(-delta)
            for (doc in candidatesDescending()) {
                if (remaining <= 0.004) break
                val existing = getter(doc)
                if (existing <= 0.004) continue
                val subtract = minOf(remaining, existing)
                val next = round2((existing - subtract).coerceAtLeast(0.0))
                putDoc(setter(doc, next))
                remaining = round2((remaining - subtract).coerceAtLeast(0.0))
            }
        }
    }

    // 2. Extra (RM)
    applyAmountDelta(targetExtraRm, { it.extraRm }) { d, v -> d.copy(extraRm = v) }
    // 3. Other Extra (RM)
    applyAmountDelta(targetOtherExtraRm, { it.otherExtraRm }) { d, v -> d.copy(otherExtraRm = v) }
    // 4. Medical (RM)
    applyAmountDelta(targetMedicalRm, { it.medicalRm }) { d, v -> d.copy(medicalRm = v) }
    // 5. Advance (RM)
    applyAmountDelta(targetAdvanceRm, { it.advanceRm }) { d, v -> d.copy(advanceRm = v) }

    dirtyIds.forEach { id ->
        val doc = workingById[id] ?: return@forEach
        onSaveRiderDaily(doc, id)
    }
    newDoc?.let { doc ->
        onSaveRiderDaily(doc, null)
    }
}

