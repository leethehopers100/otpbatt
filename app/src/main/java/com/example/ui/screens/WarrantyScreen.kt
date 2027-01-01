package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import org.json.JSONArray
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ReportFormatter
import com.example.data.StockItem
import com.example.data.WarrantyClaim
import com.example.data.WarrantyClaimStatus
import com.example.data.WarrantyClaimType
import com.example.ui.components.EmptyWorkspaceBanner
import com.example.ui.components.ProductSearchPickerDialog
import com.example.ui.components.ShareReportDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.SupplierPickerDialog
import com.example.ui.components.SupplierSelectorField
import com.example.ui.components.SupplierStore
import com.example.ui.theme.CautionAmber100
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.ChargeEmerald100
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.InfoSlateBlue
import com.example.ui.theme.InfoSlateBlue100
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ScrapCrimson100
import com.example.ui.theme.ScrapCrimson600

@Composable
fun WarrantyScreen(
    claims: List<WarrantyClaim>,
    branchName: String = "MAIN BRANCH",
    activeDate: String = ReportFormatter.todayIsoDate(),
    onAddClaim: () -> Unit,
    onOpenImportWarranty: () -> Unit = {},
    onEditClaim: (WarrantyClaim) -> Unit,
    onUpdateStatus: (WarrantyClaim, WarrantyClaimStatus) -> Unit,
    onUpdateClaimType: (WarrantyClaim, WarrantyClaimType) -> Unit = { _, _ -> },
    onDeleteClaim: (WarrantyClaim) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<WarrantyClaimStatus?>(null) }
    var claimToDelete by remember { mutableStateOf<WarrantyClaim?>(null) }
    var showShareNoteDialog by remember { mutableStateOf(false) }

    val totalCount = claims.size
    val completedCount = claims.count { it.parsedStatus.isCompleted }
    val activeCount = totalCount - completedCount

    val filtered = remember(claims, query, statusFilter) {
        val q = query.trim().lowercase()
        claims.filter { c ->
            val matchStatus = if (statusFilter == null) {
                !c.parsedStatus.isCompleted
            } else {
                c.parsedStatus == statusFilter
            }
            val matchQuery = q.isEmpty() ||
                c.batterySize.lowercase().contains(q) ||
                c.brandModel.lowercase().contains(q) ||
                c.customerPlate.lowercase().contains(q) ||
                c.customerPhone.lowercase().contains(q) ||
                c.supplier.lowercase().contains(q) ||
                c.serialNo.lowercase().contains(q) ||
                c.parsedClaimType.label.lowercase().contains(q) ||
                c.note.lowercase().contains(q)
            matchStatus && matchQuery
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WarrantySummaryCard(
                        label = "Active",
                        value = "$activeCount",
                        accent = CautionAmber600,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { statusFilter = null }
                    )
                    WarrantySummaryCard(
                        label = "Completed",
                        value = "$completedCount",
                        accent = ChargeEmerald600,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { statusFilter = WarrantyClaimStatus.REPLACED }
                    )
                    WarrantySummaryCard(
                        label = "Total",
                        value = "$totalCount",
                        accent = InfoSlateBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onAddClaim,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("warranty_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add warranty claim",
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Claim", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenImportWarranty,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("warranty_upload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = "Upload warranty claims",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Upload", maxLines = 1)
                    }
                    if (activeCount > 0) {
                        OutlinedButton(
                            onClick = { showShareNoteDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("warranty_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share warranty note",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share", maxLines = 1)
                        }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search plate, phone, size, brand, serial...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("warranty_search_input")
                )
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("Active ($activeCount)") },
                        modifier = Modifier.testTag("warranty_filter_all")
                    )
                    WarrantyClaimStatus.entries.forEach { st ->
                        val count = claims.count { it.parsedStatus == st }
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text("${st.label} ($count)") },
                            modifier = Modifier.testTag("warranty_filter_${st.name.lowercase()}")
                        )
                    }
                }
            }

            if (claims.isEmpty()) {
                item {
                    EmptyWorkspaceBanner(
                        title = "No warranty claims yet",
                        description = "Track battery warranty claims, customer phone/plate details, supplier submissions, serial numbers, and replacement status.",
                        onPrimaryAction = onAddClaim,
                        primaryActionLabel = "Add First Claim"
                    )
                }
            } else if (filtered.isEmpty()) {
                item {
                    val onlyCompletedLeft = statusFilter == null && query.isBlank() && activeCount == 0 && completedCount > 0
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = if (onlyCompletedLeft) ChargeEmerald600 else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = if (onlyCompletedLeft) "All claims completed" else "No matching warranty claims",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (onlyCompletedLeft) {
                                    "Completed claims are hidden from the active list. Tap Completed to view $completedCount saved record(s)."
                                } else {
                                    "Try clearing your search or choosing another tab."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (onlyCompletedLeft) {
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedButton(
                                    onClick = { statusFilter = WarrantyClaimStatus.REPLACED },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("warranty_view_completed_button")
                                ) {
                                    Text("View Completed ($completedCount)")
                                }
                            }
                        }
                    }
                }
            } else if (statusFilter == null) {
                val groupedSections = WarrantyClaimStatus.entries
                    .filterNot { it.isCompleted }
                    .mapNotNull { st ->
                        val list = filtered.filter { it.parsedStatus == st }
                        if (list.isEmpty()) null else st to list
                    }
                groupedSections.forEachIndexed { sectionIndex, (sectionStatus, sectionClaims) ->
                    item(key = "warranty_header_${sectionStatus.name}") {
                        val (pillBg, pillFg) = statusColors(sectionStatus)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = if (sectionIndex > 0) 10.dp else 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusPill(
                                text = "${sectionStatus.label} (${sectionClaims.size})",
                                containerColor = pillBg,
                                contentColor = pillFg
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f))
                        }
                    }
                    items(sectionClaims, key = { it.id }) { claim ->
                        WarrantyClaimCard(
                            claim = claim,
                            onEdit = { onEditClaim(claim) },
                            onChangeStatus = { newStatus -> onUpdateStatus(claim, newStatus) },
                            onChangeClaimType = { newType -> onUpdateClaimType(claim, newType) },
                            onDelete = { claimToDelete = claim },
                            onCallPhone = { phone ->
                                val cleanPhone = phone.replace(Regex("[^0-9+]"), "")
                                if (cleanPhone.isNotEmpty()) {
                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
                                    runCatching { context.startActivity(intent) }
                                }
                            }
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { claim ->
                    WarrantyClaimCard(
                        claim = claim,
                        onEdit = { onEditClaim(claim) },
                        onChangeStatus = { newStatus -> onUpdateStatus(claim, newStatus) },
                        onChangeClaimType = { newType -> onUpdateClaimType(claim, newType) },
                        onDelete = { claimToDelete = claim },
                        onCallPhone = { phone ->
                            val cleanPhone = phone.replace(Regex("[^0-9+]"), "")
                            if (cleanPhone.isNotEmpty()) {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
                                runCatching { context.startActivity(intent) }
                            }
                        }
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(78.dp)) }
        }
    }

    if (showShareNoteDialog) {
        val noteText = remember(branchName, activeDate, claims) {
            ReportFormatter.buildWarrantyClaimsNote(branchName, activeDate, claims)
        }
        ShareReportDialog(
            reportText = noteText,
            onDismiss = { showShareNoteDialog = false },
            onCopied = {
                showShareNoteDialog = false
                Toast.makeText(context, "Warranty note copied", Toast.LENGTH_SHORT).show()
            },
            title = "Warranty Claims Note",
            subtitle = "Active claims only (completed excluded)"
        )
    }

    claimToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { claimToDelete = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Delete Warranty Claim?") },
            text = {
                Text("Remove claim for ${target.batterySize} ${target.brandModel} (${target.customerPlate.ifBlank { target.customerPhone.ifBlank { target.date } }})?")
            },
            dismissButton = {
                TextButton(onClick = { claimToDelete = null }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteClaim(target)
                        claimToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_warranty_button")
                ) {
                    Text("Delete")
                }
            }
        )
    }
}

