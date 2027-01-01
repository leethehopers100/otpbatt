package com.example.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.JobType
import com.example.data.ParsedPastJobRow
import com.example.data.PastJobReportParser
import com.example.data.PaymentMethod
import com.example.data.ReportFormatter
import com.example.data.RiderProfile

private enum class ReportInputMode(val label: String) {
    PASTE("Paste WhatsApp"),
    MANUAL("Manual Entry")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PastJobReportDialog(
    initialDate: String,
    branchName: String,
    riderProfiles: List<RiderProfile>,
    onDismiss: () -> Unit,
    onSaveReport: (
        reportDate: String,
        riderName: String,
        riderProfileId: String,
        rows: List<ParsedPastJobRow>,
        syncStockAndScrap: Boolean,
        syncToRider: Boolean,
        updateMonthlyCounters: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    val todayIso = remember { ReportFormatter.todayIsoDate() }
    var inputMode by remember { mutableStateOf(ReportInputMode.PASTE) }
    var selectedDate by remember { mutableStateOf(initialDate) }
    var showDatePicker by remember { mutableStateOf(false) }
    var rawText by remember { mutableStateOf("") }
    var syncStockAndScrap by remember { mutableStateOf(initialDate == todayIso) }
    var syncToRider by remember { mutableStateOf(true) }
    var updateMonthlyCounters by remember { mutableStateOf(true) }

    // Manual entry state
    var manualJobType by remember { mutableStateOf(JobType.BATTERY) }
    var plateInput by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.BANK) }
    var amountInput by remember { mutableStateOf("") }
    var extraInput by remember { mutableStateOf("") }
    var otherExtraInput by remember { mutableStateOf("") }
    var scrapInput by remember { mutableStateOf("") }
    var productInput by remember { mutableStateOf("") }
    var riderInput by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    val parsedRows = remember { mutableStateListOf<ParsedPastJobRow>() }
    val riderOptions = remember(riderProfiles) {
        riderProfiles.map { it.name.trim().uppercase() }.filter { it.isNotBlank() }.distinct()
    }

