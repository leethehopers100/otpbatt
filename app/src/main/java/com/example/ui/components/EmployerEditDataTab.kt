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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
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
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.InfoSlateBlue
import com.example.ui.theme.MonoFontFamily

@Composable
fun EmployerEditDataTab(
    branch: BranchSettings,
    activeDate: String,
    jobs: List<DailyJob>,
    onSaveMonthly: (BranchSettings) -> Unit,
    onEditJob: (DailyJob) -> Unit,
    onDeleteJob: (DailyJob) -> Unit
) {
    var monthLabel by remember(branch.id, branch.reportMonthLabel) { mutableStateOf(branch.reportMonthLabel) }
    var batteries by remember(branch.id, branch.batteriesSold) { mutableStateOf(branch.batteriesSold.toString()) }
    var warranty by remember(branch.id, branch.warrantyCount) { mutableStateOf(branch.warrantyCount.toString()) }
    var freeWarranty by remember(branch.id, branch.freeWarrantyCount) { mutableStateOf(branch.freeWarrantyCount.toString()) }
    var jumpstart by remember(branch.id, branch.jumpstartCount) { mutableStateOf(branch.jumpstartCount.toString()) }
    var troubleshoot by remember(branch.id, branch.troubleshootCount) { mutableStateOf(branch.troubleshootCount.toString()) }
    var charging by remember(branch.id, branch.chargingCount) { mutableStateOf(branch.chargingCount.toString()) }
    var secondHand by remember(branch.id, branch.secondHandCount) { mutableStateOf(branch.secondHandCount.toString()) }
    var riderTotal by remember(branch.id, branch.totalBatterySalesNote) { mutableStateOf(branch.totalBatterySalesNote.toString()) }

    var searchQuery by remember { mutableStateOf("") }
    var jobPendingDelete by remember { mutableStateOf<DailyJob?>(null) }

    LaunchedEffect(branch) {
        monthLabel = branch.reportMonthLabel
        batteries = branch.batteriesSold.toString()
        warranty = branch.warrantyCount.toString()
        freeWarranty = branch.freeWarrantyCount.toString()
        jumpstart = branch.jumpstartCount.toString()
        troubleshoot = branch.troubleshootCount.toString()
        charging = branch.chargingCount.toString()
        secondHand = branch.secondHandCount.toString()
        riderTotal = branch.totalBatterySalesNote.toString()
    }

    val monthPrefix = activeDate.take(7)
    val monthJobs = remember(jobs, monthPrefix) {
        jobs.filter { it.date.startsWith(monthPrefix) }
    }

    val filteredJobs = remember(jobs, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val sorted = jobs.sortedWith(compareByDescending<DailyJob> { it.date }.thenByDescending { it.id })
        if (q.isEmpty()) sorted
        else sorted.filter { job ->
            job.batterySize.lowercase().contains(q) ||
                job.brandModel.lowercase().contains(q) ||
                job.riderName.lowercase().contains(q) ||
                job.customerPlate.lowercase().contains(q) ||
                job.customerPhone.lowercase().contains(q) ||
                job.note.lowercase().contains(q) ||
                job.parsedJobType.label.lowercase().contains(q) ||
                job.date.contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 820.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Monthly Sales Report Editor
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
                    Text(
                        text = "Edit Monthly Sales Report",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Edit all Overall Sales Report counters directly, or auto-recalculate from recorded jobs for ${ReportFormatter.isoDateToMonthLabel(activeDate)}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = monthLabel,
                        onValueChange = { monthLabel = it },
                        label = { Text("Month Heading") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("employer_monthly_label_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField("Batteries", batteries, { batteries = it }, Modifier.weight(1f), "employer_monthly_batteries")
                        NumberField("2nd-Hand", secondHand, { secondHand = it }, Modifier.weight(1f), "employer_monthly_secondhand")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField("Warranty", warranty, { warranty = it }, Modifier.weight(1f), "employer_monthly_warranty")
                        NumberField("Free Warr.", freeWarranty, { freeWarranty = it }, Modifier.weight(1f), "employer_monthly_free_warranty")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField("Jumpstart", jumpstart, { jumpstart = it }, Modifier.weight(1f), "employer_monthly_jumpstart")
                        NumberField("Troubleshoot", troubleshoot, { troubleshoot = it }, Modifier.weight(1f), "employer_monthly_troubleshoot")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField("Charging", charging, { charging = it }, Modifier.weight(1f), "employer_monthly_charging")
                        NumberField("Rider Total (Bat+2nd)", riderTotal, { riderTotal = it }, Modifier.weight(1f), "employer_monthly_rider_total")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val bat = monthJobs.filter { it.parsedJobType == JobType.BATTERY }.sumOf { it.quantity }
                                val sec = monthJobs.filter { it.parsedJobType == JobType.SECOND_HAND }.sumOf { it.quantity }
                                val war = monthJobs.filter { it.parsedJobType == JobType.WARRANTY }.sumOf { it.quantity }
                                val fwar = monthJobs.filter { it.parsedJobType == JobType.FREE_WARRANTY }.sumOf { it.quantity }
                                val jmp = monthJobs.filter { it.parsedJobType == JobType.JUMPSTART }.sumOf { it.quantity }
                                val trb = monthJobs.filter { it.parsedJobType == JobType.TROUBLESHOOT }.sumOf { it.quantity }
                                val chg = monthJobs.filter { it.parsedJobType == JobType.CHARGING }.sumOf { it.quantity }
                                monthLabel = ReportFormatter.isoDateToMonthLabel(activeDate)
                                batteries = bat.toString()
                                secondHand = sec.toString()
                                warranty = war.toString()
                                freeWarranty = fwar.toString()
                                jumpstart = jmp.toString()
                                troubleshoot = trb.toString()
                                charging = chg.toString()
                                riderTotal = (bat + sec).toString()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("employer_recalculate_monthly_button")
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync from Jobs", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = {
                                onSaveMonthly(
                                    branch.copy(
                                        reportMonthLabel = monthLabel.trim().ifEmpty { ReportFormatter.isoDateToMonthLabel(activeDate) },
                                        batteriesSold = batteries.toLongOrNull() ?: 0L,
                                        secondHandCount = secondHand.toLongOrNull() ?: 0L,
                                        warrantyCount = warranty.toLongOrNull() ?: 0L,
                                        freeWarrantyCount = freeWarranty.toLongOrNull() ?: 0L,
                                        jumpstartCount = jumpstart.toLongOrNull() ?: 0L,
                                        troubleshootCount = troubleshoot.toLongOrNull() ?: 0L,
                                        chargingCount = charging.toLongOrNull() ?: 0L,
                                        totalBatterySalesNote = riderTotal.toLongOrNull() ?: 0L
                                    )
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("employer_save_monthly_button")
                        ) {
                            Text("Save Monthly", maxLines = 1)
                        }
                    }
                }
            }
        }

        // All Jobs Editor Header & Search
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Edit All Jobs (${filteredJobs.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search size, brand, rider, plate, date...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("employer_jobs_search_input")
                )
            }
        }

        if (filteredJobs.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No matching jobs found for ${branch.branchName}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(filteredJobs, key = { it.id }) { job ->
                val (bg, fg) = jobTypeColors(job.parsedJobType)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("employer_job_row_${job.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = listOf(job.batterySize, job.brandModel)
                                        .map { it.trim() }
                                        .filter { it.isNotBlank() }
                                        .joinToString(" ")
                                        .ifBlank { job.parsedJobType.label.uppercase() },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(job.parsedJobType.shortLabel, bg, fg)
                                    Text(
                                        text = "${ReportFormatter.formatDisplayDate(job.date)} • ${job.riderName.ifBlank { "WALK-IN" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "×${job.quantity}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (job.netAmountRm > 0.0) {
                                    Text(
                                        text = ReportFormatter.formatRm(job.netAmountRm),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = ChargeEmerald600
                                    )
                                }
                            }
                        }
                        if (job.hasCustomerInfo || job.note.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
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
                                Text(
                                    text = job.note.trim(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { jobPendingDelete = job },
                                modifier = Modifier.testTag("employer_delete_job_${job.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete job",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                            OutlinedButton(
                                onClick = { onEditJob(job) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("employer_edit_job_${job.id}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit Job")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    jobPendingDelete?.let { job ->
        AlertDialog(
            onDismissRequest = { jobPendingDelete = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Delete Job?") },
            text = {
                Text("Remove ${job.batterySize} ${job.brandModel} (×${job.quantity}) on ${ReportFormatter.formatDisplayDate(job.date)}? Rider and monthly counters will adjust automatically.")
            },
            dismissButton = {
                TextButton(onClick = { jobPendingDelete = null }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteJob(job)
                        jobPendingDelete = null
                    },
                    modifier = Modifier.testTag("employer_confirm_delete_job_button")
                ) {
                    Text("Delete")
                }
            }
        )
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter(Char::isDigit)) },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier.testTag(testTag)
    )
}
