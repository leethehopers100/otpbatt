package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MovementType
import com.example.data.ReportFormatter
import com.example.data.ScrapItem
import com.example.data.SecondHandItem
import com.example.data.StockItem
import com.example.data.StockMovement
import com.example.data.StockNameHelper
import com.example.data.StockSubTab
import com.example.data.WarrantyClaim
import com.example.ui.components.EmptyWorkspaceBanner
import com.example.ui.components.QtyStepper
import com.example.ui.components.ShareReportDialog
import com.example.ui.components.StatusPill
import com.example.util.BuyTransactionRecord
import com.example.util.BuyTransactionStore
import com.example.util.BuyTransactionType
import com.example.util.ExcelExportHelper
import com.example.util.ScrapClearRecord
import com.example.util.ScrapClearStore
import com.example.ui.theme.CautionAmber100
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.ChargeEmerald100
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.InfoSlateBlue
import com.example.ui.theme.InfoSlateBlue100
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ScrapCrimson100
import com.example.ui.theme.ScrapCrimson600

private enum class StockFilter(val label: String) {
    ALL("All"),
    LOW("Low Stock"),
    OUT("Out (0)")
}

@Composable
fun StockScreen(
    selectedTab: StockSubTab,
    onSelectTab: (StockSubTab) -> Unit,
    stockItems: List<StockItem>,
    movements: List<StockMovement>,
    secondHandItems: List<SecondHandItem>,
    scrapItems: List<ScrapItem>,
    monthLabel: String,
    branchName: String = "MAIN BRANCH",
    branchId: String = "",
    activeDate: String = ReportFormatter.todayIsoDate(),
    warrantyClaims: List<WarrantyClaim> = emptyList(),
    onOpenImportStock: () -> Unit,
    onAdjustStock: (StockItem, Long) -> Unit,
    onStockInItem: (StockItem) -> Unit,
    onEditStockItem: (StockItem) -> Unit,
    onRenameStockItem: (StockItem, String) -> Unit,
    onRenameStockGroup: (String, String) -> Unit,
    onAutoSplitSlashItems: () -> Unit,
    onAddBrandToGroup: (String, Long) -> Unit,
    onDeleteStockItem: (StockItem) -> Unit,
    onMoveStockItem: (StockItem, Int) -> Unit,
    onMoveStockGroup: (String, Int) -> Unit,
    onAdjustSecondHand: (SecondHandItem, Long) -> Unit,
    onAdjustSecondHandFloating: (SecondHandItem, Long) -> Unit = { _, _ -> },
    onEditSecondHand: (SecondHandItem) -> Unit,
    onOpenImportSecondHand: () -> Unit = {},
    onAdjustScrap: (ScrapItem, Long) -> Unit,
    onEditScrap: (ScrapItem) -> Unit,
    onOpenImportScrap: () -> Unit = {},
    onClearScrap: (List<ScrapItem>, String) -> Unit = { _, _ -> }
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PrimaryTabRow(
            selectedTabIndex = selectedTab.ordinal,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
        ) {
            StockSubTab.entries.forEach { tab ->
                Tab(
                    selected = selectedTab == tab,
                    onClick = { onSelectTab(tab) },
                    text = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("stock_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (selectedTab) {
            StockSubTab.NEW_STOCK -> NewStockTab(
                items = stockItems,
                branchName = branchName,
                activeDate = activeDate,
                warrantyClaims = warrantyClaims,
                onOpenImportStock = onOpenImportStock,
                onAdjust = onAdjustStock,
                onStockIn = onStockInItem,
                onEdit = onEditStockItem,
                onRenameGroup = onRenameStockGroup,
                onAutoSplitSlashItems = onAutoSplitSlashItems,
                onAddBrandToGroup = onAddBrandToGroup,
                onDelete = onDeleteStockItem
            )
            StockSubTab.MOVEMENTS -> MovementsTab(movements = movements)
            StockSubTab.SECOND_HAND -> SecondHandTab(
                items = secondHandItems,
                branchName = branchName,
                activeDate = activeDate,
                onOpenImport = onOpenImportSecondHand,
                onAdjust = onAdjustSecondHand,
                onAdjustFloating = onAdjustSecondHandFloating,
                onEdit = onEditSecondHand
            )
            StockSubTab.SCRAP -> ScrapTab(
                items = scrapItems,
                monthLabel = monthLabel,
                branchName = branchName,
                branchId = branchId,
                activeDate = activeDate,
                onOpenImport = onOpenImportScrap,
                onAdjust = onAdjustScrap,
                onEdit = onEditScrap,
                onClearScrap = onClearScrap
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewStockTab(
    items: List<StockItem>,
    branchName: String,
    activeDate: String,
    warrantyClaims: List<WarrantyClaim> = emptyList(),
    onOpenImportStock: () -> Unit,
    onAdjust: (StockItem, Long) -> Unit,
    onStockIn: (StockItem) -> Unit,
    onEdit: (StockItem) -> Unit,
    onRenameGroup: (String, String) -> Unit,
    onAutoSplitSlashItems: () -> Unit,
    onAddBrandToGroup: (String, Long) -> Unit,
    onDelete: (StockItem) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(StockFilter.ALL) }
    var stockToDelete by remember { mutableStateOf<StockItem?>(null) }
    var groupToRename by remember { mutableStateOf<String?>(null) }
    var expandedGroups by remember { mutableStateOf<Set<String>>(emptySet()) }
    var lastAutoSplitSignature by remember { mutableStateOf<String?>(null) }
    var showShareStockDialog by remember { mutableStateOf(false) }
    var showOrderDialog by remember { mutableStateOf(false) }
    var orderNoteToShare by remember { mutableStateOf<String?>(null) }

    val slashSignature = remember(items) {
        items
            .filter { StockNameHelper.needsSplit(it.groupName, it.variantName) }
            .sortedBy { it.id }
            .joinToString("|") { "${it.id}:${it.groupName}:${it.variantName}" }
    }
    LaunchedEffect(slashSignature) {
        if (slashSignature.isNotEmpty() && slashSignature != lastAutoSplitSignature) {
            lastAutoSplitSignature = slashSignature
            onAutoSplitSlashItems()
        }
    }

    val itemSpacingDp = 6.dp
    val totalUnits = items.sumOf { it.quantity }
    val outCount = items.count { it.outOfStock }

    val filtered = remember(items, query, filter) {
        items.filter { item ->
            val q = query.trim().lowercase()
            val matchQ = q.isEmpty() ||
                item.groupName.lowercase().contains(q) ||
                item.variantName.lowercase().contains(q)
            val matchF = when (filter) {
                StockFilter.ALL -> true
                StockFilter.LOW -> item.lowStock
                StockFilter.OUT -> item.outOfStock
            }
            matchQ && matchF
        }
    }

    val grouped = remember(filtered) {
        filtered
            .sortedWith(compareBy<StockItem> { it.groupOrder }.thenBy { it.variantName })
            .groupBy { it.groupName }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(itemSpacingDp)
    ) {
        item {
            val isFilteredView = query.isNotBlank() || filter != StockFilter.ALL
            val filteredUnits = filtered.sumOf { it.quantity }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StockSummaryChip("Closing", "$totalUnits", ChargeEmerald600, Modifier.weight(1f))
                if (isFilteredView) {
                    StockSummaryChip("Shown", "$filteredUnits", InfoSlateBlue, Modifier.weight(1f))
                } else {
                    StockSummaryChip("Out (0)", "$outCount", ScrapCrimson600, Modifier.weight(1f))
                }
            }
        }
        val alertLowCount = items.count { it.outOfStock || it.lowStock }
        if (alertLowCount > 0) {
            item(key = "low_stock_alert_banner") {
                Surface(
                    color = CautionAmber100,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CautionAmber600.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("low_stock_alert_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$alertLowCount SKU${if (alertLowCount == 1) "" else "s"} Low or Out of Stock",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = CautionAmber600
                            )
                            Text(
                                text = "Tap Restock to send supplier order list",
                                style = MaterialTheme.typography.labelSmall,
                                color = CautionAmber600.copy(alpha = 0.85f)
                            )
                        }
                        FilledTonalButton(
                            onClick = { showOrderDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("low_stock_restock_button")
                        ) {
                            Text("Restock", maxLines = 1)
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenImportStock,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.35f)
                            .testTag("upload_stock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = "Upload stock file",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Upload Stock", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { ExcelExportHelper.shareStockTemplateCsv(context, branchName) },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stock_template_excel_button")
                    ) {
                        Text("Excel Format", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (items.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showShareStockDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stock_share_list_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share stock list note",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Share List",
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = { items.firstOrNull()?.let { onStockIn(it) } },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("stock_key_in_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddBox,
                                contentDescription = "Key in stock",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Key In",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { showOrderDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stock_order_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingCart,
                                contentDescription = "Order stock",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Order Stock",
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            if (showShareStockDialog) {
                val stockNote = remember(branchName, activeDate, items, warrantyClaims) {
                    ReportFormatter.buildStockListNote(branchName, activeDate, items, warrantyClaims)
                }
                ShareReportDialog(
                    reportText = stockNote,
                    onDismiss = { showShareStockDialog = false },
                    onCopied = {
                        showShareStockDialog = false
                        Toast.makeText(context, "Stock list copied", Toast.LENGTH_SHORT).show()
                    },
                    onExportExcel = {
                        ExcelExportHelper.shareStockReportCsv(
                            context = context,
                            branchName = branchName,
                            activeDate = activeDate,
                            stockItems = items,
                            warrantyClaims = warrantyClaims
                        )
                    },
                    title = "Stock List",
                    subtitle = "Product & quantity note"
                )
            }
            if (showOrderDialog) {
                StockOrderDialog(
                    items = items,
                    onDismiss = { showOrderDialog = false },
                    onShareOrder = { selectedItems ->
                        orderNoteToShare = ReportFormatter.buildOrderStockNote(
                            branchName = branchName,
                            activeDate = activeDate,
                            orderItems = selectedItems
                        )
                        showOrderDialog = false
                    }
                )
            }
            orderNoteToShare?.let { note ->
                ShareReportDialog(
                    reportText = note,
                    onDismiss = { orderNoteToShare = null },
                    onCopied = {
                        orderNoteToShare = null
                        Toast.makeText(context, "Order note copied", Toast.LENGTH_SHORT).show()
                    },
                    title = "Stock Order Note",
                    subtitle = "Selected items ready to share"
                )
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search size or brand (e.g. NS40ZL, Amaron)...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("stock_search_input")
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StockFilter.entries.forEach { f ->
                        FilterChip(
                            selected = filter == f,
                            onClick = { filter = f },
                            label = { Text(f.label) }
                        )
                    }
                }
                if (items.isNotEmpty()) {
                    val isFiltering = query.isNotBlank() || filter != StockFilter.ALL
                    val allExpanded = grouped.isNotEmpty() && grouped.keys.all { it in expandedGroups }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isFiltering) {
                                "Showing matching brands"
                            } else {
                                "Tap product name to view brands • Swipe left to remove"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            modifier = Modifier.weight(1f)
                        )
                        if (!isFiltering && grouped.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    expandedGroups = if (allExpanded) emptySet() else grouped.keys.toSet()
                                },
                                modifier = Modifier.testTag("stock_toggle_expand_all")
                            ) {
                                Text(
                                    text = if (allExpanded) "Collapse all" else "Expand all",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (items.isEmpty()) {
            item {
                EmptyWorkspaceBanner(
                    title = "No stock items yet",
                    description = "Upload your stock list from Excel, Word, or Note, or tap + to add a battery SKU manually.",
                    onPrimaryAction = onOpenImportStock,
                    primaryActionLabel = "Upload Stock File"
                )
            }
        } else {
            val isFiltering = query.isNotBlank() || filter != StockFilter.ALL
            grouped.forEach { (groupName, groupItems) ->
                val groupSum = groupItems.sumOf { it.quantity }
                val isExpanded = isFiltering || groupName in expandedGroups
                item(key = "header_$groupName") {
                    Surface(
                        color = if (isExpanded) MaterialTheme.colorScheme.surfaceContainerLow
                        else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        tonalElevation = if (isExpanded) 1.dp else 0.5.dp,
                        border = BorderStroke(
                            1.dp,
                            if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        expandedGroups = if (groupName in expandedGroups) {
                                            expandedGroups - groupName
                                        } else {
                                            expandedGroups + groupName
                                        }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 10.dp)
                                    .testTag("stock_group_toggle_$groupName")
                            ) {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (isExpanded) "Collapse $groupName" else "Expand $groupName",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = groupName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${groupItems.size} brand${if (groupItems.size == 1) "" else "s"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = "$groupSum units",
                                    containerColor = if (groupSum > 0) MaterialTheme.colorScheme.primaryContainer else ScrapCrimson100,
                                    contentColor = if (groupSum > 0) MaterialTheme.colorScheme.onPrimaryContainer else ScrapCrimson600
                                )
                            }
                            IconButton(
                                onClick = { groupToRename = groupName },
                                modifier = Modifier.testTag("stock_group_rename_$groupName")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Rename $groupName group",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    val targetOrder = (groupItems.maxOfOrNull { it.groupOrder } ?: 0L)
                                    onAddBrandToGroup(groupName, targetOrder)
                                },
                                modifier = Modifier.testTag("stock_group_add_brand_$groupName")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add new brand to $groupName",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
                if (isExpanded) {
                    items(groupItems, key = { it.id }) { item ->
                        val statusColor = when {
                            item.outOfStock -> ScrapCrimson600
                            item.lowStock -> CautionAmber600
                            else -> ChargeEmerald600
                        }
                        val dismissState = rememberSwipeToDismissBoxState()
                        LaunchedEffect(dismissState.currentValue) {
                            if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
                                stockToDelete = item
                                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                            }
                        }

                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = false,
                            enableDismissFromEndToStart = true,
                            backgroundContent = {
                                val isSwiping = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (isSwiping) MaterialTheme.colorScheme.error
                                            else MaterialTheme.colorScheme.errorContainer
                                        )
                                        .padding(horizontal = 20.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Remove",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSwiping) MaterialTheme.colorScheme.onError
                                            else MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove ${item.variantName}",
                                            tint = if (isSwiping) MaterialTheme.colorScheme.onError
                                            else MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .padding(start = 10.dp)
                                .testTag("stock_swipe_${item.id}")
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                tonalElevation = 0.5.dp,
                                border = BorderStroke(
                                    0.5.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onEdit(item) }
                                        .padding(start = 10.dp, end = 10.dp)
                                        .testTag("stock_name_edit_${item.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(statusColor)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f, fill = false),
                                            verticalArrangement = Arrangement.spacedBy(0.dp)
                                        ) {
                                            Text(
                                                text = item.variantName,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (item.displayDetail.isNotBlank()) {
                                                Text(
                                                    text = item.displayDetail,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onEdit(item) },
                                            modifier = Modifier.testTag("stock_edit_${item.id}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.Edit,
                                                contentDescription = "Edit product name and details for ${item.variantName}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    if (item.unitPriceRm != null && item.unitPriceRm > 0.0) {
                                        Surface(
                                            color = ChargeEmerald100,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = ReportFormatter.formatRm(item.unitPriceRm),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = MonoFontFamily,
                                                    fontSize = 11.sp
                                                ),
                                                color = ChargeEmerald600,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "Manual",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                            maxLines = 1
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    val qtyBg = when {
                                        item.outOfStock -> ScrapCrimson100
                                        item.lowStock -> CautionAmber100
                                        else -> MaterialTheme.colorScheme.primaryContainer
                                    }
                                    val qtyFg = when {
                                        item.outOfStock -> ScrapCrimson600
                                        item.lowStock -> CautionAmber600
                                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                    Surface(
                                        color = qtyBg,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.testTag("stock_qty_${item.id}")
                                    ) {
                                        Text(
                                            text = "Qty ${item.quantity}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = MonoFontFamily,
                                                fontSize = 11.sp
                                            ),
                                            color = qtyFg,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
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

    stockToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { stockToDelete = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Remove Product?") },
            text = {
                Text("Remove \"${target.groupName} • ${target.variantName}\" from New Stock? This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(target)
                        stockToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_stock_button")
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { stockToDelete = null },
                    modifier = Modifier.testTag("cancel_delete_stock_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    groupToRename?.let { oldGroup ->
        val existingGroupNames = remember(items) { items.map { it.groupName }.distinct() }
        val groupItemCount = remember(items, oldGroup) { items.count { it.groupName == oldGroup } }
        RenameStockGroupDialog(
            oldGroupName = oldGroup,
            itemCount = groupItemCount,
            existingGroupNames = existingGroupNames,
            onDismiss = { groupToRename = null },
            onSave = { newGroup ->
                onRenameGroup(oldGroup, newGroup)
                groupToRename = null
            }
        )
    }
}

@Composable
private fun RenameStockGroupDialog(
    oldGroupName: String,
    itemCount: Int,
    existingGroupNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var groupText by remember(oldGroupName) { mutableStateOf(oldGroupName) }
    var error by remember { mutableStateOf<String?>(null) }

    val trimmed = groupText.trim()
    val splitPreview = remember(trimmed) {
        StockNameHelper.splitSlashNames(trimmed, maxLength = 50)
    }
    val willMerge = remember(trimmed, existingGroupNames, oldGroupName) {
        splitPreview.size <= 1 &&
            trimmed.isNotEmpty() &&
            trimmed != oldGroupName &&
            existingGroupNames.any { it.equals(trimmed, ignoreCase = true) && it != oldGroupName }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Rename Size / Group") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Applies to $itemCount product${if (itemCount == 1) "" else "s"} in \"$oldGroupName\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = groupText,
                    onValueChange = {
                        groupText = it.take(50)
                        error = null
                    },
                    label = { Text("Size / Group Name (e.g. NS40ZL)") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_group_input")
                )
                if (splitPreview.size > 1) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Auto-split into: ${splitPreview.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                } else if (willMerge) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Will merge into existing group \"$trimmed\".",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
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
                    val clean = groupText.trim()
                    if (clean.isEmpty()) {
                        error = "Group name is required."
                        return@Button
                    }
                    onSave(clean)
                },
                modifier = Modifier.testTag("confirm_rename_group_button")
            ) {
                Text(if (splitPreview.size > 1) "Rename & Split" else "Save")
            }
        }
    )
}

@Composable
private fun MovementsTab(movements: List<StockMovement>) {
    var selectedType by remember { mutableStateOf<MovementType?>(null) }

    val totalIn = remember(movements) {
        movements.filter { it.parsedType == MovementType.STOCK_IN && it.quantityDelta > 0 }.sumOf { it.quantityDelta }
    }
    val totalOut = remember(movements) {
        movements.filter { it.parsedType == MovementType.STOCK_OUT }.sumOf { kotlin.math.abs(it.quantityDelta) }
    }
    val net = remember(movements) { movements.sumOf { it.quantityDelta } }

    val filtered = remember(movements, selectedType) {
        if (selectedType == null) movements else movements.filter { it.parsedType == selectedType }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StockSummaryChip("In", "+$totalIn", ChargeEmerald600, Modifier.weight(1f))
                StockSummaryChip("Out", "-$totalOut", ScrapCrimson600, Modifier.weight(1f))
                StockSummaryChip("Net", if (net > 0) "+$net" else "$net", InfoSlateBlue, Modifier.weight(1f))
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedType == null,
                    onClick = { selectedType = null },
                    label = { Text("All (${movements.size})") }
                )
                listOf(MovementType.STOCK_IN, MovementType.ADJUST).forEach { t ->
                    FilterChip(
                        selected = selectedType == t,
                        onClick = { selectedType = if (selectedType == t) null else t },
                        label = { Text(t.label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (movements.isEmpty()) "No stock movements yet" else "No matching movements",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            if (movements.isEmpty()) "Every Stock In, Hold In Progress, SKU edit, and synced job deduction is logged here." else "Try selecting a different movement filter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { m ->
                val isPositive = m.quantityDelta >= 0 && m.parsedType != MovementType.STOCK_OUT
                val (bg, fg) = when (m.parsedType) {
                    MovementType.STOCK_IN -> ChargeEmerald100 to ChargeEmerald600
                    MovementType.WARRANTY_IN -> CautionAmber100 to CautionAmber600
                    MovementType.STOCK_OUT -> ScrapCrimson100 to ScrapCrimson600
                    MovementType.ADJUST -> CautionAmber100 to CautionAmber600
                }
                val pillText = when {
                    m.parsedType == MovementType.ADJUST && m.quantityDelta == 0L -> "HOLD"
                    m.quantityDelta > 0 -> "+${m.quantityDelta}"
                    else -> m.quantityDelta.toString()
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 0.5.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatusPill(
                            text = pillText,
                            containerColor = bg,
                            contentColor = fg
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${m.groupName} • ${m.variantName}", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = buildString {
                                    append(m.parsedType.label)
                                    append("  •  ")
                                    append(ReportFormatter.formatDisplayDate(m.date))
                                    if (m.supplier.isNotBlank()) append("  •  ${m.supplier}")
                                    if (m.referenceNo.isNotBlank()) append(" (${m.referenceNo})")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                            if (m.note.isNotBlank()) {
                                Text(m.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (isPositive) {
                            Spacer(modifier = Modifier.width(0.dp))
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(78.dp)) }
    }
}

@Composable
private fun SecondHandTab(
    items: List<SecondHandItem>,
    branchName: String,
    activeDate: String,
    onOpenImport: () -> Unit,
    onAdjust: (SecondHandItem, Long) -> Unit,
    onAdjustFloating: (SecondHandItem, Long) -> Unit,
    onEdit: (SecondHandItem) -> Unit
) {
    val context = LocalContext.current
    var showShareDialog by remember { mutableStateOf(false) }
    val totalReady = remember(items) { items.sumOf { it.quantity } }
    val totalFloating = remember(items) { items.sumOf { it.floatingQty } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "sh_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenImport,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("second_hand_upload_button")
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = "Upload 2nd-hand list", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Upload", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showShareDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("second_hand_share_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share 2nd-hand list", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share List", maxLines = 1)
                }
            }
        }
        item(key = "sh_summary") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StockSummaryChip("Ready Stock", "$totalReady", ChargeEmerald600, Modifier.weight(1f))
                    StockSummaryChip("Floating", "$totalFloating", CautionAmber600, Modifier.weight(1f))
                }
                Text(
                    text = "Floating + moves units out of Ready Stock (Floating − returns them).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
        if (items.isEmpty()) {
            item(key = "sh_empty") {
                EmptyWorkspaceBanner(
                    title = "No second-hand stock yet",
                    description = "Tap + below to add sizes, or tap Upload to import a list."
                )
            }
        } else {
            items(items, key = { it.id }) { item ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 0.5.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 10.dp, end = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(item.sizeCode, style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (item.detailText.isNotBlank()) {
                                        Text(item.detailText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (item.floatingNote.isNotBlank() || item.floatingQty > 0) {
                                        StatusPill(
                                            text = item.floatingNote.ifBlank { "${item.floatingQty} Floating" },
                                            containerColor = CautionAmber100,
                                            contentColor = CautionAmber600
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = { onEdit(item) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit ${item.sizeCode}", modifier = Modifier.size(18.dp))
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "Ready Stock",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = ChargeEmerald600
                                )
                                QtyStepper(
                                    value = item.quantity,
                                    onDecrement = { onAdjust(item, -1L) },
                                    onIncrement = { onAdjust(item, 1L) },
                                    decrementTag = "sh_ready_dec_${item.sizeCode}",
                                    incrementTag = "sh_ready_inc_${item.sizeCode}"
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "Floating",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = CautionAmber600
                                )
                                QtyStepper(
                                    value = item.floatingQty,
                                    onDecrement = { onAdjustFloating(item, -1L) },
                                    onIncrement = { onAdjustFloating(item, 1L) },
                                    incrementEnabled = item.quantity > 0L,
                                    decrementTag = "sh_float_dec_${item.sizeCode}",
                                    incrementTag = "sh_float_inc_${item.sizeCode}"
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(78.dp)) }
    }

    if (showShareDialog) {
        val noteText = remember(branchName, activeDate, items) {
            ReportFormatter.buildSecondHandListNote(branchName, activeDate, items)
        }
        ShareReportDialog(
            reportText = noteText,
            onDismiss = { showShareDialog = false },
            onCopied = {
                showShareDialog = false
                Toast.makeText(context, "2nd-hand list copied", Toast.LENGTH_SHORT).show()
            },
            onExportExcel = {
                ExcelExportHelper.shareSecondHandReportCsv(
                    context = context,
                    branchName = branchName,
                    activeDate = activeDate,
                    items = items
                )
            },
            title = "2nd-Hand Battery List",
            subtitle = "Ready & floating units"
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScrapTab(
    items: List<ScrapItem>,
    monthLabel: String,
    branchName: String,
    branchId: String,
    activeDate: String,
    onOpenImport: () -> Unit,
    onAdjust: (ScrapItem, Long) -> Unit,
    onEdit: (ScrapItem) -> Unit,
    onClearScrap: (List<ScrapItem>, String) -> Unit
) {
    val context = LocalContext.current
    var showShareDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var clearToDelete by remember { mutableStateOf<ScrapClearRecord?>(null) }
    var txFilter by remember { mutableStateOf<BuyTransactionType?>(null) }
    var txToDelete by remember { mutableStateOf<BuyTransactionRecord?>(null) }
    val txVersion by BuyTransactionStore.version.collectAsStateWithLifecycle()
    val allTx = remember(txVersion, branchId) { BuyTransactionStore.getForBranch(context, branchId) }
    val clearVersion by ScrapClearStore.version.collectAsStateWithLifecycle()
    val clearHistory = remember(clearVersion, branchId) { ScrapClearStore.getForBranch(context, branchId) }
    val latestClear = clearHistory.firstOrNull()
    val activeMonth = remember(activeDate) { activeDate.take(7) }
    val monthTx = remember(allTx, activeMonth) { allTx.filter { it.date.startsWith(activeMonth) } }
    val monthScrapBuyRm = remember(monthTx) { monthTx.filter { it.type == BuyTransactionType.BUY_SCRAP }.sumOf { it.amountRm } }
    val monthRefundRm = remember(monthTx) { monthTx.filter { it.type == BuyTransactionType.REFUND }.sumOf { it.amountRm } }
    val monthExpenseRm = remember(monthTx) { monthTx.filter { it.type == BuyTransactionType.EXPENSE }.sumOf { it.amountRm } }
    val filteredTx = remember(monthTx, txFilter) {
        if (txFilter == null) monthTx else monthTx.filter { it.type == txFilter }
    }
    val totalScrap = remember(items) { items.sumOf { it.quantity }.coerceAtLeast(0L) }
    val maxQty = remember(items) { items.maxOfOrNull { it.quantity }?.coerceAtLeast(1L) ?: 1L }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "scrap_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenImport,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("scrap_upload_button")
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = "Upload scrap list", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Upload", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showShareDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("scrap_share_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share scrap list", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share List", maxLines = 1)
                }
            }
        }
        item(key = "scrap_banner") {
            Surface(
                color = ScrapCrimson100,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SCRAP REPORT", style = MaterialTheme.typography.labelSmall, color = ScrapCrimson600)
                            Text(monthLabel, style = MaterialTheme.typography.titleMedium, color = ScrapCrimson600)
                            if (latestClear != null) {
                                Text(
                                    text = "Last Cleared: ${ReportFormatter.formatDisplayDate(latestClear.date)}" +
                                        if (latestClear.totalUnits > 0L) " (${latestClear.totalUnits} units)" else "",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = ScrapCrimson600.copy(alpha = 0.85f)
                                )
                            }
                        }
                        Text(
                            text = "$totalScrap units",
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily),
                            color = ScrapCrimson600
                        )
                    }
                    Button(
                        onClick = { showClearDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ScrapCrimson600,
                            contentColor = androidx.compose.ui.graphics.Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_scrap_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear scrap",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear Scrap", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (items.isEmpty()) {
            item(key = "scrap_empty") {
                EmptyWorkspaceBanner(
                    title = "No scrap entries yet",
                    description = "Tap + below to add categories, or tap Upload to import a list."
                )
            }
        } else {
            items(items, key = { it.id }) { item ->
                val ratio = item.quantity.toFloat() / maxQty.toFloat()
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 0.5.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 10.dp, end = 6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = item.categoryName,
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onEdit(item) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit ${item.categoryName}", modifier = Modifier.size(18.dp))
                            }
                            QtyStepper(
                                value = item.quantity,
                                onDecrement = { onAdjust(item, -1L) },
                                onIncrement = { onAdjust(item, 1L) }
                            )
                        }
                        if (item.quantity > 0) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 8.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio.coerceIn(0.03f, 1f))
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(ScrapCrimson600)
                                )
                            }
                        }
                    }
                }
            }
        }
        if (clearHistory.isNotEmpty()) {
            item(key = "scrap_clear_history_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "Scrap Clear Dates",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
            items(clearHistory, key = { "clear_${it.id}" }) { rec ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ScrapCrimson600.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = ScrapCrimson600,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = ReportFormatter.formatDisplayDate(rec.date),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                StatusPill(
                                    text = "${rec.totalUnits} units",
                                    containerColor = ScrapCrimson100,
                                    contentColor = ScrapCrimson600
                                )
                            }
                            val sub = listOfNotNull(
                                rec.breakdown.takeIf { it.isNotBlank() },
                                rec.note.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            if (sub.isNotBlank()) {
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = { clearToDelete = rec },
                            modifier = Modifier.testTag("scrap_clear_delete_${rec.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete scrap clear record",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
        item(key = "buy_refund_history_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Buy, Refund & Expense History (${ReportFormatter.isoDateToMonthLabel(activeDate)})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = CautionAmber100.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Scrap Buy", style = MaterialTheme.typography.labelSmall, color = CautionAmber600)
                            Text(
                                ReportFormatter.formatRm(monthScrapBuyRm),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                color = CautionAmber600,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        color = ScrapCrimson100.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Refund", style = MaterialTheme.typography.labelSmall, color = ScrapCrimson600)
                            Text(
                                ReportFormatter.formatRm(monthRefundRm),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                color = ScrapCrimson600,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        color = InfoSlateBlue100.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Expense", style = MaterialTheme.typography.labelSmall, color = InfoSlateBlue)
                            Text(
                                ReportFormatter.formatRm(monthExpenseRm),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                color = InfoSlateBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = txFilter == null,
                        onClick = { txFilter = null },
                        label = { Text("All (${monthTx.size})") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                    FilterChip(
                        selected = txFilter == BuyTransactionType.BUY_SCRAP,
                        onClick = { txFilter = BuyTransactionType.BUY_SCRAP },
                        label = { Text("Scrap") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                    FilterChip(
                        selected = txFilter == BuyTransactionType.REFUND,
                        onClick = { txFilter = BuyTransactionType.REFUND },
                        label = { Text("Refund") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                    FilterChip(
                        selected = txFilter == BuyTransactionType.EXPENSE,
                        onClick = { txFilter = BuyTransactionType.EXPENSE },
                        label = { Text("Expense") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }
        }
        if (filteredTx.isEmpty()) {
            item(key = "buy_refund_empty") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No Buy Scrap, Refund, or Expense entries logged this month.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(filteredTx, key = { "tx_${it.id}" }) { tx ->
                val (badgeBg, badgeFg) = when (tx.type) {
                    BuyTransactionType.BUY_SCRAP -> CautionAmber100 to CautionAmber600
                    BuyTransactionType.REFUND -> ScrapCrimson100 to ScrapCrimson600
                    BuyTransactionType.EXPENSE -> InfoSlateBlue100 to InfoSlateBlue
                }
                val itemHeadline = if (tx.type == BuyTransactionType.EXPENSE) tx.itemLabel else "${tx.itemLabel} × ${tx.quantity}"
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusPill(
                                    text = tx.type.label,
                                    containerColor = badgeBg,
                                    contentColor = badgeFg
                                )
                                Text(
                                    text = itemHeadline,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            val meta = buildList {
                                add(ReportFormatter.formatDisplayDate(tx.date))
                                if (tx.destinationLabel.isNotBlank() && tx.type != BuyTransactionType.EXPENSE) add(tx.destinationLabel)
                                if (tx.warrantyMonths > 0) {
                                    add(
                                        if (tx.warrantyMonths == 1) "Warranty: 1m (2nd-Hand)"
                                        else "Warranty: ${tx.warrantyMonths}m"
                                    )
                                }
                                if (tx.customerPlate.isNotBlank()) add(tx.customerPlate)
                                if (tx.deductedRiderName.isNotBlank()) {
                                    val jobPart = if (tx.deductedJobs > 0L) " (-${tx.deductedJobs} job)" else ""
                                    add("Deduct: ${tx.deductedRiderName}$jobPart")
                                }
                                if (tx.note.isNotBlank()) add(tx.note)
                            }.joinToString(" • ")
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (tx.amountRm > 0.0) ReportFormatter.formatRm(tx.amountRm) else "—",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                color = badgeFg
                            )
                            IconButton(
                                onClick = { txToDelete = tx },
                                modifier = Modifier.testTag("tx_delete_${tx.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete history entry",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(78.dp)) }
    }

    txToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { txToDelete = null },
            shape = RoundedCornerShape(20.dp),
            title = { Text("Remove History Entry?") },
            text = { Text("Delete this ${target.type.label} log for ${target.itemLabel}? (Does not reverse stock or rider totals already updated.)") },
            dismissButton = { TextButton(onClick = { txToDelete = null }) { Text("Cancel") } },
            confirmButton = {
                TextButton(onClick = {
                    BuyTransactionStore.delete(context, target.id)
                    txToDelete = null
                }) { Text("Delete") }
            }
        )
    }

    if (showClearDialog) {
        var selectedClearDate by remember(activeDate) { mutableStateOf(activeDate) }
        var showDatePicker by remember { mutableStateOf(false) }
        var clearNote by remember { mutableStateOf("") }
        val nonZeroItems = remember(items) { items.filter { it.quantity > 0L } }
        val breakdownText = remember(nonZeroItems) {
            nonZeroItems.sortedBy { it.groupOrder }.joinToString(", ") { "${it.categoryName}: ${it.quantity}" }
        }

        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            shape = RoundedCornerShape(22.dp),
            title = { Text("Clear Scrap") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (totalScrap > 0L) {
                            "Clear $totalScrap scrap unit(s) across ${nonZeroItems.size} categor${if (nonZeroItems.size == 1) "y" else "ies"} to 0? Category names remain intact."
                        } else {
                            "Current scrap total is 0. Confirm to save the clear scrap date record."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (breakdownText.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = breakdownText,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_scrap_date_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Date: ${ReportFormatter.formatDisplayDate(selectedClearDate)}",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    OutlinedTextField(
                        value = clearNote,
                        onValueChange = { clearNote = it },
                        label = { Text("Note (optional, e.g. Collector / RM)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_scrap_note_input")
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ScrapCrimson600),
                    onClick = {
                        val displayDate = ReportFormatter.formatDisplayDate(selectedClearDate)
                        ScrapClearStore.add(
                            context,
                            ScrapClearRecord(
                                branchId = branchId,
                                date = selectedClearDate,
                                totalUnits = totalScrap,
                                breakdown = breakdownText,
                                note = clearNote.trim()
                            )
                        )
                        onClearScrap(items, displayDate)
                        showClearDialog = false
                    },
                    modifier = Modifier.testTag("confirm_clear_scrap_button")
                ) {
                    Text("Clear Scrap")
                }
            }
        )

        if (showDatePicker) {
            val initialMillis = remember(selectedClearDate) {
                ReportFormatter.isoDateToEpochMillis(selectedClearDate) ?: System.currentTimeMillis()
            }
            val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            datePickerState.selectedDateMillis?.let { millis ->
                                selectedClearDate = ReportFormatter.epochMillisToIsoDate(millis)
                            }
                            showDatePicker = false
                        }
                    ) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }
    }

    clearToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { clearToDelete = null },
            shape = RoundedCornerShape(20.dp),
            title = { Text("Remove Clear Date?") },
            text = { Text("Delete the clear scrap record for ${ReportFormatter.formatDisplayDate(target.date)} (${target.totalUnits} units)?") },
            dismissButton = { TextButton(onClick = { clearToDelete = null }) { Text("Cancel") } },
            confirmButton = {
                TextButton(onClick = {
                    ScrapClearStore.delete(context, target.id)
                    clearToDelete = null
                }) { Text("Delete") }
            }
        )
    }

    if (showShareDialog) {
        val noteText = remember(branchName, monthLabel, activeDate, items, latestClear) {
            ReportFormatter.buildScrapListNote(
                branchName = branchName,
                monthLabel = monthLabel,
                activeDate = activeDate,
                items = items,
                lastScrapClearDate = latestClear?.date.orEmpty(),
                lastScrapClearUnits = latestClear?.totalUnits ?: 0L
            )
        }
        ShareReportDialog(
            reportText = noteText,
            onDismiss = { showShareDialog = false },
            onCopied = {
                showShareDialog = false
                Toast.makeText(context, "Scrap list copied", Toast.LENGTH_SHORT).show()
            },
            onExportExcel = {
                ExcelExportHelper.shareScrapReportCsv(
                    context = context,
                    branchName = branchName,
                    activeDate = activeDate,
                    items = items,
                    clearHistory = clearHistory
                )
            },
            title = "Scrap Battery List",
            subtitle = monthLabel.ifBlank { "Scrap categories" }
        )
    }
}

@Composable
private fun StockSummaryChip(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StockOrderDialog(
    items: List<StockItem>,
    onDismiss: () -> Unit,
    onShareOrder: (List<Pair<StockItem, Long>>) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var expandedGroups by remember { mutableStateOf<Set<String>>(emptySet()) }
    val selectedOrderQty = remember { mutableStateMapOf<String, Long>() }

    val filtered = remember(items, searchQuery) {
        val q = searchQuery.trim().lowercase()
        items
            .filter { item ->
                q.isEmpty() ||
                    item.groupName.lowercase().contains(q) ||
                    item.variantName.lowercase().contains(q)
            }
            .sortedWith(compareBy<StockItem> { it.groupOrder }.thenBy { it.variantName })
    }
    val grouped = remember(filtered) {
        filtered.groupBy { it.groupName.ifBlank { "OTHER" } }
    }
    val selectedEntries = items.mapNotNull { item ->
        val qty = selectedOrderQty[item.id] ?: 0L
        if (qty > 0L) item to qty else null
    }
    val totalOrderUnits = selectedEntries.sumOf { it.second }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Order Stock",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${selectedEntries.size} item(s) • $totalOrderUnits unit(s) selected",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close order dialog")
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search product size or brand...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stock_order_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            val lowItems = items.filter { it.outOfStock || it.lowStock }
                            lowItems.forEach { item ->
                                if ((selectedOrderQty[item.id] ?: 0L) <= 0L) {
                                    selectedOrderQty[item.id] = (3L - item.quantity).coerceAtLeast(1L)
                                }
                            }
                            expandedGroups = expandedGroups + lowItems.map { it.groupName.ifBlank { "OTHER" } }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stock_order_select_low_button")
                    ) {
                        Text("Select Low & Out (0)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (selectedEntries.isNotEmpty()) {
                        TextButton(
                            onClick = { selectedOrderQty.clear() },
                            modifier = Modifier.testTag("stock_order_clear_button")
                        ) {
                            Text("Clear")
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 180.dp, max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    grouped.forEach { (groupName, groupItems) ->
                        val isSearching = searchQuery.isNotBlank()
                        val isExpanded = isSearching || groupName in expandedGroups
                        val groupSelectedCount = groupItems.count { (selectedOrderQty[it.id] ?: 0L) > 0L }
                        item(key = "order_hdr_$groupName") {
                            Surface(
                                color = if (groupSelectedCount > 0) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        expandedGroups = if (groupName in expandedGroups) {
                                            expandedGroups - groupName
                                        } else {
                                            expandedGroups + groupName
                                        }
                                    }
                                    .testTag("stock_order_group_$groupName")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = groupName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append("${groupItems.size} brand(s)")
                                                if (groupSelectedCount > 0) {
                                                    append(" • $groupSelectedCount selected")
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (isExpanded) "Collapse $groupName" else "Expand $groupName"
                                    )
                                }
                            }
                        }
                        if (isExpanded) {
                            items(groupItems, key = { "order_item_${it.id}" }) { item ->
                                val orderQty = selectedOrderQty[item.id] ?: 0L
                                val checked = orderQty > 0L
                                Surface(
                                    color = if (checked) {
                                        ChargeEmerald100.copy(alpha = 0.35f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (checked) ChargeEmerald600.copy(alpha = 0.5f)
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { isChecked ->
                                                if (isChecked) {
                                                    selectedOrderQty[item.id] = 1L
                                                } else {
                                                    selectedOrderQty.remove(item.id)
                                                }
                                            },
                                            modifier = Modifier.testTag("stock_order_check_${item.id}")
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.variantName,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Stock left: ${item.quantity}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = when {
                                                    item.outOfStock -> ScrapCrimson600
                                                    item.lowStock -> CautionAmber600
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                        if (checked) {
                                            QtyStepper(
                                                value = orderQty,
                                                onDecrement = {
                                                    val next = orderQty - 1L
                                                    if (next <= 0L) selectedOrderQty.remove(item.id)
                                                    else selectedOrderQty[item.id] = next
                                                },
                                                onIncrement = {
                                                    selectedOrderQty[item.id] = orderQty + 1L
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        enabled = selectedEntries.isNotEmpty(),
                        onClick = { onShareOrder(selectedEntries) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("stock_order_share_note_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share order note",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share Order Note")
                    }
                }
            }
        }
    }
}
