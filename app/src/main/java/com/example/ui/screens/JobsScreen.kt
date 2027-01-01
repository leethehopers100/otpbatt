package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DailyJob
import com.example.data.JobType
import com.example.data.PaymentMethod
import com.example.data.ReportFormatter
import com.example.ui.components.EmptyWorkspaceBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.jobTypeColors
import com.example.ui.theme.CautionAmber100
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.ChargeEmerald100
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.InfoSlateBlue
import com.example.ui.theme.InfoSlateBlue100
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ScrapCrimson100
import com.example.ui.theme.ScrapCrimson600
import com.example.util.ReceiptPdfHelper
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.launch

@Composable
fun JobsScreen(
    jobs: List<DailyJob>,
    activeDate: String,
    branchName: String = "MAIN BRANCH",
    onAddJob: () -> Unit,
    onAddService: (JobType) -> Unit,
    onAddReport: () -> Unit = {},
    onEditJob: (DailyJob) -> Unit,
    onDeleteJob: (DailyJob) -> Unit,
    onPreviewReceipt: (DailyJob) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<JobType?>(null) }
    var showAllDates by remember { mutableStateOf(false) }
    var jobToDelete by remember { mutableStateOf<DailyJob?>(null) }

    val dateScopedJobs = remember(jobs, activeDate, showAllDates) {
        if (showAllDates) jobs else jobs.filter { it.date == activeDate }
    }

    val filtered = remember(dateScopedJobs, query, selectedType) {
        dateScopedJobs.filter { job ->
            val matchType = selectedType == null || job.parsedJobType == selectedType
            val q = query.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                job.batterySize.lowercase().contains(q) ||
                job.brandModel.lowercase().contains(q) ||
                job.riderName.lowercase().contains(q) ||
                job.customerPlate.lowercase().contains(q) ||
                job.customerPhone.lowercase().contains(q) ||
                job.note.lowercase().contains(q) ||
                job.paymentMethod.lowercase().contains(q) ||
                (job.parsedPaymentMethod?.label?.lowercase()?.contains(q) == true) ||
                job.scrapCategory.lowercase().contains(q) ||
                job.date.contains(q)
            matchType && matchQuery
        }
    }

    val totalQty = filtered.sumOf { it.quantity }
    val totalNetRm = filtered.sumOf { it.netAmountRm }
    val riderPayRm = filtered.filter { PaymentMethod.countsForRiderSales(it.paymentMethod) }.sumOf { it.netAmountRm }
    val nonRiderPayRm = filtered.filter { !PaymentMethod.countsForRiderSales(it.paymentMethod) }.sumOf { it.netAmountRm }
    val totalDiscountRm = filtered.sumOf { it.discountRm }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (showAllDates) "ALL DATES SUMMARY" else "DAILY JOB SUMMARY • ${ReportFormatter.formatDisplayDate(activeDate)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                            )
                            Text(
                                text = "$totalQty Total Jobs",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        if (totalNetRm > 0.0 || totalDiscountRm > 0.0) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = ReportFormatter.formatRm(totalNetRm),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                    color = ChargeEmerald600
                                )
                                if (nonRiderPayRm > 0.0) {
                                    Text(
                                        text = "Rider: ${ReportFormatter.formatRm(riderPayRm)} • Non-Rider: ${ReportFormatter.formatRm(nonRiderPayRm)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = CautionAmber600
                                    )
                                } else if (totalDiscountRm > 0.0) {
                                    Text(
                                        text = "Disc. -${ReportFormatter.formatRm(totalDiscountRm)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = CautionAmber600
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onAddJob,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("jobs_add_job_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Add Job", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { onAddService(JobType.TROUBLESHOOT) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("jobs_add_service_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Build,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Add Service", maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = onAddReport,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("jobs_add_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Add Report (Past Jobs)", maxLines = 1)
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search plate, phone, size, or rider...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("jobs_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = showAllDates,
                        onClick = { showAllDates = !showAllDates },
                        label = { Text(if (showAllDates) "All Dates (${jobs.size})" else "This Day (${dateScopedJobs.size})") },
                        modifier = Modifier.testTag("jobs_all_dates_chip")
                    )
                    FilterChip(
                        selected = selectedType == null,
                        onClick = { selectedType = null },
                        label = { Text("All Types") }
                    )
                    JobType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = if (selectedType == t) null else t },
                            label = { Text(t.shortLabel) }
                        )
                    }
                }
            }

            if (jobs.isEmpty()) {
                item {
                    EmptyWorkspaceBanner(
                        title = "No daily jobs logged",
                        description = "Add your first battery installation or service job to get started.",
                        onPrimaryAction = onAddJob,
                        primaryActionLabel = "Log First Job"
                    )
                }
            } else if (filtered.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (showAllDates) "No jobs match your filter." else "No jobs on ${ReportFormatter.formatDisplayDate(activeDate)}.",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (showAllDates) "Try clearing your search or selecting another job type." else "Tap Add Job to log a sale for this date, or switch to All Dates.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { job ->
                    val (bg, fg) = jobTypeColors(job.parsedJobType)
                    var isExpanded by remember(job.id) { mutableStateOf(false) }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { isExpanded = !isExpanded }
                            .testTag("job_card_${job.id}")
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
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (job.amountRm > 0.0 || job.discountRm > 0.0) {
                                        ReportFormatter.formatRm(job.netAmountRm)
                                    } else "-",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (job.netAmountRm > 0.0) ChargeEmerald600 else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (isExpanded) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    StatusPill(job.parsedJobType.shortLabel, bg, fg)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(job.riderName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (job.discountRm > 0.0) {
                                        Surface(
                                            color = CautionAmber100,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = CautionAmber600, modifier = Modifier.size(11.dp))
                                                Text(
                                                    text = "-${ReportFormatter.formatRm(job.discountRm)}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = CautionAmber600
                                                )
                                            }
                                        }
                                    }
                                    if (job.discountRm > 0.0 && job.amountRm > 0.0) {
                                        Text(
                                            text = ReportFormatter.formatRm(job.amountRm),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = MonoFontFamily,
                                                textDecoration = TextDecoration.LineThrough
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (job.extraRm > 0.0) {
                                        StatusPill(
                                            "Extra ${ReportFormatter.formatRm(job.extraRm)}",
                                            ChargeEmerald100,
                                            ChargeEmerald600
                                        )
                                    }
                                    if (job.otherExtraRm > 0.0) {
                                        StatusPill(
                                            "Other ${ReportFormatter.formatRm(job.otherExtraRm)}",
                                            InfoSlateBlue100,
                                            InfoSlateBlue
                                        )
                                    }
                                    if (job.stockItemId.isNotBlank()) {
                                        StatusPill("Synced", ChargeEmerald100, ChargeEmerald600)
                                    }
                                    val payEnum = job.parsedPaymentMethod
                                    val payLabel = payEnum?.label ?: job.paymentMethod.takeIf { it.isNotBlank() }
                                    if (!payLabel.isNullOrBlank()) {
                                        val isRiderPay = PaymentMethod.countsForRiderSales(job.paymentMethod)
                                        StatusPill(
                                            text = if (isRiderPay) payLabel else "$payLabel • Non-Rider",
                                            containerColor = if (isRiderPay) InfoSlateBlue100 else CautionAmber100,
                                            contentColor = if (isRiderPay) InfoSlateBlue else CautionAmber600
                                        )
                                    }
                                    if (job.scrapCategory.isNotBlank() && job.scrapQty > 0L) {
                                        StatusPill(
                                            "Scrap ${job.scrapCategory} ×${job.scrapQty}",
                                            CautionAmber100,
                                            CautionAmber600
                                        )
                                    }
                                    if (job.warrantyMonths > 0L) {
                                        val daysLeft = remember(job.date, job.warrantyMonths) {
                                            runCatching {
                                                val exp = LocalDate.parse(job.date).plusMonths(job.warrantyMonths)
                                                ChronoUnit.DAYS.between(LocalDate.now(), exp)
                                            }.getOrNull()
                                        }
                                        val label = buildString {
                                            append("Warr. ")
                                            append(if (job.warrantyMonths == 1L) "1m (2nd)" else "${job.warrantyMonths}m")
                                            if (daysLeft != null) {
                                                append(if (daysLeft < 0) " • Exp" else " • ${daysLeft}d")
                                            }
                                        }
                                        val (wBg, wFg) = when {
                                            daysLeft != null && daysLeft < 0 -> ScrapCrimson100 to ScrapCrimson600
                                            daysLeft != null && daysLeft <= 30 -> CautionAmber100 to CautionAmber600
                                            else -> ChargeEmerald100 to ChargeEmerald600
                                        }
                                        StatusPill(label, wBg, wFg)
                                    }
                                    if (showAllDates) {
                                        StatusPill(ReportFormatter.formatDisplayDate(job.date), InfoSlateBlue100, InfoSlateBlue)
                                    }
                                }

                                if (job.hasCustomerInfo) {
                                    Surface(
                                        color = InfoSlateBlue100.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("job_customer_banner_${job.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                .horizontalScroll(rememberScrollState()),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (job.customerPlate.isNotBlank()) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DirectionsCar,
                                                        contentDescription = "Vehicle plate",
                                                        tint = InfoSlateBlue,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = job.customerPlate,
                                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                            if (job.customerPhone.isNotBlank()) {
                                                Surface(
                                                    color = ChargeEmerald100,
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            runCatching {
                                                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${job.customerPhone.trim()}"))
                                                                context.startActivity(intent)
                                                            }
                                                        }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Phone,
                                                            contentDescription = "Call customer",
                                                            tint = ChargeEmerald600,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = job.customerPhone,
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                            color = ChargeEmerald600
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (job.note.isNotBlank()) {
                                    Surface(
                                        color = CautionAmber100.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("job_note_banner_${job.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.StickyNote2,
                                                contentDescription = "Sales note",
                                                tint = CautionAmber600,
                                                modifier = Modifier.size(16.dp).padding(top = 1.dp)
                                            )
                                            Text(
                                                text = job.note,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = { onPreviewReceipt(job) },
                                        modifier = Modifier.testTag("job_receipt_button_${job.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PictureAsPdf,
                                            contentDescription = "Preview PDF receipt",
                                            tint = ChargeEmerald600,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text("Preview PDF", color = ChargeEmerald600)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(onClick = { onEditJob(job) }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text("Edit")
                                        }
                                        TextButton(onClick = { jobToDelete = job }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text("Delete", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }

    jobToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { jobToDelete = null },
            shape = RoundedCornerShape(20.dp),
            icon = { Icon(Icons.Rounded.Sync, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Delete Job & Reverse Sync?") },
            text = {
                Text(
                    buildString {
                        append("Remove ${target.batterySize} ${target.brandModel} (×${target.quantity}) for ${target.riderName}?")
                        if (target.stockItemId.isNotBlank()) {
                            append(" Linked stock quantity will be restored and logged back as Stock-In.")
                        }
                    }
                )
            },
            dismissButton = { TextButton(onClick = { jobToDelete = null }) { Text("Cancel") } },
            confirmButton = {
                Button(onClick = {
                    onDeleteJob(target)
                    jobToDelete = null
                }) { Text("Delete") }
            }
        )
    }
}
