package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DailyJob
import com.example.data.JobType
import com.example.data.ReportFormatter
import com.example.data.WarrantyClaim
import com.example.ui.theme.CautionAmber100
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.ChargeEmerald100
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.InfoSlateBlue
import com.example.ui.theme.ScrapCrimson100
import com.example.ui.theme.ScrapCrimson600
import java.net.URLEncoder
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private data class CustomerHistoryItem(
    val id: String,
    val date: String,
    val title: String,
    val badge: String,
    val isBatteryOrSecondHand: Boolean,
    val savedWarrantyMonths: Int,
    val plate: String,
    val phone: String,
    val name: String,
    val riderOrStatus: String,
    val amountRm: Double,
    val note: String
)

@Composable
fun CustomerWarrantyLookupDialog(
    branchName: String,
    jobs: List<DailyJob>,
    claims: List<WarrantyClaim>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var warrantyMonths by remember { mutableIntStateOf(12) }

    val allRecords = remember(jobs, claims) {
        val jobItems = jobs.filter {
            it.customerPlate.isNotBlank() || it.customerPhone.isNotBlank() || it.customerName.isNotBlank()
        }.map { j ->
            val label = listOf(j.batterySize, j.brandModel)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .ifBlank { j.parsedJobType.label }
            CustomerHistoryItem(
                id = "job_${j.id}",
                date = j.date,
                title = "$label - ${j.quantity}",
                badge = j.parsedJobType.shortLabel,
                isBatteryOrSecondHand = j.parsedJobType == JobType.BATTERY || j.parsedJobType == JobType.SECOND_HAND,
                savedWarrantyMonths = j.warrantyMonths.toInt().coerceAtLeast(0),
                plate = j.customerPlate.trim().uppercase(),
                phone = j.customerPhone.trim(),
                name = j.customerName.trim(),
                riderOrStatus = j.riderName.ifBlank { "WALK-IN" },
                amountRm = j.netAmountRm,
                note = j.note.trim()
            )
        }
        val claimItems = claims.filter {
            it.customerPlate.isNotBlank() || it.customerPhone.isNotBlank() || it.customerName.isNotBlank()
        }.map { c ->
            val label = listOf(c.batterySize, c.brandModel)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .ifBlank { "Warranty Claim" }
            CustomerHistoryItem(
                id = "claim_${c.id}",
                date = c.date,
                title = label,
                badge = "Claim",
                isBatteryOrSecondHand = false,
                savedWarrantyMonths = 0,
                plate = c.customerPlate.trim().uppercase(),
                phone = c.customerPhone.trim(),
                name = c.customerName.trim(),
                riderOrStatus = c.parsedStatus.label,
                amountRm = 0.0,
                note = c.note.trim()
            )
        }
        (jobItems + claimItems).sortedByDescending { it.date }
    }

    val filtered = remember(allRecords, query) {
        val q = query.trim().lowercase()
        val qDigits = q.filter(Char::isDigit)
        if (q.isEmpty()) {
            allRecords.take(30)
        } else {
            allRecords.filter { item ->
                val phoneDigits = item.phone.filter(Char::isDigit)
                item.plate.lowercase().contains(q) ||
                    item.plate.replace(" ", "").lowercase().contains(q.replace(" ", "")) ||
                    item.name.lowercase().contains(q) ||
                    item.phone.lowercase().contains(q) ||
                    (qDigits.length >= 4 && phoneDigits.contains(qDigits)) ||
                    item.title.lowercase().contains(q)
            }
        }
    }

    val today = remember { LocalDate.now() }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Customer & Warranty Lookup",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Search plate, phone, or battery history",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Plate / Phone / Name") },
                    placeholder = { Text("e.g. KCT4000 or 011-6223") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_lookup_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Older sales fallback:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(1, 6, 12, 18, 24).forEach { months ->
                        FilterChip(
                            selected = warrantyMonths == months,
                            onClick = { warrantyMonths = months },
                            label = { Text(if (months == 1) "1m" else "${months}m") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                if (filtered.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (allRecords.isEmpty()) {
                                "No customer plate or phone records yet."
                            } else {
                                "No matching customer records for \"$query\"."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = filtered,
                            key = { idx, item -> "${idx}_${item.id}" }
                        ) { _, item ->
                            val purchaseDate = runCatching { LocalDate.parse(item.date) }.getOrNull()
                            val effectiveMonths = when {
                                item.savedWarrantyMonths > 0 -> item.savedWarrantyMonths
                                item.isBatteryOrSecondHand -> warrantyMonths
                                else -> 0
                            }
                            val expiryDate = if (effectiveMonths > 0 && purchaseDate != null) {
                                purchaseDate.plusMonths(effectiveMonths.toLong())
                            } else null
                            val daysLeft = expiryDate?.let { ChronoUnit.DAYS.between(today, it) }

                            val (statusText, statusBg, statusFg) = when {
                                daysLeft == null -> Triple(item.badge, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                daysLeft < 0 -> Triple("Expired", ScrapCrimson100, ScrapCrimson600)
                                daysLeft <= 30 -> Triple("Expiring (${daysLeft}d)", CautionAmber100, CautionAmber600)
                                else -> Triple("Active (${daysLeft}d)", ChargeEmerald100, ChargeEmerald600)
                            }

                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = item.plate.ifBlank { item.name.ifBlank { item.phone } },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatusPill(
                                            text = statusText,
                                            containerColor = statusBg,
                                            contentColor = statusFg
                                        )
                                    }

                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )

                                    val meta = buildList {
                                        add(ReportFormatter.formatDisplayDate(item.date))
                                        if (item.savedWarrantyMonths > 0) {
                                            add(if (item.savedWarrantyMonths == 1) "1m (2nd-Hand)" else "${item.savedWarrantyMonths}m warr.")
                                        } else if (effectiveMonths > 0) {
                                            add("est. ${effectiveMonths}m")
                                        }
                                        if (expiryDate != null) add("Exp: ${ReportFormatter.formatDisplayDate(expiryDate.toString())}")
                                        if (item.amountRm > 0.0) add(ReportFormatter.formatRm(item.amountRm))
                                        if (item.riderOrStatus.isNotBlank()) add(item.riderOrStatus)
                                    }.joinToString(" • ")
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (item.note.isNotBlank()) {
                                        Text(
                                            text = item.note,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InfoSlateBlue
                                        )
                                    }

                                    if (item.phone.isNotBlank()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${item.phone}"))
                                                    runCatching { context.startActivity(dialIntent) }
                                                        .onFailure {
                                                            Toast.makeText(context, "Unable to open dialer", Toast.LENGTH_SHORT).show()
                                                        }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Call")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    val digits = normalizeWhatsappDigits(item.phone)
                                                    val expPart = expiryDate?.let {
                                                        val label = if (item.savedWarrantyMonths > 0) "warranty until" else "warranty est. until"
                                                        " ($label ${ReportFormatter.formatDisplayDate(it.toString())})"
                                                    }.orEmpty()
                                                    val msg = "Hi! Reminder from ${branchName.uppercase()} regarding your battery " +
                                                        "${item.title}${if (item.plate.isNotBlank()) " (${item.plate})" else ""}$expPart. " +
                                                        "Reply anytime for a free battery health check or warranty support."
                                                    val encoded = URLEncoder.encode(msg, "UTF-8")
                                                    val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits?text=$encoded"))
                                                    runCatching { context.startActivity(waIntent) }
                                                        .onFailure {
                                                            Toast.makeText(context, "WhatsApp not available", Toast.LENGTH_SHORT).show()
                                                        }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("WhatsApp")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("customer_lookup_close_button")
            ) {
                Text("Close")
            }
        }
    )
}

private fun normalizeWhatsappDigits(raw: String): String {
    val digits = raw.filter(Char::isDigit)
    return when {
        digits.startsWith("60") -> digits
        digits.startsWith("0") -> "60${digits.drop(1)}"
        else -> digits
    }
}