    fun applyParsedText(text: String) {
        rawText = text
        val result = PastJobReportParser.parse(text, knownRiderNames = riderOptions)
        result.detectedDate?.let { d ->
            selectedDate = d
            syncStockAndScrap = (d == todayIso)
        }
        parsedRows.clear()
        parsedRows.addAll(result.rows)
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.onSuccess { content ->
                if (content.isNotBlank()) {
                    inputMode = ReportInputMode.PASTE
                    applyParsedText(content)
                } else {
                    Toast.makeText(context, "Selected file is empty.", Toast.LENGTH_SHORT).show()
                }
            }.onFailure {
                Toast.makeText(context, "Unable to read selected file.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val totalJobsQty = parsedRows.sumOf { it.quantity }
    val batteryJobsQty = parsedRows
        .filter { it.jobType == JobType.BATTERY || it.jobType == JobType.SECOND_HAND }
        .sumOf { it.quantity }
    val serviceJobsQty = totalJobsQty - batteryJobsQty

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Add Report") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (selectedDate == todayIso) {
                        "Today's report for $branchName: stock deduction, scrap, rider & monthly sync are enabled."
                    } else {
                        "Past report for $branchName: stock deduction defaults OFF so live stock stays accurate."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("past_report_date_button")
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Date: ${ReportFormatter.formatDisplayDate(selectedDate)}",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ReportInputMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = ReportInputMode.entries.size
                            ),
                            selected = inputMode == mode,
                            onClick = { inputMode = mode },
                            modifier = Modifier.testTag("past_report_mode_${mode.name.lowercase()}")
                        ) {
                            Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                when (inputMode) {
                    ReportInputMode.PASTE -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val clipText = clipboard.getText()?.text.orEmpty()
                                    if (clipText.isNotBlank()) {
                                        applyParsedText(clipText)
                                    } else {
                                        Toast.makeText(context, "Clipboard is empty.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(48.dp)
                                    .testTag("past_report_paste_button")
                            ) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Paste Report", maxLines = 1, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { filePicker.launch(arrayOf("text/*")) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("past_report_upload_button")
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(".txt", maxLines = 1)
                            }
                        }

                        OutlinedTextField(
                            value = rawText,
                            onValueChange = { applyParsedText(it) },
                            label = { Text("Paste report text") },
                            placeholder = {
                                Text("KCT4000\nBANKIN 345\nNO SCRAP\nD23L CAMEL PLUS\nLI\n+60 11-6223 3622")
                            },
                            minLines = 6,
                            maxLines = 10,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("past_report_text_input")
                        )
                    }

                    ReportInputMode.MANUAL -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    JobType.entries.forEach { t ->
                                        FilterChip(
                                            selected = manualJobType == t,
                                            onClick = { manualJobType = t },
                                            label = { Text(t.shortLabel, maxLines = 1) }
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = plateInput,
                                    onValueChange = { plateInput = it.take(30); formError = null },
                                    label = { Text("Plate No") },
                                    placeholder = { Text("KCT4000") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                    modifier = Modifier.fillMaxWidth().testTag("past_report_plate_input")
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PaymentMethod.entries.forEach { method ->
                                        FilterChip(
                                            selected = paymentMethod == method,
                                            onClick = { paymentMethod = method },
                                            label = { Text(method.label, maxLines = 1) }
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = amountInput,
                                    onValueChange = { v ->
                                        amountInput = v.filter { it.isDigit() || it == '.' }.take(12)
                                        formError = null
                                    },
                                    label = { Text("Amount (RM)") },
                                    placeholder = { Text("345") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth().testTag("past_report_bankin_input")
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = extraInput,
                                        onValueChange = { v ->
                                            extraInput = v.filter { it.isDigit() || it == '.' }.take(10)
                                        },
                                        label = { Text("Extra (RM)") },
                                        placeholder = { Text("0") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f).testTag("past_report_extra_input")
                                    )
                                    OutlinedTextField(
                                        value = otherExtraInput,
                                        onValueChange = { v ->
                                            otherExtraInput = v.filter { it.isDigit() || it == '.' }.take(10)
                                        },
                                        label = { Text("Other Extra") },
                                        placeholder = { Text("0") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f).testTag("past_report_other_extra_input")
                                    )
                                }

                                OutlinedTextField(
                                    value = scrapInput,
                                    onValueChange = { scrapInput = it.take(40) },
                                    label = { Text("Scrap / Trade-In") },
                                    placeholder = { Text("NO SCRAP or NS60L") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                    modifier = Modifier.fillMaxWidth().testTag("past_report_scrap_input")
                                )

                                OutlinedTextField(
                                    value = productInput,
                                    onValueChange = { productInput = it.take(80); formError = null },
                                    label = { Text("Product (Size & Brand)") },
                                    placeholder = { Text("D23L CAMEL PLUS") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                    modifier = Modifier.fillMaxWidth().testTag("past_report_battery_input")
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedTextField(
                                        value = riderInput,
                                        onValueChange = { riderInput = it.take(40) },
                                        label = { Text("Rider Name") },
                                        placeholder = { Text("LI") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                        modifier = Modifier.fillMaxWidth().testTag("past_report_rider_input")
                                    )
                                    if (riderOptions.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            riderOptions.forEach { r ->
                                                FilterChip(
                                                    selected = riderInput.equals(r, ignoreCase = true),
                                                    onClick = { riderInput = r },
                                                    label = { Text(r, maxLines = 1) }
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = phoneInput,
                                    onValueChange = { phoneInput = it.take(30) },
                                    label = { Text("Customer Phone") },
                                    placeholder = { Text("+60 11-6223 3622") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.fillMaxWidth().testTag("past_report_phone_input")
                                )

                                if (formError != null) {
                                    Text(
                                        text = formError!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }

                                Button(
                                    onClick = {
                                        if (plateInput.isBlank() && productInput.isBlank() && phoneInput.isBlank()) {
                                            formError = "Enter at least a plate, product, or phone number."
                                            return@Button
                                        }
                                        val amount = amountInput.trim().toDoubleOrNull()?.coerceIn(0.0, 100000.0) ?: 0.0
                                        val extra = extraInput.trim().toDoubleOrNull()?.coerceIn(0.0, 100000.0) ?: 0.0
                                        val otherExtra = otherExtraInput.trim().toDoubleOrNull()?.coerceIn(0.0, 100000.0) ?: 0.0
                                        val cleanScrap = scrapInput.trim().uppercase().take(40)
                                        val validScrap = cleanScrap.takeIf {
                                            it.isNotEmpty() && !it.lowercase().contains("no scrap") &&
                                                !it.lowercase().contains("no trade") &&
                                                it.lowercase() !in setOf("-", "none", "tiada", "tak ada", "xde", "no", "nil", "n/a", "0")
                                        }.orEmpty()
                                        val (size, brand) = PastJobReportParser.splitSizeAndBrand(productInput)
                                        parsedRows.add(
                                            ParsedPastJobRow(
                                                jobType = manualJobType,
                                                batterySize = size,
                                                brandModel = brand,
                                                quantity = 1L,
                                                customerPlate = plateInput.trim().uppercase(),
                                                paymentMethod = if (amount > 0.0) paymentMethod.name else "",
                                                amountRm = amount,
                                                extraRm = extra,
                                                otherExtraRm = otherExtra,
                                                scrapCategory = validScrap,
                                                scrapQty = if (validScrap.isNotEmpty()) 1L else 0L,
                                                riderName = riderInput.trim().uppercase(),
                                                customerPhone = phoneInput.trim()
                                            )
                                        )
                                        plateInput = ""
                                        amountInput = ""
                                        extraInput = ""
                                        otherExtraInput = ""
                                        scrapInput = ""
                                        productInput = ""
                                        phoneInput = ""
                                        formError = null
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("past_report_add_entry_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Entry", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Sync options card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Deduct Stock & Add Scrap",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = if (selectedDate == todayIso) "Recommended ON for today's report." else "OFF by default for past dates.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = syncStockAndScrap,
                                onCheckedChange = { syncStockAndScrap = it },
                                modifier = Modifier.testTag("past_report_sync_stock_switch")
                            )
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sync to Rider Totals",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = "Adds sales, extra, other extra & monthly jobs to named riders.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = syncToRider,
                                onCheckedChange = { syncToRider = it },
                                modifier = Modifier.testTag("past_report_sync_rider_switch")
                            )
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Add to Monthly Sales Report",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = "Counts battery, warranty, troubleshoot, jumpstart & charging.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = updateMonthlyCounters,
                                onCheckedChange = { updateMonthlyCounters = it },
                                modifier = Modifier.testTag("past_report_sync_monthly_switch")
                            )
                        }
                    }
                }

                HorizontalDivider()

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Detected Report ($totalJobsQty)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Battery: $batteryJobsQty • Warranty/Service: $serviceJobsQty",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (parsedRows.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Paste your WhatsApp report above to auto-detect plate, payment, scrap, product, rider & phone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        parsedRows.forEachIndexed { idx, row ->
                            PastJobPreviewCard(
                                row = row,
                                onChangeType = { newType ->
                                    parsedRows[idx] = row.copy(jobType = newType)
                                },
                                onChangeQty = { delta ->
                                    val next = (row.quantity + delta).coerceIn(1L, 999L)
                                    parsedRows[idx] = row.copy(quantity = next)
                                },
                                onRemove = {
                                    parsedRows.removeAt(idx)
                                }
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val defaultRider = riderInput.trim().uppercase().ifBlank { "WALK-IN" }
                    val profileId = riderProfiles
                        .firstOrNull { it.name.equals(defaultRider, ignoreCase = true) }
                        ?.id
                        .orEmpty()
                    onSaveReport(
                        selectedDate,
                        defaultRider,
                        profileId,
                        parsedRows.toList(),
                        syncStockAndScrap,
                        syncToRider,
                        updateMonthlyCounters
                    )
                },
                enabled = parsedRows.isNotEmpty(),
                modifier = Modifier.testTag("past_report_save_button")
            ) {
                Text("Save ($totalJobsQty)")
            }
        }
    )

    if (showDatePicker) {
        val initialMillis = ReportFormatter.isoDateToEpochMillis(selectedDate)
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = ReportFormatter.epochMillisToIsoDate(millis)
                            selectedDate = picked
                            syncStockAndScrap = (picked == todayIso)
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun PastJobPreviewCard(
    row: ParsedPastJobRow,
    onChangeType: (JobType) -> Unit,
    onChangeQty: (Long) -> Unit,
    onRemove: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val (bg, fg) = jobTypeColors(row.jobType)
    val productLabel = listOf(row.batterySize, row.brandModel)
        .filter { it.isNotBlank() }
        .joinToString(" ")
    val payLabel = PaymentMethod.fromRaw(row.paymentMethod)?.label

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, bottom = 6.dp, end = 4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = row.customerPlate.ifBlank { productLabel.ifBlank { row.jobType.label } },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRemove) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove entry",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (productLabel.isNotBlank()) {
                PreviewFieldLine("Product", productLabel)
            }
            if (payLabel != null || row.amountRm > 0.0) {
                val payText = buildString {
                    if (payLabel != null) append(payLabel)
                    if (row.amountRm > 0.0) {
                        if (isNotEmpty()) append(" • ")
                        append(ReportFormatter.formatRm(row.amountRm))
                    }
                }
                PreviewFieldLine("Payment", payText)
            }
            if (row.extraRm > 0.0) {
                PreviewFieldLine("Extra", ReportFormatter.formatRm(row.extraRm))
            }
            if (row.otherExtraRm > 0.0) {
                PreviewFieldLine("Other Ext", ReportFormatter.formatRm(row.otherExtraRm))
            }
            PreviewFieldLine(
                "Scrap",
                row.scrapCategory.ifBlank { "No Scrap" }
            )
            if (row.riderName.isNotBlank()) {
                PreviewFieldLine("Rider", row.riderName)
            }
            if (row.customerPhone.isNotBlank()) {
                PreviewFieldLine("Phone", row.customerPhone)
            }
            if (row.note.isNotBlank()) {
                PreviewFieldLine("Note", row.note)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = bg,
                        onClick = { menuExpanded = true },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = "${row.jobType.shortLabel} ▾",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = fg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        JobType.entries.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t.label) },
                                onClick = {
                                    menuExpanded = false
                                    onChangeType(t)
                                }
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onChangeQty(-1L) }) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "${row.quantity}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    IconButton(onClick = { onChangeQty(1L) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase quantity", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewFieldLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(end = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(56.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
