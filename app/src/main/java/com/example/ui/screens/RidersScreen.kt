package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.widget.Toast
import com.example.util.RiderAttendanceStore
import com.example.data.DailyJob
import com.example.data.JobType
import com.example.data.PaymentMethod
import com.example.data.ReportFormatter
import com.example.data.RiderCumulativeSummary
import com.example.data.RiderDailySales
import com.example.ui.components.EmptyWorkspaceBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.ChargeEmerald100
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.LocalAppTemplatePalette
import com.example.ui.theme.InfoSlateBlue
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ScrapCrimson600
import com.example.ui.theme.VoltAmber500

@Composable
fun RidersScreen(
    riderSummaries: List<RiderCumulativeSummary>,
    activeDate: String,
    totalBatterySalesNote: Long,
    onManageRiders: () -> Unit,
    onAddRider: () -> Unit,
    onEditRider: (RiderCumulativeSummary) -> Unit,
    onDeleteRider: (RiderDailySales) -> Unit,
    onToggleWorking: (RiderCumulativeSummary, Boolean) -> Unit = { _, _ -> },
    jobs: List<DailyJob> = emptyList(),
    branchId: String = ""
) {
    val context = LocalContext.current
    val tpl = LocalAppTemplatePalette.current
    var deletingRider by remember { mutableStateOf<RiderDailySales?>(null) }
    var pendingWorkingToggle by remember { mutableStateOf<Pair<RiderCumulativeSummary, Boolean>?>(null) }
    var selectedBreakdown by remember { mutableStateOf<Triple<RiderCumulativeSummary, JobType, List<DailyJob>>?>(null) }
    val activeMonth = remember(activeDate) { activeDate.take(7) }
    val monthJobs = remember(jobs, activeMonth) {
        jobs.filter { activeMonth.isNotBlank() && it.date.startsWith(activeMonth) }
    }

    val totalDailyRm = riderSummaries.sumOf { it.dailySalesRm }
    val walkInTodayRm = remember(jobs, activeDate) {
        jobs.filter {
            it.date == activeDate &&
                (it.riderName.isBlank() || it.riderName.equals("WALK-IN", ignoreCase = true)) &&
                PaymentMethod.countsForRiderSales(it.paymentMethod)
        }.sumOf { it.netAmountRm }
    }
    val totalExtraRm = riderSummaries.sumOf { it.extraTotalRm + it.otherExtraTotalRm }
    val totalDailyJobs = riderSummaries.sumOf { it.dailyBatteryJobs }
    val totalMonthlyJobs = riderSummaries.sumOf { it.monthlyJobsTotal }
    val workingCount = riderSummaries.count { it.isWorking }
    val maxSales = riderSummaries.maxOfOrNull { it.dailySalesRm }?.coerceAtLeast(1.0) ?: 1.0
    val barPalette = listOf(ChargeEmerald600, VoltAmber500, InfoSlateBlue, ScrapCrimson600)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    color = tpl.heroMid,
                    shape = RoundedCornerShape(24.dp),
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
                            .drawBehind {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.14f),
                                    radius = size.minDimension * 0.72f,
                                    center = Offset(size.width * 0.92f, size.height * 0.15f)
                                )
                            }
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "DAILY SALES • ${ReportFormatter.formatDisplayDate(activeDate)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = tpl.heroBadge
                                    )
                                    Text(
                                        text = if (walkInTodayRm > 0.0) {
                                            "$workingCount working (ON) • +${ReportFormatter.formatRm(walkInTodayRm)} Walk-In"
                                        } else {
                                            "$workingCount working (ON) • resets RM 0 daily"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.90f)
                                    )
                                }
                                FilledTonalButton(
                                    onClick = onManageRiders,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = Color.White,
                                        contentColor = tpl.heroMid
                                    ),
                                    modifier = Modifier.testTag("manage_riders_button")
                                ) {
                                    Icon(Icons.Rounded.ManageAccounts, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Manage", fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(
                                text = ReportFormatter.formatRm(totalDailyRm),
                                style = MaterialTheme.typography.displayMedium,
                                color = Color.White
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Column {
                                    Text(ReportFormatter.formatRm(totalExtraRm), style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = Color.White)
                                    Text("Extras (Month)", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.86f))
                                }
                                Column {
                                    Text("$totalDailyJobs jobs", style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = Color.White)
                                    Text("Today's Jobs", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.86f))
                                }
                                Column {
                                    Text("$totalMonthlyJobs units", style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = Color.White)
                                    Text("Month Sales", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.86f))
                                }
                            }
                        }
                    }
                }
            }

            if (riderSummaries.isEmpty()) {
                item {
                    EmptyWorkspaceBanner(
                        title = "No riders in this branch",
                        description = "Add riders to track daily RM sales, cumulative extras, advances, medical, leave, and monthly job totals.",
                        onPrimaryAction = onAddRider,
                        primaryActionLabel = "Add First Rider"
                    )
                }
            } else {
                // Comparison Bars
                if (riderSummaries.any { it.dailySalesRm > 0.0 }) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Today's Sales Comparison", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                riderSummaries.forEachIndexed { idx, r ->
                                    val ratio = (r.dailySalesRm / maxSales).toFloat().coerceIn(0.03f, 1f)
                                    val accent = barPalette[idx % barPalette.size]
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(r.riderName, style = MaterialTheme.typography.labelLarge)
                                            Text(ReportFormatter.formatRm(r.dailySalesRm), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(if (r.dailySalesRm > 0.0) ratio else 0.0f)
                                                    .height(10.dp)
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(accent)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                itemsIndexed(
                    items = riderSummaries,
                    key = { idx, r -> r.riderProfileId.ifBlank { "${r.riderName}_$idx" } }
                ) { idx, rider ->
                    val accent = barPalette[idx % barPalette.size]
                    val dayRec = rider.dayRecord
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = rider.riderName.take(2).uppercase(),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = accent
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rider.riderName, style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        text = if (rider.hasDayEntry) "Entry logged • ${ReportFormatter.formatDisplayDate(activeDate)}" else "Today reset to RM 0 • Totals carried over",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onEditRider(rider) },
                                    modifier = Modifier.testTag("rider_add_log_${rider.riderName.lowercase()}")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add or edit ${rider.riderName}", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text("Add")
                                }
                                if (dayRec != null && dayRec.id.isNotBlank()) {
                                    IconButton(onClick = { deletingRider = dayRec }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Reset today's entry for ${rider.riderName}", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("Today's Sales (${ReportFormatter.formatDisplayDate(activeDate)})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(ReportFormatter.formatRm(rider.dailySalesRm), style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily), color = ChargeEmerald600)
                                }
                                StatusPill("${rider.dailyBatteryJobs} jobs today", ChargeEmerald100, ChargeEmerald600)
                            }

                            if (rider.riderProfileId.isNotBlank()) {
                                Surface(
                                    color = if (rider.isWorking) ChargeEmerald100.copy(alpha = 0.6f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (rider.isWorking) ChargeEmerald600.copy(alpha = 0.45f)
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "Working",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (rider.isWorking) ChargeEmerald600 else MaterialTheme.colorScheme.onSurface
                                                )
                                                StatusPill(
                                                    text = if (rider.isWorking) "ON" else "OFF",
                                                    containerColor = if (rider.isWorking) ChargeEmerald600 else MaterialTheme.colorScheme.surfaceVariant,
                                                    contentColor = if (rider.isWorking) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = if (rider.isWorking) "Included in today's jobs & monthly report"
                                                else "Turn ON to include in daily record",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = rider.isWorking,
                                            onCheckedChange = { checked -> pendingWorkingToggle = rider to checked },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = ChargeEmerald600
                                            ),
                                            modifier = Modifier.testTag("rider_working_switch_${rider.riderName.lowercase()}")
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Text(
                                text = "Running Monthly Totals • ${rider.monthlyPeriodLabel}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RiderMetric("Extra", ReportFormatter.formatRm(rider.extraTotalRm), Modifier.weight(1f))
                                RiderMetric("Other Extra", ReportFormatter.formatRm(rider.otherExtraTotalRm), Modifier.weight(1f))
                                RiderMetric("Advance", if (rider.advanceTotalRm > 0) ReportFormatter.formatRm(rider.advanceTotalRm) else "—", Modifier.weight(1f))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RiderMetric("Medical", if (rider.medicalTotalRm > 0) ReportFormatter.formatRm(rider.medicalTotalRm) else "—", Modifier.weight(1f))
                                RiderMetric("Leave", if (rider.leaveTotalDays > 0) "${rider.leaveTotalDays} day" else "—", Modifier.weight(1f), valueColor = if (rider.leaveTotalDays > 0) CautionAmber600 else null)
                                RiderMetric("Monthly Jobs", "${rider.monthlyJobsTotal}", Modifier.weight(1f))
                            }

                            val matchingRiderMonthJobs = remember(monthJobs, rider.riderProfileId, rider.riderName) {
                                monthJobs.filter { job ->
                                    val profileMatch = rider.riderProfileId.isNotBlank() &&
                                        job.riderProfileId.isNotBlank() &&
                                        job.riderProfileId == rider.riderProfileId
                                    val nameMatch = job.riderName.trim().equals(rider.riderName.trim(), ignoreCase = true)
                                    profileMatch || nameMatch
                                }
                            }
                            val riderJobCounts = remember(matchingRiderMonthJobs) {
                                listOf(
                                    JobType.BATTERY,
                                    JobType.WARRANTY,
                                    JobType.FREE_WARRANTY,
                                    JobType.TROUBLESHOOT,
                                    JobType.JUMPSTART,
                                    JobType.CHARGING
                                ).map { type ->
                                    val jobsOfType = matchingRiderMonthJobs.filter { it.parsedJobType == type }
                                    Triple(type, jobsOfType.sumOf { it.quantity }, jobsOfType)
                                }.filter { it.second > 0L }
                            }
                            if (riderJobCounts.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Monthly Job Breakdown (tap to view list)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        riderJobCounts.forEach { (type, count, jobsList) ->
                                            val (bgColor, fgColor) = when (type) {
                                                JobType.BATTERY -> ChargeEmerald100 to ChargeEmerald600
                                                JobType.SECOND_HAND -> VoltAmber500.copy(alpha = 0.16f) to CautionAmber600
                                                JobType.WARRANTY, JobType.FREE_WARRANTY -> InfoSlateBlue.copy(alpha = 0.14f) to InfoSlateBlue
                                                JobType.TROUBLESHOOT -> ScrapCrimson600.copy(alpha = 0.14f) to ScrapCrimson600
                                                JobType.JUMPSTART, JobType.CHARGING -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable {
                                                        selectedBreakdown = Triple(rider, type, jobsList)
                                                    }
                                                    .testTag("rider_breakdown_${rider.riderName.lowercase()}_${type.name.lowercase()}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                StatusPill(
                                                    text = "${type.shortLabel}: $count",
                                                    containerColor = bgColor,
                                                    contentColor = fgColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(78.dp)) }
        }
    }

    deletingRider?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingRider = null },
            shape = RoundedCornerShape(20.dp),
            title = { Text("Delete Today's Entry?") },
            text = { Text("Remove ${target.riderName}'s entry for ${ReportFormatter.formatDisplayDate(target.reportDate)}? Previous days' cumulative totals remain intact.") },
            dismissButton = { TextButton(onClick = { deletingRider = null }) { Text("Cancel") } },
            confirmButton = {
                Button(onClick = {
                    onDeleteRider(target)
                    deletingRider = null
                }) { Text("Delete") }
            }
        )
    }

    selectedBreakdown?.let { (rider, type, jobsList) ->
        val sortedJobs = remember(rider.riderName, type, jobsList) {
            jobsList.sortedByDescending { it.date }
        }
        val totalQty = remember(sortedJobs) { sortedJobs.sumOf { it.quantity } }
        val secondHandCount = remember(monthJobs, rider.riderProfileId, rider.riderName) {
            monthJobs.filter { job ->
                job.parsedJobType == JobType.SECOND_HAND &&
                    ((rider.riderProfileId.isNotBlank() &&
                        job.riderProfileId.isNotBlank() &&
                        job.riderProfileId == rider.riderProfileId) ||
                        job.riderName.trim().equals(rider.riderName.trim(), ignoreCase = true))
            }.sumOf { it.quantity }
        }

        AlertDialog(
            onDismissRequest = { selectedBreakdown = null },
            shape = RoundedCornerShape(22.dp),
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${rider.riderName} • ${type.label}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${rider.monthlyPeriodLabel} • Total: $totalQty",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (type == JobType.BATTERY && rider.monthlyJobsTotal != totalQty) {
                        Surface(
                            color = VoltAmber500.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val extraNote = if (secondHandCount > 0L) {
                                "Includes $secondHandCount 2nd-Hand job${if (secondHandCount == 1L) "" else "s"} and/or manual rider entries."
                            } else {
                                "Difference may come from manual rider entries or earlier imports."
                            }
                            Text(
                                text = "Monthly Jobs shows ${rider.monthlyJobsTotal} vs Battery list $totalQty. $extraNote",
                                style = MaterialTheme.typography.bodySmall,
                                color = CautionAmber600,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(
                            items = sortedJobs,
                            key = { idx, job -> job.id.ifBlank { "breakdown_${idx}_${job.date}" } }
                        ) { _, job ->
                            val itemTitle = listOf(job.batterySize, job.brandModel)
                                .map { it.trim() }
                                .filter { it.isNotBlank() }
                                .joinToString(" ")
                                .ifBlank { type.label.uppercase() }
                            val displayLine = "$itemTitle - ${job.quantity}"
                            val metaLine = buildList {
                                add(ReportFormatter.formatDisplayDate(job.date))
                                if (job.customerPlate.isNotBlank()) add(job.customerPlate.trim().uppercase())
                                if (job.netAmountRm > 0.0) add(ReportFormatter.formatRm(job.netAmountRm))
                                if (job.note.isNotBlank()) add(job.note.trim())
                            }.joinToString(" • ")

                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = displayLine,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = metaLine,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { selectedBreakdown = null },
                    modifier = Modifier.testTag("rider_breakdown_close_button")
                ) {
                    Text("Close")
                }
            }
        )
    }

    pendingWorkingToggle?.let { (rider, turnOn) ->
        RiderClockTimeDialog(
            riderName = rider.riderName,
            isClockIn = turnOn,
            activeDate = activeDate,
            onDismiss = { pendingWorkingToggle = null },
            onConfirm = { selectedHm ->
                val dateToUse = activeDate.ifBlank { ReportFormatter.todayIsoDate() }
                if (turnOn) {
                    RiderAttendanceStore.clockIn(
                        context = context,
                        branchId = branchId,
                        riderProfileId = rider.riderProfileId,
                        riderName = rider.riderName,
                        date = dateToUse,
                        timeHm = selectedHm
                    )
                } else {
                    RiderAttendanceStore.clockOut(
                        context = context,
                        branchId = branchId,
                        riderProfileId = rider.riderProfileId,
                        riderName = rider.riderName,
                        date = dateToUse,
                        timeHm = selectedHm
                    )
                }
                onToggleWorking(rider, turnOn)
                pendingWorkingToggle = null
                Toast.makeText(
                    context,
                    if (turnOn) "${rider.riderName} marked ON duty" else "${rider.riderName} marked OFF duty",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }
}

@Composable
private fun RiderClockTimeDialog(
    riderName: String,
    isClockIn: Boolean,
    activeDate: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.AccessTime,
                contentDescription = null,
                tint = if (isClockIn) ChargeEmerald600 else CautionAmber600
            )
        },
        title = {
            Text(if (isClockIn) "Clock In • $riderName" else "Clock Out • $riderName")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isClockIn) {
                        "Confirm starting work for $riderName on ${ReportFormatter.formatDisplayDate(activeDate)}?"
                    } else {
                        "Confirm finishing work for $riderName on ${ReportFormatter.formatDisplayDate(activeDate)}?"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Current Time (Locked)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Recorded automatically when you confirm. Only Employer can view or edit clock-in/out times.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("rider_clock_cancel_button")
            ) {
                Text("Cancel")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val nowHm = RiderAttendanceStore.currentTimeHm()
                    onConfirm(nowHm)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isClockIn) ChargeEmerald600 else MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("rider_clock_confirm_button")
            ) {
                Text(if (isClockIn) "Confirm Clock In" else "Confirm Clock Out")
            }
        }
    )
}

@Composable
private fun RiderMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                color = valueColor ?: MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