@Composable
private fun WarrantySummaryCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun WarrantyClaimCard(
    claim: WarrantyClaim,
    onEdit: () -> Unit,
    onChangeStatus: (WarrantyClaimStatus) -> Unit,
    onChangeClaimType: (WarrantyClaimType) -> Unit,
    onDelete: () -> Unit,
    onCallPhone: (String) -> Unit
) {
    var statusMenuOpen by remember { mutableStateOf(false) }
    var typeMenuOpen by remember { mutableStateOf(false) }
    val status = claim.parsedStatus
    val (bgColor, fgColor) = statusColors(status)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("warranty_card_${claim.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = claim.batterySize.ifBlank { "WARRANTY" },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(claim.brandModel)
                            if (claim.date.isNotBlank()) {
                                append(" • ")
                                append(ReportFormatter.formatDisplayDate(claim.date))
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val cType = claim.parsedClaimType
                    val (typeBg, typeFg) = claimTypeColors(cType)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { typeMenuOpen = true }
                                    .testTag("warranty_type_${claim.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                StatusPill(
                                    text = cType.label,
                                    containerColor = typeBg,
                                    contentColor = typeFg
                                )
                            }
                            DropdownMenu(
                                expanded = typeMenuOpen,
                                onDismissRequest = { typeMenuOpen = false }
                            ) {
                                WarrantyClaimType.entries.forEach { ct ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (ct == WarrantyClaimType.NEW_BATTERY) "${ct.label} (Stock -1 on Complete)"
                                                else ct.label
                                            )
                                        },
                                        onClick = {
                                            typeMenuOpen = false
                                            if (ct != cType) onChangeClaimType(ct)
                                        }
                                    )
                                }
                            }
                        }
                        if (cType == WarrantyClaimType.NEW_BATTERY && claim.deductedStockId.isNotBlank()) {
                            StatusPill(
                                text = "Stock -1",
                                containerColor = ScrapCrimson100,
                                contentColor = ScrapCrimson600
                            )
                        }
                    }
                }
                Box {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { statusMenuOpen = true }
                            .testTag("warranty_status_${claim.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        StatusPill(
                            text = status.label,
                            containerColor = bgColor,
                            contentColor = fgColor
                        )
                    }
                    DropdownMenu(
                        expanded = statusMenuOpen,
                        onDismissRequest = { statusMenuOpen = false }
                    ) {
                        WarrantyClaimStatus.entries.forEach { st ->
                            DropdownMenuItem(
                                text = { Text(st.label) },
                                onClick = {
                                    statusMenuOpen = false
                                    if (st != status) onChangeStatus(st)
                                }
                            )
                        }
                    }
                }
            }

            if (claim.hasCustomerInfo) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (claim.customerPlate.isNotBlank()) {
                                Text(
                                    text = claim.customerPlate,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (claim.customerPhone.isNotBlank()) {
                                Text(
                                    text = claim.customerPhone,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                    color = InfoSlateBlue,
                                    maxLines = 1
                                )
                            }
                        }
                        if (claim.customerPhone.isNotBlank()) {
                            IconButton(
                                onClick = { onCallPhone(claim.customerPhone) },
                                modifier = Modifier.testTag("warranty_call_${claim.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = "Call ${claim.customerPhone}",
                                    tint = ChargeEmerald600,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (claim.supplier.isNotBlank() || claim.serialNo.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (claim.supplier.isNotBlank()) {
                        Text(
                            text = "Supplier: ${claim.supplier}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (claim.serialNo.isNotBlank()) {
                        Text(
                            text = "S/N: ${claim.serialNo}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (claim.note.isNotBlank()) {
                Text(
                    text = claim.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tap claim type or status badge to update",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("warranty_edit_${claim.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit warranty claim",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("warranty_delete_${claim.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete warranty claim",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun statusColors(status: WarrantyClaimStatus): Pair<Color, Color> = when (status) {
    WarrantyClaimStatus.PENDING -> CautionAmber100 to CautionAmber600
    WarrantyClaimStatus.APPROVED -> InfoSlateBlue100 to InfoSlateBlue
    WarrantyClaimStatus.PROGRESS_SUPPLIER -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    WarrantyClaimStatus.REJECTED -> ScrapCrimson100 to ScrapCrimson600
    WarrantyClaimStatus.REPLACED -> ChargeEmerald100 to ChargeEmerald600
}

private fun claimTypeColors(claimType: WarrantyClaimType): Pair<Color, Color> = when (claimType) {
    WarrantyClaimType.NEW_BATTERY -> ChargeEmerald100 to ChargeEmerald600
    WarrantyClaimType.REPAIR -> InfoSlateBlue100 to InfoSlateBlue
    WarrantyClaimType.SUPPLIER_CLAIM -> CautionAmber100 to CautionAmber600
}

@Composable
fun WarrantyClaimDialog(
    existing: WarrantyClaim?,
    defaultDate: String,
    stockItems: List<StockItem> = emptyList(),
    supplierSuggestions: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (WarrantyClaim, String?) -> Unit
) {
    val context = LocalContext.current
    var savedSuppliers by remember { mutableStateOf(SupplierStore.load(context)) }
    val allSuppliers = remember(savedSuppliers, supplierSuggestions) {
        SupplierStore.mergeSuppliers(savedSuppliers, supplierSuggestions)
    }

    var date by remember(existing?.id) { mutableStateOf(existing?.date ?: defaultDate) }
    var batterySize by remember(existing?.id) { mutableStateOf(existing?.batterySize ?: "") }
    var brandModel by remember(existing?.id) { mutableStateOf(existing?.brandModel ?: "") }
    var claimType by remember(existing?.id) {
        mutableStateOf(existing?.parsedClaimType ?: WarrantyClaimType.SUPPLIER_CLAIM)
    }
    var selectedStockId by remember(existing?.id) {
        mutableStateOf(existing?.deductedStockId?.takeIf { it.isNotBlank() })
    }
    var showProductPicker by remember { mutableStateOf(false) }
    var showSupplierPicker by remember { mutableStateOf(false) }
    var status by remember(existing?.id) { mutableStateOf(existing?.parsedStatus ?: WarrantyClaimStatus.PENDING) }
    var customerPlate by remember(existing?.id) { mutableStateOf(existing?.customerPlate ?: "") }
    var customerPhone by remember(existing?.id) { mutableStateOf(existing?.customerPhone ?: "") }
    var supplier by remember(existing?.id) { mutableStateOf(existing?.supplier ?: "") }
    var serialNo by remember(existing?.id) { mutableStateOf(existing?.serialNo ?: "") }
    var note by remember(existing?.id) { mutableStateOf(existing?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (existing == null) "Add Warranty Claim" else "Edit Warranty Claim") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Claim Type",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WarrantyClaimType.entries.forEach { ct ->
                        FilterChip(
                            selected = claimType == ct,
                            onClick = { claimType = ct },
                            label = { Text(ct.label) },
                            modifier = Modifier.testTag("warranty_dialog_type_${ct.name.lowercase()}")
                        )
                    }
                }
                Text(
                    text = if (claimType == WarrantyClaimType.NEW_BATTERY) {
                        "Deducts 1 unit from stock once claim is marked Completed."
                    } else {
                        "Does not deduct from stock."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (claimType == WarrantyClaimType.NEW_BATTERY) ChargeEmerald600
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Claim Status",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WarrantyClaimStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) },
                            modifier = Modifier.testTag("warranty_dialog_status_${st.name.lowercase()}")
                        )
                    }
                }
                if (stockItems.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showProductPicker = true }
                            .testTag("warranty_product_picker_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Pick product from stock list",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (batterySize.isNotBlank() || brandModel.isNotBlank()) {
                                        listOf(batterySize, brandModel).filter { it.isNotBlank() }.joinToString(" • ")
                                    } else {
                                        "Pick product from stock list"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Tap product size to choose brand",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = batterySize,
                    onValueChange = {
                        batterySize = it.uppercase()
                        selectedStockId = null
                        error = null
                    },
                    label = { Text("Battery Size (e.g. NS40ZL)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("warranty_size_input")
                )
                OutlinedTextField(
                    value = brandModel,
                    onValueChange = {
                        brandModel = it.uppercase()
                        selectedStockId = null
                        error = null
                    },
                    label = { Text("Brand / Model (e.g. AMARON GO)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("warranty_brand_input")
                )
                SupplierSelectorField(
                    supplier = supplier,
                    totalSuppliers = allSuppliers.size,
                    onClick = { showSupplierPicker = true },
                    modifier = Modifier.testTag("warranty_supplier_picker_button")
                )
                OutlinedTextField(
                    value = serialNo,
                    onValueChange = { serialNo = it.uppercase() },
                    label = { Text("Serial No.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("warranty_serial_input")
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Claim Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("warranty_date_input")
                )
                HorizontalDivider()
                Text(
                    text = "Customer Details (optional)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customerPlate,
                        onValueChange = { customerPlate = it.uppercase() },
                        label = { Text("Plate No.") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("warranty_plate_input")
                    )
                    OutlinedTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it },
                        label = { Text("Phone No.") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1.1f).testTag("warranty_phone_input")
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Fault / Claim Note") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("warranty_note_input")
                )
                if (error != null) {
                    Text(
                        text = error!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanSize = batterySize.trim().uppercase()
                    val cleanBrand = brandModel.trim().uppercase()
                    if (cleanSize.isEmpty() && cleanBrand.isEmpty()) {
                        error = "Enter battery size or brand/model."
                        return@Button
                    }
                    val effectiveStockId = if (
                        claimType == WarrantyClaimType.NEW_BATTERY &&
                        status.isCompleted &&
                        existing?.parsedStatus?.isCompleted == true
                    ) {
                        selectedStockId ?: stockItems.firstOrNull {
                            it.groupName.equals(cleanSize, ignoreCase = true) &&
                                it.variantName.equals(cleanBrand, ignoreCase = true)
                        }?.id.orEmpty()
                    } else {
                        ""
                    }
                    onSave(
                        WarrantyClaim(
                            id = existing?.id.orEmpty(),
                            date = date.trim().ifEmpty { defaultDate },
                            batterySize = cleanSize.ifEmpty { cleanBrand.take(50) },
                            brandModel = cleanBrand.ifEmpty { cleanSize.take(60) },
                            claimType = claimType.name,
                            deductedStockId = effectiveStockId,
                            status = status.name,
                            customerPlate = customerPlate.trim().uppercase(),
                            customerName = "",
                            customerPhone = customerPhone.trim(),
                            supplier = supplier.trim(),
                            serialNo = serialNo.trim().uppercase(),
                            note = note.trim(),
                            createdAt = existing?.createdAt
                        ),
                        existing?.id?.takeIf { it.isNotBlank() }
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("warranty_save_button")
            ) {
                Text(if (existing == null) "Save Claim" else "Update Claim")
            }
        }
    )

    if (showSupplierPicker) {
        SupplierPickerDialog(
            suppliers = allSuppliers,
            savedSuppliers = savedSuppliers,
            selectedSupplier = supplier,
            onDismiss = { showSupplierPicker = false },
            onSelect = { picked ->
                supplier = picked
                showSupplierPicker = false
            },
            onAddSupplier = { newName ->
                val clean = newName.trim()
                if (clean.isNotEmpty()) {
                    val updated = SupplierStore.mergeSuppliers(savedSuppliers, listOf(clean))
                    savedSuppliers = updated
                    SupplierStore.save(context, updated)
                    supplier = clean
                    showSupplierPicker = false
                }
            },
            onDeleteSavedSupplier = { toRemove ->
                val updated = savedSuppliers.filterNot { it.equals(toRemove, ignoreCase = true) }
                savedSuppliers = updated
                SupplierStore.save(context, updated)
                if (supplier.equals(toRemove, ignoreCase = true)) {
                    supplier = ""
                }
            }
        )
    }

    if (showProductPicker) {
        ProductSearchPickerDialog(
            stockItems = stockItems,
            selectedId = selectedStockId,
            showStockQty = false,
            onDismiss = { showProductPicker = false },
            onSelect = { picked ->
                selectedStockId = picked.id
                batterySize = picked.groupName.uppercase()
                brandModel = picked.variantName.uppercase()
                error = null
                showProductPicker = false
            }
        )
    }
}
