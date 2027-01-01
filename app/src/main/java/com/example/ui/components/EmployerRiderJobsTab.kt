package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BranchSettings
import com.example.data.DailyJob
import com.example.data.JobType
import com.example.data.ReportFormatter
import com.example.data.RiderCumulativeSummary
import com.example.data.RiderDailySales
import com.example.data.RiderProfile
import com.example.ui.theme.CautionAmber100
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.ChargeEmerald100
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.InfoSlateBlue
import com.example.ui.theme.InfoSlateBlue100
import com.example.ui.theme.MonoFontFamily

@Composable
fun EmployerRiderJobsTab(
    branch: BranchSettings,
    activeDate: String,
    jobs: List<DailyJob>,
    riderRecords: List<RiderDailySales>,
    riderProfiles: List<RiderProfile>,
    onSaveRiderDaily: (RiderDailySales, String?) -> Unit,
    onDeleteRiderDaily: (RiderDailySales) -> Unit
) {
    val activeMonth = activeDate.take(7)
    val summaries = remember(branch.id, activeDate, riderRecords, riderProfiles) {
        ReportFormatter.computeRiderSummaries(
            branchId = branch.id,
            branchRiders = riderRecords,
            branchProfiles = riderProfiles,
            activeDate = activeDate
        )
    }

    val monthJobs = remember(jobs, activeMonth) {
        jobs.filter { it.date.startsWith(activeMonth) }
    }

    var expandedRiderKey by remember { mutableStateOf<String?>(null) }
    var editingTotalFor by remember { mutableStateOf<RiderCumulativeSummary?>(null) }
    var editingDayRecord by remember { mutableStateOf<RiderDailySales?>(null) }
    var dayPendingDelete by remember { mutableStateOf<RiderDailySales?>(null) }

    fun sameMonthDocsFor(summary: RiderCumulativeSummary): List<RiderDailySales> =
        riderRecords.filter { r ->
            r.reportDate.startsWith(activeMonth) &&
                r.reportDate <= activeDate &&
                ((summary.riderProfileId.isNotBlank() && r.riderProfileId == summary.riderProfileId) ||
                    r.riderName.equals(summary.riderName, ignoreCase = true))
        }.sortedByDescending { it.reportDate }

    fun recordedBatteryJobsFor(summary: RiderCumulativeSummary): Long =
        monthJobs.filter { j ->
            (j.parsedJobType == JobType.BATTERY || j.parsedJobType == JobType.SECOND_HAND) &&
                ((summary.riderProfileId.isNotBlank() && j.riderProfileId == summary.riderProfileId) ||
                    j.riderName.equals(summary.riderName, ignoreCase = true))
        }.sumOf { it.quantity }

    fun recordedServiceJobsFor(summary: RiderCumulativeSummary): Long =
        monthJobs.filter { j ->
            (j.parsedJobType != JobType.BATTERY && j.parsedJobType != JobType.SECOND_HAND) &&
                ((summary.riderProfileId.isNotBlank() && j.riderProfileId == summary.riderProfileId) ||
                    j.riderName.equals(summary.riderName, ignoreCase = true))
        }.sumOf { it.quantity }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 820.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = InfoSlateBlue100.copy(alpha = 0.6f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = InfoSlateBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Edit Rider Job Counts • ${ReportFormatter.isoDateToMonthLabel(activeDate)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Only Battery & 2nd-Hand sales count toward rider monthly jobs. Use -1/+1 or Edit Total to fix past miscounts (e.g. 65 → 64), or expand a rider to edit daily records directly. Updates Riders tab, Share Report, and Payroll immediately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (summaries.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No riders found for ${branch.branchName} yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(summaries, key = { it.riderProfileId.ifBlank { it.riderName } }) { summary ->
                val riderKey = summary.riderProfileId.ifBlank { summary.riderName }
                val monthDocs = remember(riderRecords, activeDate, summary.riderProfileId, summary.riderName) {
                    sameMonthDocsFor(summary)
                }
                val batJobsCount = remember(monthJobs, summary.riderProfileId, summary.riderName) {
                    recordedBatteryJobsFor(summary)
                }
                val serviceJobsCount = remember(monthJobs, summary.riderProfileId, summary.riderName) {
                    recordedServiceJobsFor(summary)
                }
                val isExpanded = expandedRiderKey == riderKey
                val diffFromJobs = summary.monthlyJobsTotal - batJobsCount

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("employer_rider_card_${summary.riderName}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = summary.riderName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Today: ${summary.dailyBatteryJobs} jobs • ${ReportFormatter.formatRm(summary.dailySalesRm)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = "${summary.monthlyJobsTotal} monthly",
                                containerColor = ChargeEmerald100,
                                contentColor = ChargeEmerald600
                            )
                        }

                        // Comparison reference pills (recorded jobs vs saved rider total)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recorded Bat/2nd: $batJobsCount",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = InfoSlateBlue
                            )
                            if (serviceJobsCount > 0L) {
                                Text(
                                    text = "• Service (excluded): $serviceJobsCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (batJobsCount > 0L && diffFromJobs != 0L) {
                                StatusPill(
                                    text = if (diffFromJobs > 0) "+$diffFromJobs diff" else "$diffFromJobs diff",
                                    containerColor = CautionAmber100,
                                    contentColor = CautionAmber600
                                )
                            }
                        }

                        // Quick Adjust Row (-1 / +1 / Edit Total)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    val target = (summary.monthlyJobsTotal - 1L).coerceAtLeast(0L)
                                    applyMonthlyTotalAdjustment(
                                        summary = summary,
                                        branchId = branch.id,
                                        activeDate = activeDate,
                                        sameMonthUpToDate = monthDocs,
                                        targetMonthlyTotal = target,
                                        adjustTodayDailyJobs = true,
                                        onSaveRiderDaily = onSaveRiderDaily
                                    )
                                },
                                enabled = summary.monthlyJobsTotal > 0L,
                                modifier = Modifier.testTag("employer_rider_minus_${summary.riderName}")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Subtract 1 monthly job")
                            }
                            FilledTonalIconButton(
                                onClick = {
                                    applyMonthlyTotalAdjustment(
                                        summary = summary,
                                        branchId = branch.id,
                                        activeDate = activeDate,
                                        sameMonthUpToDate = monthDocs,
                                        targetMonthlyTotal = summary.monthlyJobsTotal + 1L,
                                        adjustTodayDailyJobs = true,
                                        onSaveRiderDaily = onSaveRiderDaily
                                    )
                                },
                                modifier = Modifier.testTag("employer_rider_plus_${summary.riderName}")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add 1 monthly job")
                            }
                            OutlinedButton(
                                onClick = { editingTotalFor = summary },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("employer_rider_edit_total_${summary.riderName}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit Total", maxLines = 1)
                            }
                        }

                        // Expand / Collapse Daily Records
                        TextButton(
                            onClick = { expandedRiderKey = if (isExpanded) null else riderKey },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("employer_rider_expand_${summary.riderName}")
                        ) {
                            Text(
                                text = "Daily Records (${monthDocs.size})",
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (isExpanded) "Collapse daily records" else "Expand daily records"
                            )
                        }

                        if (isExpanded) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            if (monthDocs.isEmpty()) {
                                Text(
                                    text = "No daily records saved for ${summary.riderName} this month yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    monthDocs.forEach { doc ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = ReportFormatter.formatDisplayDate(doc.reportDate),
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                    Text(
                                                        text = "Monthly: ${doc.monthlyJobs} • Daily: ${doc.dailyBatteryJobs} • ${ReportFormatter.formatRm(doc.dailySalesRm)}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    val extras = buildList {
                                                        if (doc.extraRm > 0.0) add("Extra ${ReportFormatter.formatRm(doc.extraRm)}")
                                                        if (doc.otherExtraRm > 0.0) add("Other ${ReportFormatter.formatRm(doc.otherExtraRm)}")
                                                        if (doc.advanceRm > 0.0) add("Adv ${ReportFormatter.formatRm(doc.advanceRm)}")
                                                        if (doc.medicalRm > 0.0) add("Med ${ReportFormatter.formatRm(doc.medicalRm)}")
                                                        if (doc.leaveDays > 0L) add("Leave ${doc.leaveDays}d")
                                                    }
                                                    if (extras.isNotEmpty()) {
                                                        Text(
                                                            text = extras.joinToString(" • "),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = InfoSlateBlue
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { editingDayRecord = doc },
                                                    modifier = Modifier.testTag("employer_rider_day_edit_${doc.id}")
                                                ) {
                                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit daily rider entry", modifier = Modifier.size(18.dp))
                                                }
                                                IconButton(
                                                    onClick = { dayPendingDelete = doc },
                                                    modifier = Modifier.testTag("employer_rider_day_delete_${doc.id}")
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Delete daily rider entry",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp)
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
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    // Dialog: Edit Rider Monthly Total Directly
    editingTotalFor?.let { summary ->
        val monthDocs = sameMonthDocsFor(summary)
        val batJobsCount = recordedBatteryJobsFor(summary)
        var totalInput by remember(summary) { mutableStateOf(summary.monthlyJobsTotal.toString()) }
        var adjustTodayDaily by remember(summary) { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { editingTotalFor = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Edit Monthly Jobs • ${summary.riderName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Current saved total: ${summary.monthlyJobsTotal} • Recorded Bat/2nd-Hand jobs this month: $batJobsCount.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = totalInput,
                        onValueChange = { totalInput = it.filter(Char::isDigit) },
                        label = { Text("Correct Monthly Jobs Total") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("employer_rider_total_input")
                    )
                    if (batJobsCount > 0L) {
                        OutlinedButton(
                            onClick = { totalInput = batJobsCount.toString() },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("employer_rider_fill_from_jobs_button")
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Use Recorded Bat/2nd Count ($batJobsCount)")
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = adjustTodayDaily,
                            onCheckedChange = { adjustTodayDaily = it }
                        )
                        Text(
                            text = "Also adjust today's Daily Jobs (${ReportFormatter.formatDisplayDate(activeDate)})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTotalFor = null }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = (totalInput.toLongOrNull() ?: 0L).coerceIn(0L, 5000L)
                        applyMonthlyTotalAdjustment(
                            summary = summary,
                            branchId = branch.id,
                            activeDate = activeDate,
                            sameMonthUpToDate = monthDocs,
                            targetMonthlyTotal = target,
                            adjustTodayDailyJobs = adjustTodayDaily,
                            onSaveRiderDaily = onSaveRiderDaily
                        )
                        editingTotalFor = null
                    },
                    modifier = Modifier.testTag("employer_rider_save_total_button")
                ) {
                    Text("Save Total")
                }
            }
        )
    }

    // Dialog: Edit Specific Day Entry
    editingDayRecord?.let { doc ->
        var monthlyJobs by remember(doc.id) { mutableStateOf(doc.monthlyJobs.toString()) }
        var dailyJobs by remember(doc.id) { mutableStateOf(doc.dailyBatteryJobs.toString()) }
        var dailySales by remember(doc.id) { mutableStateOf(doc.dailySalesRm.takeIf { it > 0.0 }?.toString()?.removeSuffix(".0").orEmpty()) }
        var extra by remember(doc.id) { mutableStateOf(doc.extraRm.takeIf { it > 0.0 }?.toString()?.removeSuffix(".0").orEmpty()) }
        var otherExtra by remember(doc.id) { mutableStateOf(doc.otherExtraRm.takeIf { it > 0.0 }?.toString()?.removeSuffix(".0").orEmpty()) }
        var advance by remember(doc.id) { mutableStateOf(doc.advanceRm.takeIf { it > 0.0 }?.toString()?.removeSuffix(".0").orEmpty()) }
        var medical by remember(doc.id) { mutableStateOf(doc.medicalRm.takeIf { it > 0.0 }?.toString()?.removeSuffix(".0").orEmpty()) }
        var leave by remember(doc.id) { mutableStateOf(doc.leaveDays.toString()) }

        AlertDialog(
            onDismissRequest = { editingDayRecord = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Edit Day • ${doc.riderName} (${ReportFormatter.formatDisplayDate(doc.reportDate)})") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = monthlyJobs,
                            onValueChange = { monthlyJobs = it.filter(Char::isDigit) },
                            label = { Text("Monthly Jobs (+)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("employer_day_monthly_input")
                        )
                        OutlinedTextField(
                            value = dailyJobs,
                            onValueChange = { dailyJobs = it.filter(Char::isDigit) },
                            label = { Text("Daily Jobs") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("employer_day_daily_input")
                        )
                    }
                    OutlinedTextField(
                        value = dailySales,
                        onValueChange = { dailySales = it },
                        label = { Text("Daily Sales (RM)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = extra,
                            onValueChange = { extra = it },
                            label = { Text("Extra (RM)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = otherExtra,
                            onValueChange = { otherExtra = it },
                            label = { Text("Other Extra") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = advance,
                            onValueChange = { advance = it },
                            label = { Text("Advance (RM)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = medical,
                            onValueChange = { medical = it },
                            label = { Text("Medical (RM)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = leave,
                        onValueChange = { leave = it.filter(Char::isDigit) },
                        label = { Text("Leave Days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { editingDayRecord = null }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveRiderDaily(
                            doc.copy(
                                monthlyJobs = (monthlyJobs.toLongOrNull() ?: 0L).coerceIn(0L, 5000L),
                                dailyBatteryJobs = (dailyJobs.toLongOrNull() ?: 0L).coerceIn(0L, 500L),
                                dailySalesRm = (dailySales.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                extraRm = (extra.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                otherExtraRm = (otherExtra.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                advanceRm = (advance.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                medicalRm = (medical.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                leaveDays = (leave.toLongOrNull() ?: 0L).coerceIn(0L, 31L)
                            ),
                            doc.id.takeIf { it.isNotBlank() }
                        )
                        editingDayRecord = null
                    },
                    modifier = Modifier.testTag("employer_day_save_button")
                ) {
                    Text("Save Day")
                }
            }
        )
    }

    // Confirm Delete Day Entry
    dayPendingDelete?.let { doc ->
        AlertDialog(
            onDismissRequest = { dayPendingDelete = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Delete Daily Rider Record?") },
            text = {
                Text("Remove ${doc.riderName}'s record on ${ReportFormatter.formatDisplayDate(doc.reportDate)} (Monthly: ${doc.monthlyJobs}, Daily: ${doc.dailyBatteryJobs})?")
            },
            dismissButton = {
                TextButton(onClick = { dayPendingDelete = null }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteRiderDaily(doc)
                        dayPendingDelete = null
                    },
                    modifier = Modifier.testTag("employer_day_confirm_delete_button")
                ) {
                    Text("Delete")
                }
            }
        )
    }
}

private fun applyMonthlyTotalAdjustment(
    summary: RiderCumulativeSummary,
    branchId: String,
    activeDate: String,
    sameMonthUpToDate: List<RiderDailySales>,
    targetMonthlyTotal: Long,
    adjustTodayDailyJobs: Boolean,
    onSaveRiderDaily: (RiderDailySales, String?) -> Unit
) {
    val currentTotal = sameMonthUpToDate.sumOf { it.monthlyJobs }
    val delta = targetMonthlyTotal - currentTotal
    if (delta == 0L) return

    if (delta > 0L) {
        val todayDoc = sameMonthUpToDate.firstOrNull { it.reportDate == activeDate }
        if (todayDoc != null && todayDoc.id.isNotBlank()) {
            onSaveRiderDaily(
                todayDoc.copy(
                    monthlyJobs = (todayDoc.monthlyJobs + delta).coerceIn(0L, 5000L),
                    dailyBatteryJobs = if (adjustTodayDailyJobs) {
                        (todayDoc.dailyBatteryJobs + delta).coerceIn(0L, 500L)
                    } else todayDoc.dailyBatteryJobs
                ),
                todayDoc.id
            )
        } else {
            onSaveRiderDaily(
                RiderDailySales(
                    branchId = branchId,
                    riderProfileId = summary.riderProfileId,
                    riderName = summary.riderName,
                    reportDate = activeDate,
                    dailyBatteryJobs = if (adjustTodayDailyJobs) delta.coerceIn(0L, 500L) else 0L,
                    monthlyJobs = delta.coerceIn(0L, 5000L),
                    monthlyPeriodLabel = summary.monthlyPeriodLabel.ifBlank { ReportFormatter.monthPeriodLabel(activeDate) }
                ),
                null
            )
        }
    } else {
        var remaining = -delta
        val candidates = sameMonthUpToDate.sortedWith(
            compareByDescending<RiderDailySales> { it.reportDate == activeDate }
                .thenByDescending { it.reportDate }
        )
        for (doc in candidates) {
            if (remaining <= 0L) break
            if (doc.monthlyJobs <= 0L || doc.id.isBlank()) continue
            val subtract = minOf(remaining, doc.monthlyJobs)
            val newMonthly = (doc.monthlyJobs - subtract).coerceAtLeast(0L)
            val newDaily = if (adjustTodayDailyJobs && doc.reportDate == activeDate) {
                (doc.dailyBatteryJobs - subtract).coerceAtLeast(0L)
            } else {
                doc.dailyBatteryJobs
            }
            onSaveRiderDaily(
                doc.copy(
                    monthlyJobs = newMonthly,
                    dailyBatteryJobs = newDaily
                ),
                doc.id
            )
            remaining -= subtract
        }
    }
}
