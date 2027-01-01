package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.JobType
import com.example.data.ReportFormatter
import com.example.data.RiderProfile
import com.example.data.StockItem
import com.example.data.WarrantyClaim
import com.example.data.WarrantyClaimType
import com.example.ui.theme.CautionAmber100
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.ChargeEmerald100
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.InfoSlateBlue
import com.example.ui.theme.InfoSlateBlue100
import com.example.ui.theme.ScrapCrimson600

data class WarrantyCompletionResult(
    val completionDate: String,
    val reportJobType: JobType,
    val logToReport: Boolean,
    val selectedRider: RiderProfile?,
    val riderExtraRm: Double,
    val stockToDeduct: StockItem?
)

fun isWarrantyAutoCreatedFromService(claim: WarrantyClaim): Boolean {
    val n = claim.note.lowercase()
    return n.contains("[warranty service]") ||
        n.contains("[free warranty service]") ||
        n.contains("from warranty service") ||
        n.contains("from free warranty service")
}

fun buildCompletedWarrantyJobNote(claim: WarrantyClaim, reportType: JobType): String {
    val parts = mutableListOf<String>()
    parts.add(if (reportType == JobType.FREE_WARRANTY) "Free Warranty Claim" else "Warranty Claim")
    if (claim.parsedClaimType != WarrantyClaimType.SUPPLIER_CLAIM) {
        parts.add(claim.parsedClaimType.label)
    }
    if (claim.supplier.isNotBlank()) parts.add("Supplier: ${claim.supplier.trim()}")
    if (claim.serialNo.isNotBlank()) parts.add("S/N: ${claim.serialNo.trim()}")
    val cleanedNote = claim.note
        .replace("[Free Warranty service]", "", ignoreCase = true)
        .replace("[Warranty service]", "", ignoreCase = true)
        .replace("Auto-created from Free Warranty service", "", ignoreCase = true)
        .replace("Auto-created from Warranty service", "", ignoreCase = true)
        .trim()
    if (cleanedNote.isNotBlank()) parts.add(cleanedNote)
    return parts.joinToString(" • ").take(400)
}

