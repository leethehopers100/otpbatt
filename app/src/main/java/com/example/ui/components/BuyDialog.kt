package com.example.ui.components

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Replay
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PaymentMethod
import com.example.data.ReportFormatter
import com.example.data.RiderProfile
import com.example.data.ScrapItem
import com.example.data.StockItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

enum class BuyDialogMode(val label: String) {
    BUY_SCRAP("Scrap"),
    REFUND("Refund"),
    EXPENSE("Expense")
}

enum class RefundDestination(val label: String, val helper: String) {
    RETURN_TO_STOCK("Return Stock", "Adds qty back to the selected battery SKU"),
    ADD_TO_SCRAP("Add to Scrap", "Adds returned battery into Scrap list"),
    WARRANTY_RETURN("Warranty", "Adds qty into the selected SKU warranty count")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuyDialog(
    initialDate: String,
    branchName: String,
    stockItems: List<StockItem>,
    scrapItems: List<ScrapItem>,
    riderProfiles: List<RiderProfile> = emptyList(),
    onDismiss: () -> Unit,
    onSaveScrapBuy: (
        categoryName: String,
        quantity: Long,
        amountRm: Double,
        paymentMethod: String,
        date: String,
        customerName: String,
        customerPlate: String,
        customerPhone: String,
        note: String,
        deductRider: RiderProfile?,
        warrantyMonths: Int
    ) -> Unit,
    onSaveRefund: (
        destination: RefundDestination,
        stockItem: StockItem?,
        scrapCategory: String,
        quantity: Long,
        refundAmountRm: Double,
        paymentMethod: String,
        date: String,
        customerName: String,
        customerPlate: String,
        customerPhone: String,
        note: String,
        deductRider: RiderProfile?,
        deductRiderJobQty: Boolean,
        warrantyMonths: Int
    ) -> Unit,
    onSaveExpense: (
        category: String,
        description: String,
        amountRm: Double,
        paymentMethod: String,
        date: String,
        deductRider: RiderProfile?
    ) -> Unit = { _, _, _, _, _, _ -> }
) {
    var mode by remember { mutableStateOf(BuyDialogMode.BUY_SCRAP) }
    var dateText by remember { mutableStateOf(initialDate.ifBlank { LocalDate.now().toString() }) }
    var showDatePicker by remember { mutableStateOf(false) }

    var scrapCategory by remember { mutableStateOf("") }
    var expenseCategory by remember { mutableStateOf("Topup") }
    var quantity by remember { mutableLongStateOf(1L) }
    var amountText by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH.name) }
    var customerName by remember { mutableStateOf("") }
    var customerPlate by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    var refundDestination by remember { mutableStateOf(RefundDestination.RETURN_TO_STOCK) }
    var selectedStock by remember { mutableStateOf<StockItem?>(null) }
    var showStockDropdown by remember { mutableStateOf(false) }
    var deductFromRider by remember { mutableStateOf(false) }
    var selectedRider by remember { mutableStateOf<RiderProfile?>(null) }
    var deductRiderJobQty by remember { mutableStateOf(false) }
    var warrantyMonths by remember { mutableIntStateOf(0) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val scrapSuggestions = remember(scrapItems) {
        val list = mutableListOf<Pair<String, Long?>>()
        scrapItems.sortedBy { it.groupOrder }.forEach { s ->
            val clean = s.categoryName.trim().uppercase()
            if (clean.isNotEmpty() && list.none { it.first.equals(clean, ignoreCase = true) }) {
                list.add(clean to s.quantity)
            }
        }
        listOf("NS40", "NS60", "NS70", "DIN55", "DIN66", "N70", "EFB", "AGM").forEach { std ->
            if (list.none { it.first.equals(std, ignoreCase = true) }) {
                list.add(std to null)
            }
        }
        list
    }

    val sortedStock = remember(stockItems) {
        stockItems.sortedWith(compareBy({ it.groupOrder }, { it.groupName }, { it.variantName }))
    }

    val paymentOptions = remember(mode) {
        if (mode == BuyDialogMode.BUY_SCRAP || mode == BuyDialogMode.EXPENSE) {
            listOf(PaymentMethod.CASH, PaymentMethod.QR, PaymentMethod.BANK)
        } else {
            PaymentMethod.entries
        }
    }

    val isScrapInputVisible = mode == BuyDialogMode.BUY_SCRAP ||
        (mode == BuyDialogMode.REFUND && refundDestination == RefundDestination.ADD_TO_SCRAP)
    val isStockPickerVisible = mode == BuyDialogMode.REFUND &&
        (refundDestination == RefundDestination.RETURN_TO_STOCK || refundDestination == RefundDestination.WARRANTY_RETURN)

    val canSubmit = when (mode) {
        BuyDialogMode.BUY_SCRAP -> scrapCategory.trim().isNotEmpty()
        BuyDialogMode.EXPENSE -> expenseCategory.trim().isNotEmpty() &&
            (amountText.toDoubleOrNull() ?: 0.0) > 0.0
        BuyDialogMode.REFUND -> when (refundDestination) {
            RefundDestination.ADD_TO_SCRAP -> scrapCategory.trim().isNotEmpty()
            RefundDestination.RETURN_TO_STOCK,
            RefundDestination.WARRANTY_RETURN -> selectedStock != null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = when (mode) {
                        BuyDialogMode.BUY_SCRAP -> Icons.Rounded.Recycling
                        BuyDialogMode.REFUND -> Icons.Rounded.Replay
                        BuyDialogMode.EXPENSE -> Icons.Rounded.ReceiptLong
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = when (mode) {
                            BuyDialogMode.BUY_SCRAP -> "Buy Scrap / Trade-In"
                            BuyDialogMode.REFUND -> "Customer Refund"
                            BuyDialogMode.EXPENSE -> "Shop Expense"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = branchName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    BuyDialogMode.entries.forEachIndexed { idx, entry ->
                        SegmentedButton(
                            selected = mode == entry,
                            onClick = {
                                mode = entry
                                validationError = null
                                if ((entry == BuyDialogMode.BUY_SCRAP || entry == BuyDialogMode.EXPENSE) &&
                                    PaymentMethod.fromRaw(paymentMethod) !in listOf(
                                        PaymentMethod.CASH,
                                        PaymentMethod.QR,
                                        PaymentMethod.BANK
                                    )
                                ) {
                                    paymentMethod = PaymentMethod.CASH.name
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = BuyDialogMode.entries.size),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("buy_mode_${entry.name.lowercase()}")
                        ) {
                            Text(
                                text = entry.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Date picker row
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("buy_date_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Date: ${ReportFormatter.formatDisplayDate(dateText)}")
                }

                if (mode == BuyDialogMode.BUY_SCRAP) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Adds directly into your branch Scrap list without affecting battery sales or rider job counts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else if (mode == BuyDialogMode.EXPENSE) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Records shop spending (topup, supplies, fuel, etc.) and deducts from Daily Cashflow without touching stock or job counts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = expenseCategory,
                            onValueChange = {
                                expenseCategory = it.take(40)
                                validationError = null
                            },
                            label = { Text("Expense Category *") },
                            placeholder = { Text("e.g. Topup, Supplies, Petrol") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("buy_expense_category_input")
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Topup", "Supplies", "Petrol", "Food", "Utility", "Tools", "Other").forEach { cat ->
                                FilterChip(
                                    selected = expenseCategory.equals(cat, ignoreCase = true),
                                    onClick = {
                                        expenseCategory = cat
                                        validationError = null
                                    },
                                    label = { Text(cat) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Returned Battery Action",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RefundDestination.entries.forEach { dest ->
                                FilterChip(
                                    selected = refundDestination == dest,
                                    onClick = {
                                        refundDestination = dest
                                        validationError = null
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("refund_dest_${dest.name.lowercase()}")
                                )
                            }
                        }
                        Text(
                            text = refundDestination.helper,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isStockPickerVisible) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showStockDropdown = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("refund_stock_picker"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            val label = selectedStock?.let {
                                "${it.groupName} ${it.variantName} (Qty: ${it.quantity})"
                            } ?: "Select Battery SKU *"
                            Text(
                                text = label,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = showStockDropdown,
                            onDismissRequest = { showStockDropdown = false },
                            modifier = Modifier
                                .fillMaxWidth(0.78f)
                                .heightIn(max = 280.dp)
                        ) {
                            if (sortedStock.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("No stock SKUs available") },
                                    onClick = { showStockDropdown = false }
                                )
                            } else {
                                sortedStock.forEach { sku ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = "${sku.groupName} ${sku.variantName}".trim(),
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                                )
                                                Text(
                                                    text = "Stock: ${sku.quantity} • Warranty: ${sku.warrantyQty}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        onClick = {
                                            selectedStock = sku
                                            validationError = null
                                            showStockDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (isScrapInputVisible) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = scrapCategory,
                            onValueChange = {
                                scrapCategory = it.uppercase().take(40)
                                validationError = null
                            },
                            label = { Text("Scrap Category / Size *") },
                            placeholder = { Text("e.g. NS40, NS60, DIN55") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("buy_scrap_category_input")
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            scrapSuggestions.forEach { (name, curQty) ->
                                val chipLabel = if (curQty != null) "$name ($curQty)" else name
                                FilterChip(
                                    selected = scrapCategory.equals(name, ignoreCase = true),
                                    onClick = {
                                        scrapCategory = name
                                        validationError = null
                                    },
                                    label = { Text(chipLabel) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }
                }

                // Quantity Stepper (hidden for Expense mode)
                if (mode != BuyDialogMode.EXPENSE) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Quantity",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = { if (quantity > 1L) quantity-- },
                                    enabled = quantity > 1L,
                                    modifier = Modifier.testTag("buy_qty_minus")
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                                }
                                Text(
                                    text = "$quantity",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                )
                                IconButton(
                                    onClick = { if (quantity < 99L) quantity++ },
                                    modifier = Modifier.testTag("buy_qty_plus")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                                }
                            }
                        }
                    }
                }

                // Amount paid / refunded + payment method
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        if (raw.isEmpty() || raw.matches(Regex("^\\d{0,6}(\\.\\d{0,2})?$"))) {
                            amountText = raw
                        }
                    },
                    label = {
                        Text(
                            when (mode) {
                                BuyDialogMode.BUY_SCRAP -> "Amount Paid to Customer (RM)"
                                BuyDialogMode.REFUND -> "Refund Amount (RM)"
                                BuyDialogMode.EXPENSE -> "Amount Spent (RM) *"
                            }
                        )
                    },
                    placeholder = { Text("0.00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("buy_amount_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (mode == BuyDialogMode.REFUND) "Refund Method" else "Payment Method",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        paymentOptions.forEach { method ->
                            FilterChip(
                                selected = paymentMethod == method.name,
                                onClick = { paymentMethod = method.name },
                                label = { Text(method.label) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }

                if (mode != BuyDialogMode.EXPENSE) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Warranty (Months)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                0 to "None",
                                1 to "1 Month (2nd-Hand)",
                                6 to "6 Months",
                                12 to "12 Months",
                                18 to "18 Months"
                            ).forEach { (months, label) ->
                                FilterChip(
                                    selected = warrantyMonths == months,
                                    onClick = { warrantyMonths = months },
                                    label = { Text(label) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("buy_warranty_${months}m_chip")
                                )
                            }
                        }
                        if (warrantyMonths > 0) {
                            val expiryText = remember(dateText, warrantyMonths) {
                                runCatching {
                                    LocalDate.parse(dateText)
                                        .plusMonths(warrantyMonths.toLong())
                                        .toString()
                                }.getOrNull()?.let { ReportFormatter.formatDisplayDate(it) }
                            }
                            if (expiryText != null) {
                                Text(
                                    text = if (warrantyMonths == 1) {
                                        "2nd-hand warranty • Valid until: $expiryText"
                                    } else {
                                        "Valid until: $expiryText"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                if (riderProfiles.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Surface(
                        color = if (deductFromRider) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (deductFromRider) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Deduct from Rider Sale",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "Subtracts RM amount from rider's daily sales (never adds).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = deductFromRider,
                                    onCheckedChange = { checked ->
                                        deductFromRider = checked
                                        if (checked && selectedRider == null) {
                                            selectedRider = riderProfiles.firstOrNull { it.isWorking }
                                                ?: riderProfiles.firstOrNull()
                                        }
                                        if (!checked) {
                                            deductRiderJobQty = false
                                        }
                                        validationError = null
                                    },
                                    modifier = Modifier.testTag("buy_deduct_rider_switch")
                                )
                            }

                            if (deductFromRider) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    riderProfiles.sortedBy { it.name }.forEach { profile ->
                                        FilterChip(
                                            selected = selectedRider?.id == profile.id &&
                                                selectedRider?.name.equals(profile.name, ignoreCase = true),
                                            onClick = {
                                                selectedRider = profile
                                                validationError = null
                                            },
                                            label = { Text(profile.name) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        )
                                    }
                                }
                                if (mode == BuyDialogMode.REFUND) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Also Deduct $quantity Job${if (quantity == 1L) "" else "s"}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                            Text(
                                                text = "Reduces rider's daily & monthly battery jobs by $quantity.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = deductRiderJobQty,
                                            onCheckedChange = { deductRiderJobQty = it },
                                            modifier = Modifier.testTag("refund_deduct_rider_job_switch")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (mode != BuyDialogMode.EXPENSE) {
                    Text(
                        text = "Customer Details (Optional)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it.take(60) },
                            label = { Text("Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customerPlate,
                            onValueChange = { customerPlate = it.uppercase().take(20) },
                            label = { Text("Plate") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it.take(30) },
                        label = { Text("Customer Phone") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(160) },
                    label = {
                        Text(
                            when (mode) {
                                BuyDialogMode.BUY_SCRAP -> "Note (optional)"
                                BuyDialogMode.REFUND -> "Refund Reason / Note"
                                BuyDialogMode.EXPENSE -> "Item / Description (optional)"
                            }
                        )
                    },
                    placeholder = {
                        Text(
                            when (mode) {
                                BuyDialogMode.BUY_SCRAP -> "e.g. Walk-in scrap sale"
                                BuyDialogMode.REFUND -> "e.g. Wrong size, changed mind, faulty"
                                BuyDialogMode.EXPENSE -> "e.g. Maxis topup, cable tie, drinking water"
                            }
                        )
                    },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                validationError?.let { err ->
                    Text(
                        text = err,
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
                    if (!canSubmit) {
                        validationError = when (mode) {
                            BuyDialogMode.EXPENSE -> "Please enter an expense category and amount > RM 0."
                            BuyDialogMode.BUY_SCRAP -> "Please enter or select a scrap category."
                            BuyDialogMode.REFUND -> if (refundDestination == RefundDestination.ADD_TO_SCRAP) {
                                "Please enter or select a scrap category."
                            } else {
                                "Please select a battery SKU."
                            }
                        }
                        return@Button
                    }
                    val amt = amountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val riderToDeduct = if (deductFromRider) selectedRider else null
                    if (deductFromRider && riderToDeduct == null) {
                        validationError = "Please select a rider to deduct sales from."
                        return@Button
                    }
                    when (mode) {
                        BuyDialogMode.BUY_SCRAP -> onSaveScrapBuy(
                            scrapCategory.trim().uppercase(),
                            quantity,
                            amt,
                            paymentMethod,
                            dateText,
                            customerName.trim(),
                            customerPlate.trim().uppercase(),
                            customerPhone.trim(),
                            note.trim(),
                            riderToDeduct,
                            warrantyMonths
                        )
                        BuyDialogMode.REFUND -> onSaveRefund(
                            refundDestination,
                            selectedStock,
                            scrapCategory.trim().uppercase(),
                            quantity,
                            amt,
                            paymentMethod,
                            dateText,
                            customerName.trim(),
                            customerPlate.trim().uppercase(),
                            customerPhone.trim(),
                            note.trim(),
                            riderToDeduct,
                            deductFromRider && deductRiderJobQty,
                            warrantyMonths
                        )
                        BuyDialogMode.EXPENSE -> onSaveExpense(
                            expenseCategory.trim(),
                            note.trim(),
                            amt,
                            paymentMethod,
                            dateText,
                            riderToDeduct
                        )
                    }
                },
                enabled = canSubmit,
                modifier = Modifier.testTag("buy_save_button")
            ) {
                Text(
                    when (mode) {
                        BuyDialogMode.BUY_SCRAP -> "Save to Scrap"
                        BuyDialogMode.REFUND -> "Save Refund"
                        BuyDialogMode.EXPENSE -> "Save Expense"
                    }
                )
            }
        }
    )

    if (showDatePicker) {
        val initialMillis = remember(dateText) {
            runCatching {
                LocalDate.parse(dateText).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            }.getOrElse { System.currentTimeMillis() }
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { ms ->
                        dateText = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