@Composable
fun CompleteWarrantyClaimDialog(
    claim: WarrantyClaim,
    defaultDate: String,
    stockItems: List<StockItem>,
    workingRiders: List<RiderProfile>,
    onDismiss: () -> Unit,
    onConfirm: (WarrantyCompletionResult) -> Unit
) {
    val alreadyFromService = remember(claim.id, claim.note) {
        isWarrantyAutoCreatedFromService(claim)
    }
    val initialReportType = remember(claim.id, claim.note, claim.brandModel, claim.batterySize) {
        val text = "${claim.note} ${claim.brandModel} ${claim.batterySize}".lowercase()
        if (text.contains("free warranty")) JobType.FREE_WARRANTY else JobType.WARRANTY
    }
    val needsNewBatteryStock = claim.parsedClaimType == WarrantyClaimType.NEW_BATTERY &&
        claim.deductedStockId.isBlank()

    val autoMatchedStock = remember(claim.batterySize, claim.brandModel, stockItems) {
        stockItems.firstOrNull {
            it.groupName.equals(claim.batterySize, ignoreCase = true) &&
                it.variantName.equals(claim.brandModel, ignoreCase = true)
        } ?: stockItems.firstOrNull {
            claim.batterySize.isNotBlank() &&
                it.groupName.equals(claim.batterySize, ignoreCase = true) &&
                it.quantity > 0L
        }
    }

    val sortedWorking = remember(workingRiders) { workingRiders.sortedBy { it.name } }

    var completionDate by remember(claim.id, defaultDate) { mutableStateOf(defaultDate) }
    var reportJobType by remember(claim.id) { mutableStateOf(initialReportType) }
    var logToReport by remember(claim.id) { mutableStateOf(!alreadyFromService) }
    var selectedRiderId by remember(claim.id, sortedWorking) {
        mutableStateOf(sortedWorking.firstOrNull()?.id.orEmpty())
    }
    var awardExtra by remember(claim.id, sortedWorking) {
        mutableStateOf(sortedWorking.isNotEmpty())
    }
    var extraRmText by remember(claim.id) { mutableStateOf("5") }
    var deductStock by remember(claim.id, needsNewBatteryStock, autoMatchedStock) {
        mutableStateOf(needsNewBatteryStock && autoMatchedStock != null && autoMatchedStock.quantity > 0L)
    }
    var selectedStock by remember(claim.id, autoMatchedStock) { mutableStateOf(autoMatchedStock) }
    var showStockPicker by remember { mutableStateOf(false) }

    val activeRider = sortedWorking.firstOrNull { it.id == selectedRiderId }
    val parsedExtra = extraRmText.toDoubleOrNull()?.coerceIn(0.0, 10000.0) ?: 5.0

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = ChargeEmerald600
            )
        },
        title = { Text("Complete Warranty Claim") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = ChargeEmerald100,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = listOf(claim.batterySize, claim.brandModel)
                                .filter { it.isNotBlank() }
                                .joinToString(" • ")
                                .ifBlank { "WARRANTY CLAIM" },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChargeEmerald600,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = buildList {
                            add(claim.parsedClaimType.label)
                            if (claim.customerPlate.isNotBlank()) add(claim.customerPlate)
                            if (claim.customerPhone.isNotBlank()) add(claim.customerPhone)
                        }.joinToString(" • ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelSmall,
                                color = ChargeEmerald600.copy(alpha = 0.9f)
                            )
                        }
                    }
                }

                Text(
                    text = "Report Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = reportJobType == JobType.WARRANTY,
                        onClick = { reportJobType = JobType.WARRANTY },
                        label = { Text("Warranty Report") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("complete_warranty_type_warranty")
                    )
                    FilterChip(
                        selected = reportJobType == JobType.FREE_WARRANTY,
                        onClick = { reportJobType = JobType.FREE_WARRANTY },
                        label = { Text("Free Warranty") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("complete_warranty_type_free")
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { logToReport = !logToReport }
                ) {
                    Checkbox(
                        checked = logToReport,
                        onCheckedChange = { logToReport = it },
                        modifier = Modifier.testTag("complete_warranty_log_report_checkbox")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (reportJobType == JobType.FREE_WARRANTY) {
                                "Add to Free Warranty & Share Report"
                            } else {
                                "Add to Warranty & Share Report"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                        if (alreadyFromService) {
                            Text(
                                text = "Already entered from Add Service (keep unchecked to avoid duplicate).",
                                style = MaterialTheme.typography.labelSmall,
                                color = CautionAmber600
                            )
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        tint = if (sortedWorking.isNotEmpty()) ChargeEmerald600 else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Working Rider Extra",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (sortedWorking.isEmpty()) {
                    Surface(
                        color = CautionAmber100,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No rider is currently ON (Working). Turn a rider ON in Riders tab to auto-award RM 5 extra.",
                            style = MaterialTheme.typography.labelSmall,
                            color = CautionAmber600,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    if (sortedWorking.size >= 2) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            sortedWorking.forEach { r ->
                                FilterChip(
                                    selected = selectedRiderId == r.id,
                                    onClick = { selectedRiderId = r.id },
                                    label = { Text(r.name) },
                                    modifier = Modifier.testTag("complete_warranty_rider_${r.name.lowercase()}")
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = awardExtra,
                            onCheckedChange = { awardExtra = it },
                            modifier = Modifier.testTag("complete_warranty_extra_checkbox")
                        )
                        Text(
                            text = "${activeRider?.name ?: "Rider"} gets Extra (RM)",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = extraRmText,
                            onValueChange = { extraRmText = it },
                            enabled = awardExtra,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .width(84.dp)
                                .testTag("complete_warranty_extra_input")
                        )
                    }
                }

                if (claim.parsedClaimType == WarrantyClaimType.NEW_BATTERY) {
                    HorizontalDivider()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Inventory2,
                            contentDescription = null,
                            tint = InfoSlateBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "New Battery Stock Deduction",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (claim.deductedStockId.isNotBlank()) {
                        Surface(
                            color = InfoSlateBlue100,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Stock (-1) was already deducted for this claim.",
                                style = MaterialTheme.typography.labelSmall,
                                color = InfoSlateBlue,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else if (stockItems.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selectedStock != null && deductStock) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showStockPicker = true }
                                .testTag("complete_warranty_stock_picker")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Pick replacement stock",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedStock?.let { "${it.groupName} — ${it.variantName}" }
                                            ?: "Pick product to deduct (-1)",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    selectedStock?.let { s ->
                                        Text(
                                            text = "${s.quantity} in stock",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (s.quantity > 0L) ChargeEmerald600 else ScrapCrimson600
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = deductStock,
                                onCheckedChange = { checked ->
                                    deductStock = checked && selectedStock != null
                                    if (checked && selectedStock == null) {
                                        showStockPicker = true
                                    }
                                },
                                modifier = Modifier.testTag("complete_warranty_deduct_checkbox")
                            )
                            Text(
                                text = "Deduct 1 unit from selected stock now",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = completionDate,
                    onValueChange = { completionDate = it },
                    label = { Text("Completion Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complete_warranty_date_input")
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanDate = completionDate.trim().ifEmpty { defaultDate }
                    val stockToUse = if (claim.deductedStockId.isBlank() && deductStock) selectedStock else null
                    val finalRider = activeRider
                    val finalExtra = if (finalRider != null && awardExtra) parsedExtra else 0.0
                    onConfirm(
                        WarrantyCompletionResult(
                            completionDate = cleanDate,
                            reportJobType = reportJobType,
                            logToReport = logToReport,
                            selectedRider = finalRider,
                            riderExtraRm = finalExtra,
                            stockToDeduct = stockToUse
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ChargeEmerald600),
                modifier = Modifier.testTag("complete_warranty_confirm_button")
            ) {
                Text("Complete Claim")
            }
        }
    )

    if (showStockPicker) {
        ProductSearchPickerDialog(
            stockItems = stockItems,
            selectedId = selectedStock?.id,
            onDismiss = { showStockPicker = false },
            onSelect = { item ->
                selectedStock = item
                deductStock = item.quantity > 0L
                showStockPicker = false
            }
        )
    }
}
