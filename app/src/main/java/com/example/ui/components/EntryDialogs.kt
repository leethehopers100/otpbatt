package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BangiSeedData
import com.example.data.BranchSettings
import com.example.data.DailyJob
import com.example.data.JobType
import com.example.data.MovementType
import com.example.data.PaymentMethod
import com.example.data.ReportFormatter
import com.example.data.RiderCumulativeSummary
import com.example.data.RiderDailySales
import com.example.data.RiderProfile
import com.example.data.ScrapItem
import com.example.data.SecondHandItem
import com.example.data.StockItem
import com.example.data.StockNameHelper
import com.example.util.SmartScanHelper
import kotlinx.coroutines.launch
import com.example.data.WarrantyClaim
import com.example.data.WarrantyClaimStatus
import com.example.data.WarrantyClaimType
import java.time.LocalDate
import com.example.ui.theme.CautionAmber100
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.ChargeEmerald100
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.InfoSlateBlue
import com.example.ui.theme.InfoSlateBlue100
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ScrapCrimson100
import com.example.ui.theme.ScrapCrimson600

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobEntryDialog(
    existing: DailyJob?,
    isOtherMode: Boolean = false,
    initialServiceType: JobType = JobType.TROUBLESHOOT,
    defaultDate: String,
    stockItems: List<StockItem>,
    secondHandItems: List<SecondHandItem> = emptyList(),
    scrapItems: List<ScrapItem> = emptyList(),
    riderProfiles: List<RiderProfile>,
    fallbackRiderNames: List<String>,
    workingRiders: List<RiderProfile> = riderProfiles.filter { it.isWorking },
    supplierSuggestions: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onDeductSecondHand: (SecondHandItem, Long) -> Unit = { _, _ -> },
    onAutoCreateWarrantyClaim: (WarrantyClaim) -> Unit = {},
    onSave: (
        job: DailyJob,
        existingJob: DailyJob?,
        deductItem: StockItem?,
        syncToRider: Boolean,
        syncMonthly: Boolean
    ) -> Unit
) {
    val initialJobType = remember(existing, isOtherMode, initialServiceType) {
        when {
            existing != null -> existing.parsedJobType
            isOtherMode -> initialServiceType.takeIf { it.isService && it != JobType.SECOND_HAND } ?: JobType.TROUBLESHOOT
            else -> JobType.BATTERY
        }
    }

    var date by remember { mutableStateOf(existing?.date ?: defaultDate) }
    var isSecondHandMode by remember { mutableStateOf(existing?.parsedJobType == JobType.SECOND_HAND) }
    var selectedSecondHandItem by remember { mutableStateOf<SecondHandItem?>(null) }
    var deductFromSecondHand by remember { mutableStateOf(true) }
    var batterySize by remember { mutableStateOf(existing?.batterySize ?: "") }
    var brandModel by remember { mutableStateOf(existing?.brandModel ?: "") }
    var jobType by remember { mutableStateOf(initialJobType) }
    var qtyText by remember { mutableStateOf((existing?.quantity ?: 1L).toString()) }
    var amountText by remember {
        mutableStateOf(if ((existing?.amountRm ?: 0.0) > 0.0) existing!!.amountRm.toString().removeSuffix(".0") else "")
    }
    var discountText by remember {
        mutableStateOf(if ((existing?.discountRm ?: 0.0) > 0.0) existing!!.discountRm.toString().removeSuffix(".0") else "")
    }
    var extraText by remember {
        mutableStateOf(if ((existing?.extraRm ?: 0.0) > 0.0) existing!!.extraRm.toString().removeSuffix(".0") else "")
    }
    var otherExtraText by remember {
        mutableStateOf(if ((existing?.otherExtraRm ?: 0.0) > 0.0) existing!!.otherExtraRm.toString().removeSuffix(".0") else "")
    }
    var customerPlate by remember { mutableStateOf(existing?.customerPlate ?: "") }
    var customerPhone by remember { mutableStateOf(existing?.customerPhone ?: "") }
    var warrantyMonths by remember {
        mutableIntStateOf(
            when {
                existing != null -> existing.warrantyMonths.toInt().coerceAtLeast(0)
                isOtherMode -> 0
                else -> 12
            }
        )
    }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var paymentMethod by remember { mutableStateOf(existing?.paymentMethod ?: "") }
    val walkInRiderKey = "__WALK_IN__"
    var selectedWorkingRiderId by remember(existing?.id, workingRiders, riderProfiles) {
        val sortedWorking = workingRiders.sortedBy { it.name }
        mutableStateOf(
            when {
                existing != null && existing.riderProfileId.isNotBlank() -> existing.riderProfileId
                existing != null -> {
                    val existingName = existing.riderName.trim()
                    when {
                        existingName.isBlank() || existingName.equals("WALK-IN", ignoreCase = true) -> walkInRiderKey
                        else -> riderProfiles.firstOrNull { it.name.equals(existingName, ignoreCase = true) }?.id
                            ?: existingName.uppercase()
                    }
                }
                sortedWorking.isNotEmpty() -> sortedWorking.first().id
                riderProfiles.isNotEmpty() -> ""
                else -> walkInRiderKey
            }
        )
    }
    var paymentMenuExpanded by remember { mutableStateOf(false) }
    var scrapCategory by remember { mutableStateOf(existing?.scrapCategory ?: "") }
    var scrapQtyText by remember {
        mutableStateOf(
            if ((existing?.scrapQty ?: 0L) > 0L) existing!!.scrapQty.toString() else "1"
        )
    }
    var scrapMenuExpanded by remember { mutableStateOf(false) }
    var deductFromStock by remember { mutableStateOf(false) }
    var linkOptionalWarrantyStock by remember { mutableStateOf(false) }
    var syncMonthly by remember { mutableStateOf(existing == null) }
    var selectedStock by remember { mutableStateOf<StockItem?>(null) }
    var showProductSearchPicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scanScope = rememberCoroutineScope()
    var isScanningPhoto by remember { mutableStateOf(false) }

    fun handleScannedBitmap(bitmap: android.graphics.Bitmap) {
        if (isScanningPhoto) return
        isScanningPhoto = true
        scanScope.launch {
            val res = SmartScanHelper.scanBatteryImage(bitmap)
            isScanningPhoto = false
            res.onSuccess { info ->
                var filled = 0
                if (info.plate.isNotBlank()) { customerPlate = info.plate; filled++ }
                if (info.batterySize.isNotBlank()) { batterySize = info.batterySize; filled++ }
                if (info.brandModel.isNotBlank()) { brandModel = info.brandModel; filled++ }
                if (info.amountRm != null && info.amountRm > 0.0) {
                    amountText = if (info.amountRm % 1.0 == 0.0) info.amountRm.toLong().toString()
                    else String.format(java.util.Locale.US, "%.2f", info.amountRm)
                    filled++
                }
                if (info.phone.isNotBlank()) { customerPhone = info.phone; filled++ }
                val msg = if (filled > 0) "Photo scanned: auto-filled $filled field${if (filled == 1) "" else "s"}"
                else "No plate, battery code, or amount detected."
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(
                    context,
                    "Scan failed: ${err.message?.take(80) ?: "check connection"}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val cameraScanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) handleScannedBitmap(bmp)
    }

    val galleryScanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
            }.onSuccess { bmp ->
                handleScannedBitmap(bmp)
            }.onFailure {
                Toast.makeText(context, "Could not load selected photo", Toast.LENGTH_SHORT).show()
            }
        }
    }

    var savedSuppliers by remember { mutableStateOf(SupplierStore.load(context)) }
    val allSuppliers = remember(savedSuppliers, supplierSuggestions) {
        SupplierStore.mergeSuppliers(savedSuppliers, supplierSuggestions)
    }
    var warrantySupplier by remember { mutableStateOf("") }
    var warrantySerialNo by remember { mutableStateOf("") }
    var warrantyClaimType by remember { mutableStateOf(WarrantyClaimType.SUPPLIER_CLAIM) }
    var showWarrantySupplierPicker by remember { mutableStateOf(false) }
    val isWarrantyService = isOtherMode && (jobType == JobType.WARRANTY || jobType == JobType.FREE_WARRANTY)

    val scrapSuggestions = remember(scrapItems) {
        val list = mutableListOf<Pair<String, Long?>>() // name to current qty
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

    val subtotalVal = amountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val discountVal = discountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val extraVal = extraText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val otherExtraVal = otherExtraText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val netTotalVal = (subtotalVal - discountVal).coerceAtLeast(0.0)

    val dialogTitle = when {
        isOtherMode && existing == null -> "Add Service"
        isOtherMode -> "Edit Service"
        existing == null -> "Log Battery Job"
        else -> "Edit Battery Job"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(dialogTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isScanningPhoto) "Scanning photo..." else "Scan Plate / Label / Receipt",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Auto-fill plate, battery, RM & phone",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isScanningPhoto) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .padding(horizontal = 10.dp)
                                    .size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconButton(
                                    onClick = { cameraScanLauncher.launch(null) },
                                    modifier = Modifier.testTag("job_scan_camera_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CameraAlt,
                                        contentDescription = "Scan using camera",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        galleryScanLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("job_scan_gallery_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoLibrary,
                                        contentDescription = "Scan photo from gallery",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
                if (isOtherMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        JobType.otherTypes.forEach { t ->
                            FilterChip(
                                selected = jobType == t,
                                onClick = {
                                    jobType = t
                                    if (t != JobType.WARRANTY && t != JobType.FREE_WARRANTY) {
                                        linkOptionalWarrantyStock = false
                                        selectedStock = null
                                        deductFromStock = false
                                    }
                                },
                                label = { Text(t.shortLabel) },
                                modifier = Modifier.testTag("other_type_chip_${t.name.lowercase()}")
                            )
                        }
                    }
                    Surface(
                        color = if (isWarrantyService) ChargeEmerald100 else InfoSlateBlue100,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isWarrantyService && existing == null) {
                                "Saves to daily report & auto-adds to Warranty Claims (In Progress)."
                            } else {
                                "Unlimited service — no product stock limit required."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isWarrantyService) ChargeEmerald600 else InfoSlateBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                    if (existing == null && stockItems.isNotEmpty() && isWarrantyService) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = linkOptionalWarrantyStock,
                                onCheckedChange = { checked ->
                                    linkOptionalWarrantyStock = checked
                                    if (!checked) {
                                        selectedStock = null
                                        deductFromStock = false
                                    } else {
                                        warrantyClaimType = WarrantyClaimType.NEW_BATTERY
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "Deduct replacement battery from stock (optional)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    if (existing == null && isWarrantyService) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Warranty Claim Details (Auto-Sync)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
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
                                            selected = warrantyClaimType == ct,
                                            onClick = { warrantyClaimType = ct },
                                            label = { Text(ct.label) },
                                            modifier = Modifier.testTag("job_warranty_type_${ct.name.lowercase()}")
                                        )
                                    }
                                }
                                SupplierSelectorField(
                                    supplier = warrantySupplier,
                                    totalSuppliers = allSuppliers.size,
                                    onClick = { showWarrantySupplierPicker = true },
                                    modifier = Modifier.testTag("job_warranty_supplier_picker")
                                )
                                OutlinedTextField(
                                    value = warrantySerialNo,
                                    onValueChange = { warrantySerialNo = it.uppercase() },
                                    label = { Text("Serial No. (optional)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("job_warranty_serial_input")
                                )
                            }
                        }
                    }
                }

                if (!isOtherMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !isSecondHandMode,
                            onClick = {
                                if (isSecondHandMode) {
                                    isSecondHandMode = false
                                    jobType = JobType.BATTERY
                                    selectedSecondHandItem = null
                                    if (existing == null && warrantyMonths == 1) {
                                        warrantyMonths = 12
                                    }
                                    if (brandModel.equals("2nd Hand", ignoreCase = true)) {
                                        brandModel = ""
                                    }
                                }
                            },
                            label = { Text("New Battery") },
                            modifier = Modifier.weight(1f).testTag("job_mode_new_battery")
                        )
                        FilterChip(
                            selected = isSecondHandMode,
                            onClick = {
                                if (!isSecondHandMode) {
                                    isSecondHandMode = true
                                    jobType = JobType.SECOND_HAND
                                    selectedStock = null
                                    deductFromStock = false
                                    if (existing == null && (warrantyMonths == 12 || warrantyMonths == 18 || warrantyMonths == 24)) {
                                        warrantyMonths = 1
                                    }
                                    if (brandModel.isBlank()) brandModel = "2nd Hand"
                                }
                            },
                            label = { Text("2nd Hand") },
                            modifier = Modifier.weight(1f).testTag("job_mode_second_hand")
                        )
                    }

                    if (isSecondHandMode) {
                        val sortedSh = remember(secondHandItems) {
                            secondHandItems.sortedWith(compareBy<SecondHandItem> { it.groupOrder }.thenBy { it.sizeCode })
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Select 2nd Hand Size",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (sortedSh.isEmpty()) {
                                    Text(
                                        text = "No sizes in 2nd-Hand list yet. Enter size manually below.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        sortedSh.forEach { sh ->
                                            val isPicked = selectedSecondHandItem?.id == sh.id ||
                                                (selectedSecondHandItem == null && batterySize.equals(sh.sizeCode, ignoreCase = true))
                                            FilterChip(
                                                selected = isPicked,
                                                onClick = {
                                                    selectedSecondHandItem = sh
                                                    batterySize = sh.sizeCode.trim().uppercase()
                                                    brandModel = "2nd Hand"
                                                    deductFromSecondHand = sh.quantity > 0L
                                                    validationError = null
                                                },
                                                label = {
                                                    Text(
                                                        text = "${sh.sizeCode} (${sh.quantity})",
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium
                                                        )
                                                    )
                                                },
                                                modifier = Modifier.testTag("job_sh_pick_${sh.sizeCode.lowercase()}")
                                            )
                                        }
                                    }
                                    if (existing == null && selectedSecondHandItem != null) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(
                                                checked = deductFromSecondHand,
                                                onCheckedChange = { deductFromSecondHand = it }
                                            )
                                            Text(
                                                text = "Deduct from 2nd-Hand inventory",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val showStockPicker = existing == null && stockItems.isNotEmpty() && !isSecondHandMode &&
                    (!isOtherMode || (linkOptionalWarrantyStock && (jobType == JobType.WARRANTY || jobType == JobType.FREE_WARRANTY)))
                if (showStockPicker) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selectedStock != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showProductSearchPicker = true }
                            .testTag("job_product_search_trigger")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search product",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                if (selectedStock != null) {
                                    val s = selectedStock!!
                                    Text(
                                        text = "${s.groupName} — ${s.variantName}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val p = s.unitPriceRm?.let { " • ${ReportFormatter.formatRm(it)}" } ?: " • Manual RM"
                                    Text(
                                        text = "${s.quantity} in stock$p",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (s.quantity > 0) ChargeEmerald600 else ScrapCrimson600
                                    )
                                } else {
                                    Text(
                                        text = "Search & pick product...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${stockItems.size} products available to auto-deduct",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                    )
                                }
                            }
                            if (selectedStock != null) {
                                IconButton(
                                    onClick = {
                                        selectedStock = null
                                        deductFromStock = false
                                    },
                                    modifier = Modifier.testTag("job_clear_product_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear selected product",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = batterySize,
                    onValueChange = { batterySize = it; validationError = null },
                    label = {
                        Text(
                            when {
                                isWarrantyService -> "Battery Size (e.g. NS40ZL)"
                                isOtherMode -> "Vehicle / Size (optional)"
                                else -> "Battery Size (e.g. NS40ZL)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("job_size_input")
                )
                OutlinedTextField(
                    value = brandModel,
                    onValueChange = { brandModel = it; validationError = null },
                    label = {
                        Text(
                            when {
                                isWarrantyService -> "Brand / Model (e.g. AMARON GO)"
                                isOtherMode -> "Service Detail (optional)"
                                else -> "Brand / Model (e.g. AMARON GO)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("job_brand_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { newText ->
                            qtyText = newText.filter(Char::isDigit)
                            val p = selectedStock?.unitPriceRm
                            val q = qtyText.toLongOrNull()
                            if (existing == null && !isOtherMode && p != null && p > 0.0 && q != null && q > 0L) {
                                amountText = (p * q).toString().removeSuffix(".0")
                            }
                        },
                        label = { Text("Qty") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.75f)
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Price (RM)") },
                        placeholder = { Text("Manual") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1.1f).testTag("job_price_input")
                    )
                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { discountText = it },
                        label = { Text("Disc. (RM)") },
                        placeholder = { Text("0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1.05f).testTag("job_discount_input")
                    )
                }

                // Rider Extra & Other Extra fields synced to the rider's daily record
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = extraText,
                        onValueChange = { extraText = it },
                        label = { Text("Extra (RM)") },
                        placeholder = { Text("0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("job_extra_input")
                    )
                    OutlinedTextField(
                        value = otherExtraText,
                        onValueChange = { otherExtraText = it },
                        label = { Text("Other Extra (RM)") },
                        placeholder = { Text("0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("job_other_extra_input")
                    )
                }

                if (subtotalVal > 0.0 || discountVal > 0.0) {
                    Surface(
                        color = ChargeEmerald100,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (discountVal > 0.0) "Final Total (after -${ReportFormatter.formatRm(discountVal)})" else "Final Total",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChargeEmerald600
                                )
                                Text(
                                    text = ReportFormatter.formatRm(netTotalVal),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                    color = ChargeEmerald600
                                )
                            }
                            if (discountVal > subtotalVal && subtotalVal > 0.0) {
                                Text(
                                    text = "Discount exceeds price; final total is RM 0.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CautionAmber600
                                )
                            }
                        }
                    }
                }

                // Rider selection: Working chips (2+), auto-sync (1 Working), or prompt all riders + WALK-IN when none Working
                val sortedWorkingRiders = remember(workingRiders) { workingRiders.sortedBy { it.name } }
                val sortedAllRiders = remember(riderProfiles) { riderProfiles.sortedBy { it.name } }
                val hasWorking = sortedWorkingRiders.isNotEmpty()
                if (existing == null && sortedWorkingRiders.size >= 2) {
                    Surface(
                        color = ChargeEmerald100.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ChargeEmerald600.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("job_multi_rider_picker")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Group,
                                    contentDescription = null,
                                    tint = ChargeEmerald600,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Select Working Rider (${sortedWorkingRiders.size} ON)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ChargeEmerald600
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                sortedWorkingRiders.forEach { profile ->
                                    val isSelected = selectedWorkingRiderId == profile.id
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            selectedWorkingRiderId = profile.id
                                            validationError = null
                                        },
                                        label = {
                                            Text(
                                                text = profile.name,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("job_rider_pick_${profile.name.lowercase()}")
                                    )
                                }
                                FilterChip(
                                    selected = selectedWorkingRiderId == walkInRiderKey,
                                    onClick = {
                                        selectedWorkingRiderId = walkInRiderKey
                                        validationError = null
                                    },
                                    label = {
                                        Text(
                                            text = "WALK-IN",
                                            fontWeight = if (selectedWorkingRiderId == walkInRiderKey) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("job_rider_pick_walk_in")
                                )
                            }
                        }
                    }
                } else if (existing == null && sortedWorkingRiders.size == 1) {
                    Surface(
                        color = ChargeEmerald100,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("job_working_rider_info")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = null,
                                tint = ChargeEmerald600,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Auto-sync to Working rider: ${sortedWorkingRiders.first().name}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ChargeEmerald600,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else if (sortedAllRiders.isNotEmpty()) {
                    val isPrompt = existing == null && !hasWorking
                    val needsPick = isPrompt && selectedWorkingRiderId.isBlank()
                    Surface(
                        color = if (isPrompt) CautionAmber100.copy(alpha = 0.7f) else InfoSlateBlue100.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            when {
                                needsPick -> CautionAmber600.copy(alpha = 0.75f)
                                isPrompt -> CautionAmber600.copy(alpha = 0.35f)
                                else -> InfoSlateBlue.copy(alpha = 0.3f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("job_manual_rider_picker")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Group,
                                    contentDescription = null,
                                    tint = if (isPrompt) CautionAmber600 else InfoSlateBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isPrompt) "No rider Working (ON) — Which rider?" else "Assigned Rider",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isPrompt) CautionAmber600 else InfoSlateBlue
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                sortedAllRiders.forEach { profile ->
                                    val isSelected = selectedWorkingRiderId == profile.id ||
                                        selectedWorkingRiderId.equals(profile.name, ignoreCase = true)
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            selectedWorkingRiderId = profile.id
                                            validationError = null
                                        },
                                        label = {
                                            Text(
                                                text = profile.name,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("job_rider_pick_${profile.name.lowercase()}")
                                    )
                                }
                                FilterChip(
                                    selected = selectedWorkingRiderId == walkInRiderKey,
                                    onClick = {
                                        selectedWorkingRiderId = walkInRiderKey
                                        validationError = null
                                    },
                                    label = {
                                        Text(
                                            text = "WALK-IN (Shop)",
                                            fontWeight = if (selectedWorkingRiderId == walkInRiderKey) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("job_rider_pick_walk_in")
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("job_working_rider_info")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "No riders set up • counted as Shop / Walk-In sale",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Compact tap-to-select Payment Method dropdown
                ExposedDropdownMenuBox(
                    expanded = paymentMenuExpanded,
                    onExpandedChange = { paymentMenuExpanded = it }
                ) {
                    val selectedPayLabel = PaymentMethod.fromRaw(paymentMethod)?.label
                        ?: paymentMethod.takeIf { it.isNotBlank() }
                        ?: "Select payment method"
                    OutlinedTextField(
                        value = selectedPayLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Payment Method") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Payment,
                                contentDescription = null,
                                tint = InfoSlateBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = paymentMenuExpanded) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("job_payment_method_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = paymentMenuExpanded,
                        onDismissRequest = { paymentMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Not specified") },
                            onClick = {
                                paymentMethod = ""
                                paymentMenuExpanded = false
                            }
                        )
                        PaymentMethod.entries.forEach { method ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (method.countsForRiderSales) "${method.label} (Rider sales)"
                                        else "${method.label} (Separate from rider)"
                                    )
                                },
                                onClick = {
                                    paymentMethod = method.name
                                    paymentMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                val parsedPay = PaymentMethod.fromRaw(paymentMethod)
                if (parsedPay != null) {
                    Text(
                        text = if (parsedPay.countsForRiderSales) {
                            "${parsedPay.label}: included in rider daily sales RM."
                        } else {
                            "${parsedPay.label}: separated from rider daily sales RM."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (parsedPay.countsForRiderSales) ChargeEmerald600 else CautionAmber600
                    )
                }

                // Compact Scrap trade-in selector (auto-syncs into Scrap inventory on save)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    ExposedDropdownMenuBox(
                        expanded = scrapMenuExpanded,
                        onExpandedChange = { scrapMenuExpanded = it },
                        modifier = Modifier.weight(if (scrapCategory.isNotBlank()) 1.55f else 1f)
                    ) {
                        OutlinedTextField(
                            value = scrapCategory,
                            onValueChange = { scrapCategory = it.uppercase() },
                            label = { Text("Scrap Trade-In (optional)") },
                            placeholder = { Text("Tap to pick or type size") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Recycling,
                                    contentDescription = null,
                                    tint = ChargeEmerald600,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = scrapMenuExpanded) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                                .testTag("job_scrap_category_input")
                        )
                        ExposedDropdownMenu(
                            expanded = scrapMenuExpanded,
                            onDismissRequest = { scrapMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("No Scrap") },
                                onClick = {
                                    scrapCategory = ""
                                    scrapMenuExpanded = false
                                }
                            )
                            scrapSuggestions.forEach { (cat, qty) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (qty != null) "$cat ($qty in Scrap)" else cat
                                        )
                                    },
                                    onClick = {
                                        scrapCategory = cat
                                        if ((scrapQtyText.toLongOrNull() ?: 0L) <= 0L) {
                                            scrapQtyText = "1"
                                        }
                                        scrapMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    if (scrapCategory.isNotBlank()) {
                        OutlinedTextField(
                            value = scrapQtyText,
                            onValueChange = { scrapQtyText = it.filter(Char::isDigit) },
                            label = { Text("Qty") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(0.65f)
                                .testTag("job_scrap_qty_input")
                        )
                    }
                }
                if (scrapCategory.isNotBlank()) {
                    val scQty = (scrapQtyText.toLongOrNull() ?: 1L).coerceAtLeast(1L)
                    Text(
                        text = "Auto-sync: +$scQty ${scrapCategory.trim().uppercase()} will be added to Scrap on save.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChargeEmerald600
                    )
                }

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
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
                        placeholder = { Text("e.g. VAB 1234") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("job_customer_plate_input")
                    )
                    OutlinedTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it },
                        label = { Text("Phone No.") },
                        placeholder = { Text("012-3456789") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1.1f).testTag("job_customer_phone_input")
                    )
                }

                if (!isOtherMode) {
                    val warrantyOptions = remember(isSecondHandMode) {
                        if (isSecondHandMode) listOf(0, 1, 6, 12)
                        else listOf(0, 1, 6, 12, 18, 24)
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (warrantyMonths > 0) ChargeEmerald600.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("job_warranty_section")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = if (warrantyMonths > 0) ChargeEmerald600 else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isSecondHandMode) "Warranty Period (2nd-Hand)" else "Warranty Period",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (warrantyMonths > 0) ChargeEmerald600 else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                warrantyOptions.forEach { months ->
                                    val chipLabel = when (months) {
                                        0 -> "None"
                                        1 -> "1m (2nd-Hand)"
                                        else -> "${months} Months"
                                    }
                                    FilterChip(
                                        selected = warrantyMonths == months,
                                        onClick = { warrantyMonths = months },
                                        label = { Text(chipLabel) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("job_warranty_chip_$months")
                                    )
                                }
                            }
                            if (warrantyMonths > 0) {
                                val expiryText = remember(date, warrantyMonths) {
                                    runCatching {
                                        LocalDate.parse(date.ifBlank { defaultDate })
                                            .plusMonths(warrantyMonths.toLong())
                                            .toString()
                                    }.getOrNull()
                                }
                                if (expiryText != null) {
                                    Text(
                                        text = if (warrantyMonths == 1) {
                                            "Valid until: ${ReportFormatter.formatDisplayDate(expiryText)} (1m • 2nd-Hand)"
                                        } else {
                                            "Valid until: ${ReportFormatter.formatDisplayDate(expiryText)} ($warrantyMonths months)"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = ChargeEmerald600
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Sales Note (clearly shown on report)") },
                    placeholder = { Text("Trade-in, warranty, location...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("job_note_input")
                )

                if (existing == null && selectedStock != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Checkbox(checked = deductFromStock, onCheckedChange = { deductFromStock = it })
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("Deduct stock & log Stock-Out", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (existing == null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Checkbox(checked = syncMonthly, onCheckedChange = { syncMonthly = it })
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("Sync monthly branch report counter", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (validationError != null) {
                    Text(validationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                onClick = {
                    val qty = qtyText.toLongOrNull() ?: 1L
                    val effectiveSize = batterySize.trim().ifEmpty {
                        if (isOtherMode) jobType.shortLabel.uppercase() else ""
                    }
                    val effectiveBrand = brandModel.trim().ifEmpty {
                        when {
                            isSecondHandMode -> "2nd Hand"
                            isOtherMode -> jobType.label
                            else -> ""
                        }
                    }
                    if (effectiveSize.isBlank() || effectiveBrand.isBlank()) {
                        validationError = "Enter battery size and brand/model."
                        return@Button
                    }
                    val cleanScrapCat = scrapCategory.trim().uppercase()
                    val cleanScrapQty = if (cleanScrapCat.isNotEmpty()) {
                        (scrapQtyText.toLongOrNull() ?: 1L).coerceIn(1L, 1000L)
                    } else 0L
                    if (existing == null && workingRiders.isEmpty() && riderProfiles.isNotEmpty() && selectedWorkingRiderId.isBlank()) {
                        validationError = "Please select a rider or WALK-IN (Shop) for this job."
                        return@Button
                    }
                    val chosenProfile = when {
                        selectedWorkingRiderId == walkInRiderKey -> null
                        selectedWorkingRiderId.isNotBlank() -> riderProfiles.firstOrNull {
                            it.id == selectedWorkingRiderId || it.name.equals(selectedWorkingRiderId, ignoreCase = true)
                        }
                        existing == null && workingRiders.size == 1 -> workingRiders.first()
                        else -> null
                    }
                    val finalRiderName = when {
                        selectedWorkingRiderId == walkInRiderKey -> "WALK-IN"
                        chosenProfile != null -> chosenProfile.name.trim().uppercase()
                        selectedWorkingRiderId.isNotBlank() -> selectedWorkingRiderId.trim().uppercase()
                        existing != null -> existing.riderName.trim().uppercase().ifEmpty { "WALK-IN" }
                        else -> "WALK-IN"
                    }
                    val finalRiderProfileId = when {
                        selectedWorkingRiderId == walkInRiderKey -> ""
                        chosenProfile != null -> chosenProfile.id
                        existing != null && finalRiderName.equals(existing.riderName, ignoreCase = true) -> existing.riderProfileId
                        else -> ""
                    }
                    val existingHadNamedRider = existing != null &&
                        existing.riderName.isNotBlank() &&
                        !existing.riderName.equals("WALK-IN", ignoreCase = true)
                    val shouldSyncToRider = finalRiderName != "WALK-IN" || existingHadNamedRider
                    val finalJobType = when {
                        isOtherMode -> jobType
                        isSecondHandMode -> JobType.SECOND_HAND
                        else -> JobType.BATTERY
                    }
                    val safeQty = qty.coerceAtLeast(1L)
                    onSave(
                        DailyJob(
                            date = date.ifBlank { defaultDate },
                            batterySize = effectiveSize,
                            brandModel = effectiveBrand,
                            jobType = finalJobType.name,
                            quantity = safeQty,
                            riderName = finalRiderName,
                            riderProfileId = finalRiderProfileId,
                            amountRm = subtotalVal,
                            discountRm = discountVal,
                            extraRm = extraVal,
                            otherExtraRm = otherExtraVal,
                            customerPlate = customerPlate.trim().uppercase(),
                            customerName = existing?.customerName.orEmpty(),
                            customerPhone = customerPhone.trim(),
                            note = note.trim(),
                            paymentMethod = paymentMethod.trim(),
                            scrapCategory = cleanScrapCat,
                            scrapQty = cleanScrapQty,
                            warrantyMonths = if (isOtherMode) 0L else warrantyMonths.toLong()
                        ),
                        existing,
                        if (existing == null && deductFromStock && !isSecondHandMode) selectedStock else null,
                        shouldSyncToRider,
                        syncMonthly
                    )
                    if (existing == null && isSecondHandMode && deductFromSecondHand) {
                        val match = selectedSecondHandItem
                            ?: secondHandItems.firstOrNull { it.sizeCode.equals(effectiveSize, ignoreCase = true) }
                        if (match != null && match.quantity > 0L) {
                            onDeductSecondHand(match, safeQty)
                        }
                    }
                    if (existing == null && isWarrantyService) {
                        val effectiveClaimType = if (deductFromStock && selectedStock != null) {
                            WarrantyClaimType.NEW_BATTERY
                        } else {
                            warrantyClaimType
                        }
                        val serviceTag = if (jobType == JobType.FREE_WARRANTY) {
                            "[Free Warranty service]"
                        } else {
                            "[Warranty service]"
                        }
                        val trimmedNote = note.trim()
                        val claimNote = when {
                            trimmedNote.isEmpty() -> serviceTag
                            trimmedNote.contains(serviceTag, ignoreCase = true) -> trimmedNote
                            else -> "$trimmedNote $serviceTag".take(400)
                        }
                        onAutoCreateWarrantyClaim(
                            WarrantyClaim(
                                date = date.ifBlank { defaultDate },
                                batterySize = effectiveSize.trim().uppercase().ifEmpty { "WARRANTY" },
                                brandModel = effectiveBrand.trim().uppercase().ifEmpty { jobType.label.uppercase() },
                                claimType = effectiveClaimType.name,
                                // Leave empty so saveWarrantyClaim never double-deducts stock handled by saveJobSynced
                                deductedStockId = "",
                                status = WarrantyClaimStatus.APPROVED.name,
                                customerPlate = customerPlate.trim().uppercase(),
                                customerName = "",
                                customerPhone = customerPhone.trim(),
                                supplier = warrantySupplier.trim(),
                                serialNo = warrantySerialNo.trim().uppercase(),
                                note = claimNote
                            )
                        )
                    }
                    onDismiss()
                },
                modifier = Modifier.testTag("save_job_button")
            ) { Text(if (isOtherMode) "Save Service" else "Save & Sync") }
        }
    )

    if (showProductSearchPicker) {
        ProductSearchPickerDialog(
            stockItems = stockItems,
            selectedId = selectedStock?.id,
            onDismiss = { showProductSearchPicker = false },
            onSelect = { s ->
                selectedStock = s
                batterySize = s.groupName.substringBefore(" ").substringBefore(":")
                brandModel = s.variantName
                val qty = qtyText.toLongOrNull()?.coerceAtLeast(1L) ?: 1L
                val price = s.unitPriceRm
                if (price != null && price > 0.0 && !isOtherMode) {
                    amountText = (price * qty).toString().removeSuffix(".0")
                }
                deductFromStock = (jobType.deductsNewStockByDefault || linkOptionalWarrantyStock) && s.quantity > 0
                showProductSearchPicker = false
            }
        )
    }

    if (showWarrantySupplierPicker) {
        SupplierPickerDialog(
            suppliers = allSuppliers,
            savedSuppliers = savedSuppliers,
            selectedSupplier = warrantySupplier,
            onDismiss = { showWarrantySupplierPicker = false },
            onSelect = { chosen ->
                warrantySupplier = chosen
                showWarrantySupplierPicker = false
            },
            onAddSupplier = { newName ->
                val clean = newName.trim()
                if (clean.isNotEmpty()) {
                    val updated = SupplierStore.mergeSuppliers(savedSuppliers, listOf(clean))
                    savedSuppliers = updated
                    SupplierStore.save(context, updated)
                    warrantySupplier = clean
                }
                showWarrantySupplierPicker = false
            },
            onDeleteSavedSupplier = { removeName ->
                val updated = savedSuppliers.filterNot { it.equals(removeName, ignoreCase = true) }
                savedSuppliers = updated
                SupplierStore.save(context, updated)
                if (warrantySupplier.equals(removeName, ignoreCase = true)) {
                    warrantySupplier = ""
                }
            }
        )
    }
}

@Composable
fun ProductSearchPickerDialog(
    stockItems: List<StockItem>,
    selectedId: String?,
    showStockQty: Boolean = true,
    onDismiss: () -> Unit,
    onSelect: (StockItem) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var expandedGroups by remember { mutableStateOf<Set<String>>(emptySet()) }

    val filtered = remember(stockItems, searchQuery) {
        val q = searchQuery.trim().lowercase()
        stockItems
            .filter { item ->
                q.isEmpty() ||
                    item.groupName.lowercase().contains(q) ||
                    item.variantName.lowercase().contains(q) ||
                    item.displayDetail.lowercase().contains(q)
            }
            .sortedWith(compareBy<StockItem> { it.groupOrder }.thenBy { it.variantName })
    }

    val grouped = remember(filtered) {
        filtered.groupBy { it.groupName.ifBlank { "OTHER" } }
    }
    val isSearching = searchQuery.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Select Product") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search size or brand (e.g. NS40ZL, Amaron)...") },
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
                        .testTag("product_picker_search_input")
                )

                Text(
                    text = if (isSearching) {
                        "${filtered.size} matching brand(s) in ${grouped.size} product(s)"
                    } else {
                        "${grouped.size} products • tap product name to choose brand"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (grouped.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No products match \"$searchQuery\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        grouped.forEach { (groupName, groupItems) ->
                            val isExpanded = isSearching || groupName in expandedGroups
                            val groupQty = groupItems.sumOf { it.quantity }
                            item(key = "picker_group_$groupName") {
                                Surface(
                                    color = if (isExpanded) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expandedGroups = if (groupName in expandedGroups) {
                                                expandedGroups - groupName
                                            } else {
                                                expandedGroups + groupName
                                            }
                                        }
                                        .testTag("product_picker_group_$groupName")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = if (isExpanded) "Collapse $groupName" else "Expand $groupName",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = groupName,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${groupItems.size} brand${if (groupItems.size == 1) "" else "s"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (showStockQty) {
                                            StatusPill(
                                                text = "$groupQty left",
                                                containerColor = if (groupQty > 0) ChargeEmerald100 else ScrapCrimson100,
                                                contentColor = if (groupQty > 0) ChargeEmerald600 else ScrapCrimson600
                                            )
                                        }
                                    }
                                }
                            }
                            if (isExpanded) {
                                items(groupItems, key = { it.id }) { item ->
                                    val isSelected = item.id == selectedId
                                    val qtyColor = when {
                                        item.outOfStock -> ScrapCrimson600
                                        item.lowStock -> CautionAmber600
                                        else -> ChargeEmerald600
                                    }
                                    val qtyBg = when {
                                        item.outOfStock -> ScrapCrimson100
                                        item.lowStock -> CautionAmber100
                                        else -> ChargeEmerald100
                                    }
                                    Surface(
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            if (isSelected) 1.5.dp else 1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp)
                                            .clickable { onSelect(item) }
                                            .testTag("product_picker_item_${item.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.variantName,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (showStockQty) {
                                                    val priceLabel = item.unitPriceRm?.let { ReportFormatter.formatRm(it) } ?: "Manual RM"
                                                    Text(
                                                        text = priceLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            if (showStockQty) {
                                                StatusPill(
                                                    text = "${item.quantity} left",
                                                    containerColor = qtyBg,
                                                    contentColor = qtyColor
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun StockSkuDialog(
    existing: StockItem?,
    defaultGroupOrder: Long,
    presetGroupName: String? = null,
    onDismiss: () -> Unit,
    onSave: (StockItem, StockItem?) -> Unit,
    onDelete: ((StockItem) -> Unit)? = null
) {
    val isAddingBrandToGroup = existing == null && !presetGroupName.isNullOrBlank()
    var groupName by remember { mutableStateOf(existing?.groupName ?: presetGroupName.orEmpty()) }
    var variantName by remember { mutableStateOf(existing?.variantName ?: "") }
    var qtyText by remember { mutableStateOf((existing?.quantity ?: 0L).toString()) }
    var priceText by remember {
        mutableStateOf(existing?.unitPriceRm?.let { it.toString().removeSuffix(".0") }.orEmpty())
    }
    var detail by remember { mutableStateOf(existing?.displayDetail ?: "") }
    var thresholdText by remember { mutableStateOf((existing?.lowStockThreshold ?: 1L).toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    var showConfirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                when {
                    isAddingBrandToGroup -> "Add New Brand"
                    existing == null -> "Add Battery SKU"
                    else -> "Edit Stock SKU"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isAddingBrandToGroup) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Adding new brand under: $presetGroupName",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it; error = null },
                    label = { Text("Size Group (e.g. NS40ZL)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = variantName,
                    onValueChange = { variantName = it; error = null },
                    label = {
                        Text(
                            if (isAddingBrandToGroup) "New Brand Name (required)"
                            else "Product Name / Brand (e.g. AMARON GO)"
                        )
                    },
                    placeholder = {
                        if (isAddingBrandToGroup) Text("e.g. AMARON, CENTURY, BOSCH")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("stock_product_name_input")
                )
                val splitPreviewPairs = remember(groupName, variantName) {
                    if (StockNameHelper.needsSplit(groupName, variantName)) {
                        StockNameHelper.expandPairs(groupName, variantName)
                    } else {
                        emptyList()
                    }
                }
                if (splitPreviewPairs.size > 1) {
                    val previewText = splitPreviewPairs.joinToString(", ") { (g, v) ->
                        if (v.isBlank()) g else "$g • $v"
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Auto-split on save: $previewText (qty kept on first, 0 on extra)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter(Char::isDigit) },
                    label = { Text("Stock Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Unit Price (RM) — optional") },
                    placeholder = { Text("Leave blank for manual") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("stock_price_input")
                )
                OutlinedTextField(
                    value = detail,
                    onValueChange = { detail = it },
                    label = { Text("Breakdown note (e.g. 3L / 2LS)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = thresholdText,
                    onValueChange = { thresholdText = it.filter(Char::isDigit) },
                    label = { Text("Low-stock alert at") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (existing != null && onDelete != null) {
                    OutlinedButton(
                        onClick = { showConfirmDelete = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("remove_product_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Remove Product")
                    }
                }
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(onClick = {
                if (groupName.isBlank()) {
                    error = "Size group is required."
                    return@Button
                }
                if (variantName.isBlank()) {
                    error = if (isAddingBrandToGroup) {
                        "Please enter a new brand name."
                    } else {
                        "Product name / brand is required."
                    }
                    return@Button
                }
                val parsedPrice = priceText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()?.coerceAtLeast(0.0)
                onSave(
                    StockItem(
                        groupName = groupName.trim(),
                        groupOrder = existing?.groupOrder ?: defaultGroupOrder,
                        variantName = variantName.trim(),
                        quantity = qtyText.toLongOrNull() ?: 0L,
                        warrantyQty = existing?.warrantyQty ?: 0L,
                        unitPriceRm = parsedPrice,
                        displayDetail = detail.trim(),
                        lowStockThreshold = thresholdText.toLongOrNull() ?: 1L
                    ),
                    existing
                )
                onDismiss()
            }, modifier = Modifier.testTag("save_stock_sku_button")) { Text("Save") }
        }
    )

    if (showConfirmDelete && existing != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Remove Product?") },
            text = {
                Text("Remove \"${existing.groupName} • ${existing.variantName}\" from New Stock? This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDelete = false
                        onDelete(existing)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_remove_product_dialog_button")
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockMovementDialog(
    preselected: StockItem?,
    allStockItems: List<StockItem>,
    defaultDate: String,
    supplierSuggestions: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSubmit: (StockItem, MovementType, Long, String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var savedSuppliers by remember { mutableStateOf(SupplierStore.load(context)) }
    val allSuppliers = remember(savedSuppliers, supplierSuggestions) {
        SupplierStore.mergeSuppliers(savedSuppliers, supplierSuggestions)
    }

    var selectedItem by remember { mutableStateOf(preselected ?: allStockItems.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }
    var type by remember { mutableStateOf(MovementType.STOCK_IN) }
    var qtyText by remember { mutableStateOf("1") }
    var supplier by remember { mutableStateOf("") }
    var showSupplierPicker by remember { mutableStateOf(false) }
    var refNo by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(defaultDate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Key In Stock") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(MovementType.STOCK_IN, MovementType.ADJUST).forEach { m ->
                        FilterChip(
                            selected = type == m,
                            onClick = { type = m },
                            label = { Text(m.label) },
                            modifier = Modifier.testTag("movement_type_${m.name.lowercase()}")
                        )
                    }
                }
                if (type == MovementType.ADJUST) {
                    Text(
                        text = "Logged as Hold In Progress without changing available stock.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CautionAmber600
                    )
                }
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = selectedItem?.let { "${it.groupName} — ${it.variantName} (${it.quantity})" } ?: "Select battery SKU",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        allStockItems.forEach { s ->
                            DropdownMenuItem(
                                text = { Text("${s.groupName} — ${s.variantName} (${s.quantity})") },
                                onClick = { selectedItem = s; expanded = false }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter(Char::isDigit) },
                        label = { Text("Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }
                SupplierSelectorField(
                    supplier = supplier,
                    totalSuppliers = allSuppliers.size,
                    onClick = { showSupplierPicker = true },
                    modifier = Modifier.testTag("stock_supplier_picker_button")
                )
                OutlinedTextField(value = refNo, onValueChange = { refNo = it }, label = { Text("DO / Invoice No. (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                enabled = selectedItem != null && (qtyText.toLongOrNull() ?: 0L) > 0L,
                onClick = {
                    val item = selectedItem ?: return@Button
                    val qty = (qtyText.toLongOrNull() ?: 1L).coerceAtLeast(1L)
                    onSubmit(item, type, qty, supplier, refNo, note, date)
                    onDismiss()
                },
                modifier = Modifier.testTag("save_stock_movement_button")
            ) { Text("Record & Sync") }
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
}

@Composable
fun SecondHandDialog(
    existing: SecondHandItem?,
    defaultOrder: Long,
    onDismiss: () -> Unit,
    onSave: (SecondHandItem, String?) -> Unit
) {
    var code by remember { mutableStateOf(existing?.sizeCode ?: "") }
    var qty by remember { mutableStateOf((existing?.quantity ?: 0L).toString()) }
    var floatingQty by remember { mutableStateOf((existing?.floatingQty ?: 0L).toString()) }
    var detail by remember { mutableStateOf(existing?.detailText ?: "") }
    var floatingNote by remember { mutableStateOf(existing?.floatingNote ?: "") }
    var floatingLimitHint by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (existing == null) "Add 2nd-Hand Size" else "Edit ${existing.sizeCode}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Battery Size Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qty,
                        onValueChange = { raw ->
                            qty = raw.filter(Char::isDigit)
                            floatingLimitHint = null
                        },
                        label = { Text("Ready Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("second_hand_ready_input")
                    )
                    OutlinedTextField(
                        value = floatingQty,
                        onValueChange = { raw ->
                            val cleaned = raw.filter(Char::isDigit)
                            if (existing == null) {
                                floatingQty = cleaned
                                floatingLimitHint = null
                            } else {
                                val prevFloat = floatingQty.toLongOrNull() ?: 0L
                                val nextFloat = cleaned.toLongOrNull() ?: 0L
                                val currentReady = qty.toLongOrNull() ?: 0L
                                val delta = nextFloat - prevFloat
                                if (delta > 0L) {
                                    val maxFloat = currentReady + prevFloat
                                    if (nextFloat > maxFloat) {
                                        qty = "0"
                                        floatingQty = maxFloat.toString()
                                        floatingLimitHint = "Max floating from Ready Stock is $maxFloat."
                                    } else {
                                        qty = (currentReady - delta).toString()
                                        floatingQty = cleaned
                                        floatingLimitHint = null
                                    }
                                } else if (delta < 0L) {
                                    qty = (currentReady + (-delta)).toString()
                                    floatingQty = cleaned
                                    floatingLimitHint = null
                                } else {
                                    floatingQty = cleaned
                                    floatingLimitHint = null
                                }
                            }
                        },
                        label = { Text("Floating Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("second_hand_floating_input")
                    )
                }
                Text(
                    text = floatingLimitHint
                        ?: if (existing != null) {
                            "Increasing Floating automatically deducts from Ready Stock."
                        } else {
                            "After saving, increasing Floating moves units from Ready Stock."
                        },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (floatingLimitHint != null) CautionAmber600 else MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(value = detail, onValueChange = { detail = it }, label = { Text("Breakdown (e.g. 5L 3LS)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = floatingNote, onValueChange = { floatingNote = it }, label = { Text("Floating note (e.g. 2RS Floating)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(enabled = code.isNotBlank(), onClick = {
                val finalQty = (qty.toLongOrNull() ?: 0L).coerceIn(0L, 10000L)
                val finalFloat = (floatingQty.toLongOrNull() ?: 0L).coerceIn(0L, 10000L)
                val trimmedDetail = detail.trim()
                val finalDetail = if (existing != null && trimmedDetail.isNotEmpty() && trimmedDetail.all(Char::isDigit)) {
                    finalQty.toString()
                } else {
                    trimmedDetail
                }
                val trimmedFloatNote = floatingNote.trim()
                val isAutoFloatNote = trimmedFloatNote.isEmpty() ||
                    Regex("^\\d+\\s*floating$", RegexOption.IGNORE_CASE).matches(trimmedFloatNote)
                val finalFloatNote = if (isAutoFloatNote) {
                    if (finalFloat > 0L) "$finalFloat Floating" else ""
                } else {
                    trimmedFloatNote
                }
                onSave(
                    SecondHandItem(
                        sizeCode = code.trim(),
                        quantity = finalQty,
                        floatingQty = finalFloat,
                        detailText = finalDetail,
                        floatingNote = finalFloatNote,
                        groupOrder = existing?.groupOrder ?: defaultOrder
                    ),
                    existing?.id
                )
                onDismiss()
            }) { Text("Save") }
        }
    )
}

@Composable
fun ScrapDialog(
    existing: ScrapItem?,
    monthLabel: String,
    defaultOrder: Long,
    onDismiss: () -> Unit,
    onSave: (ScrapItem, String?) -> Unit
) {
    var category by remember { mutableStateOf(existing?.categoryName ?: "") }
    var qty by remember { mutableStateOf((existing?.quantity ?: 0L).toString()) }
    var month by remember { mutableStateOf(existing?.monthLabel ?: monthLabel) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (existing == null) "Add Scrap Category" else "Edit ${existing.categoryName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = qty, onValueChange = { qty = it.filter(Char::isDigit) }, label = { Text("Quantity") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = month, onValueChange = { month = it }, label = { Text("Month Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(enabled = category.isNotBlank(), onClick = {
                onSave(
                    ScrapItem(
                        categoryName = category.trim(),
                        quantity = qty.toLongOrNull() ?: 0L,
                        monthLabel = month.trim().ifEmpty { BangiSeedData.REPORT_MONTH },
                        groupOrder = existing?.groupOrder ?: defaultOrder
                    ),
                    existing?.id
                )
                onDismiss()
            }) { Text("Save") }
        }
    )
}

@Composable
fun RiderDialog(
    existingSummary: RiderCumulativeSummary?,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (RiderDailySales, String?) -> Unit
) {
    val existingDay = existingSummary?.dayRecord
    val isExistingRider = existingSummary != null
    var addMode by remember { mutableStateOf(isExistingRider) }

    var name by remember { mutableStateOf(existingSummary?.riderName ?: "") }
    var date by remember { mutableStateOf(existingDay?.reportDate ?: defaultDate) }
    var dailySales by remember {
        mutableStateOf(existingDay?.dailySalesRm?.takeIf { it > 0.0 }?.toString()?.removeSuffix(".0").orEmpty())
    }
    var dailyJobs by remember { mutableStateOf((existingDay?.dailyBatteryJobs ?: 0L).toString()) }
    var period by remember {
        mutableStateOf(existingSummary?.monthlyPeriodLabel ?: ReportFormatter.monthPeriodLabel(defaultDate))
    }

    // Inputs represent delta (+ Add) when addMode is true, or day's exact saved value when addMode is false
    var extraInput by remember {
        mutableStateOf(if (!isExistingRider) "" else "")
    }
    var otherExtraInput by remember { mutableStateOf("") }
    var advanceInput by remember { mutableStateOf("") }
    var medicalInput by remember { mutableStateOf("") }
    var leaveInput by remember { mutableStateOf("") }
    var monthlyJobsInput by remember { mutableStateOf("") }

    fun resetFieldsForMode(toAddMode: Boolean) {
        addMode = toAddMode
        if (toAddMode) {
            extraInput = ""
            otherExtraInput = ""
            advanceInput = ""
            medicalInput = ""
            leaveInput = ""
            monthlyJobsInput = ""
        } else {
            extraInput = existingDay?.extraRm?.takeIf { it > 0.0 }?.toString()?.removeSuffix(".0").orEmpty()
            otherExtraInput = existingDay?.otherExtraRm?.takeIf { it > 0.0 }?.toString()?.removeSuffix(".0").orEmpty()
            advanceInput = existingDay?.advanceRm?.takeIf { it > 0.0 }?.toString()?.removeSuffix(".0").orEmpty()
            medicalInput = existingDay?.medicalRm?.takeIf { it > 0.0 }?.toString()?.removeSuffix(".0").orEmpty()
            leaveInput = existingDay?.leaveDays?.takeIf { it > 0L }?.toString().orEmpty()
            monthlyJobsInput = existingDay?.monthlyJobs?.takeIf { it > 0L }?.toString().orEmpty()
        }
    }

    val extraBase = existingSummary?.extraTotalRm ?: 0.0
    val otherExtraBase = existingSummary?.otherExtraTotalRm ?: 0.0
    val advanceBase = existingSummary?.advanceTotalRm ?: 0.0
    val medicalBase = existingSummary?.medicalTotalRm ?: 0.0
    val leaveBase = existingSummary?.leaveTotalDays ?: 0L
    val monthlyBase = existingSummary?.monthlyJobsTotal ?: 0L

    val extraVal = extraInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val otherExtraVal = otherExtraInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val advanceVal = advanceInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val medicalVal = medicalInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val leaveVal = leaveInput.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val monthlyVal = monthlyJobsInput.toLongOrNull()?.coerceAtLeast(0L) ?: 0L

    fun previewRm(currentTotal: Double, dayExisting: Double, inputVal: Double): String {
        return if (addMode) {
            if (inputVal > 0.0) "Total: ${ReportFormatter.formatRm(currentTotal)} → ${ReportFormatter.formatRm(currentTotal + inputVal)}"
            else "Current total: ${ReportFormatter.formatRm(currentTotal)}"
        } else {
            val newTotal = (currentTotal - dayExisting + inputVal).coerceAtLeast(0.0)
            "Month total: ${ReportFormatter.formatRm(newTotal)}"
        }
    }

    fun previewInt(currentTotal: Long, dayExisting: Long, inputVal: Long, unit: String): String {
        return if (addMode) {
            if (inputVal > 0L) "Total: $currentTotal → ${currentTotal + inputVal} $unit"
            else "Current total: $currentTotal $unit"
        } else {
            val newTotal = (currentTotal - dayExisting + inputVal).coerceAtLeast(0L)
            "Month total: $newTotal $unit"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                when {
                    !isExistingRider -> "Log New Rider"
                    addMode -> "Add / Log • ${existingSummary.riderName}"
                    else -> "Edit Day • ${existingSummary.riderName}"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isExistingRider) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = addMode,
                            onClick = { resetFieldsForMode(true) },
                            label = { Text("Add (+) to Total") },
                            modifier = Modifier.testTag("rider_mode_add_chip")
                        )
                        FilterChip(
                            selected = !addMode,
                            onClick = { resetFieldsForMode(false) },
                            label = { Text("Edit Day Entry") },
                            modifier = Modifier.testTag("rider_mode_edit_chip")
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Rider Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1.1f)
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Today Only (${ReportFormatter.formatDisplayDate(date)}) — resets to RM 0 tomorrow",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = dailySales,
                                onValueChange = { dailySales = it },
                                label = { Text("Daily Sales (RM)") },
                                placeholder = { Text("0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1.3f)
                            )
                            OutlinedTextField(
                                value = dailyJobs,
                                onValueChange = { dailyJobs = it.filter(Char::isDigit) },
                                label = { Text("Daily Jobs") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                HorizontalDivider()
                Text(
                    text = if (addMode) "Add to Running Monthly Totals (+)" else "Exact Entries Saved on ${ReportFormatter.formatDisplayDate(date)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = extraInput,
                        onValueChange = { extraInput = it },
                        label = { Text(if (addMode) "+ Extra (RM)" else "Extra (RM)") },
                        supportingText = { Text(previewRm(extraBase, existingDay?.extraRm ?: 0.0, extraVal), style = MaterialTheme.typography.labelSmall) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("rider_extra_input")
                    )
                    OutlinedTextField(
                        value = otherExtraInput,
                        onValueChange = { otherExtraInput = it },
                        label = { Text(if (addMode) "+ Other Extra" else "Other Extra") },
                        supportingText = { Text(previewRm(otherExtraBase, existingDay?.otherExtraRm ?: 0.0, otherExtraVal), style = MaterialTheme.typography.labelSmall) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("rider_other_extra_input")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = advanceInput,
                        onValueChange = { advanceInput = it },
                        label = { Text(if (addMode) "+ Advance" else "Advance (RM)") },
                        supportingText = { Text(previewRm(advanceBase, existingDay?.advanceRm ?: 0.0, advanceVal), style = MaterialTheme.typography.labelSmall) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("rider_advance_input")
                    )
                    OutlinedTextField(
                        value = medicalInput,
                        onValueChange = { medicalInput = it },
                        label = { Text(if (addMode) "+ Medical" else "Medical (RM)") },
                        supportingText = { Text(previewRm(medicalBase, existingDay?.medicalRm ?: 0.0, medicalVal), style = MaterialTheme.typography.labelSmall) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("rider_medical_input")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = leaveInput,
                        onValueChange = { leaveInput = it.filter(Char::isDigit) },
                        label = { Text(if (addMode) "+ Leave Days" else "Leave Days") },
                        supportingText = { Text(previewInt(leaveBase, existingDay?.leaveDays ?: 0L, leaveVal, "day"), style = MaterialTheme.typography.labelSmall) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("rider_leave_input")
                    )
                    OutlinedTextField(
                        value = monthlyJobsInput,
                        onValueChange = { monthlyJobsInput = it.filter(Char::isDigit) },
                        label = { Text(if (addMode) "+ Monthly Jobs" else "Monthly Jobs") },
                        supportingText = { Text(previewInt(monthlyBase, existingDay?.monthlyJobs ?: 0L, monthlyVal, "jobs"), style = MaterialTheme.typography.labelSmall) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("rider_monthly_jobs_input")
                    )
                }
                OutlinedTextField(
                    value = period,
                    onValueChange = { period = it },
                    label = { Text("Period Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(enabled = name.isNotBlank(), onClick = {
                val finalExtra = if (addMode) (existingDay?.extraRm ?: 0.0) + extraVal else extraVal
                val finalOtherExtra = if (addMode) (existingDay?.otherExtraRm ?: 0.0) + otherExtraVal else otherExtraVal
                val finalAdvance = if (addMode) (existingDay?.advanceRm ?: 0.0) + advanceVal else advanceVal
                val finalMedical = if (addMode) (existingDay?.medicalRm ?: 0.0) + medicalVal else medicalVal
                val finalLeave = if (addMode) (existingDay?.leaveDays ?: 0L) + leaveVal else leaveVal
                val finalMonthly = if (addMode) (existingDay?.monthlyJobs ?: 0L) + monthlyVal else monthlyVal

                onSave(
                    RiderDailySales(
                        riderProfileId = existingSummary?.riderProfileId.orEmpty(),
                        riderName = name.trim().uppercase(),
                        reportDate = date.trim().ifEmpty { defaultDate },
                        dailySalesRm = dailySales.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        extraRm = finalExtra,
                        otherExtraRm = finalOtherExtra,
                        advanceRm = finalAdvance,
                        medicalRm = finalMedical,
                        leaveDays = finalLeave,
                        dailyBatteryJobs = dailyJobs.toLongOrNull() ?: 0L,
                        monthlyJobs = finalMonthly,
                        monthlyPeriodLabel = period.trim().ifEmpty { ReportFormatter.monthPeriodLabel(defaultDate) }
                    ),
                    existingDay?.id?.takeIf { it.isNotBlank() }
                )
                onDismiss()
            }, modifier = Modifier.testTag("save_rider_button")) { Text(if (addMode) "Add & Save" else "Save") }
        }
    )
}

@Composable
fun MonthlyReportDialog(
    current: BranchSettings,
    onDismiss: () -> Unit,
    onSave: (BranchSettings) -> Unit
) {
    var branch by remember { mutableStateOf(current.branchName) }
    var date by remember { mutableStateOf(current.reportDate) }
    var month by remember { mutableStateOf(current.reportMonthLabel) }
    var batteries by remember { mutableStateOf(current.batteriesSold.toString()) }
    var warranty by remember { mutableStateOf(current.warrantyCount.toString()) }
    var freeWarranty by remember { mutableStateOf(current.freeWarrantyCount.toString()) }
    var jumpstart by remember { mutableStateOf(current.jumpstartCount.toString()) }
    var troubleshoot by remember { mutableStateOf(current.troubleshootCount.toString()) }
    var charging by remember { mutableStateOf(current.chargingCount.toString()) }
    var secondHand by remember { mutableStateOf(current.secondHandCount.toString()) }
    var noteTotal by remember { mutableStateOf(current.totalBatterySalesNote.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Branch & Monthly Report") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = branch, onValueChange = { branch = it }, label = { Text("Branch") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.weight(1.1f))
                }
                OutlinedTextField(value = month, onValueChange = { month = it }, label = { Text("Month Heading") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = batteries, onValueChange = { batteries = it.filter(Char::isDigit) }, label = { Text("Batteries") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = secondHand, onValueChange = { secondHand = it.filter(Char::isDigit) }, label = { Text("2nd-Hand") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = warranty, onValueChange = { warranty = it.filter(Char::isDigit) }, label = { Text("Warranty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = freeWarranty, onValueChange = { freeWarranty = it.filter(Char::isDigit) }, label = { Text("Free Warr.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = jumpstart, onValueChange = { jumpstart = it.filter(Char::isDigit) }, label = { Text("Jumpstart") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = troubleshoot, onValueChange = { troubleshoot = it.filter(Char::isDigit) }, label = { Text("Troubleshoot") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = charging, onValueChange = { charging = it.filter(Char::isDigit) }, label = { Text("Charging") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = noteTotal, onValueChange = { noteTotal = it.filter(Char::isDigit) }, label = { Text("Rider Total") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(onClick = {
                onSave(
                    current.copy(
                        branchName = branch.trim().ifEmpty { "MAIN BRANCH" },
                        reportDate = date.trim().ifEmpty { BangiSeedData.REPORT_DATE },
                        reportMonthLabel = month.trim().ifEmpty { BangiSeedData.REPORT_MONTH },
                        batteriesSold = batteries.toLongOrNull() ?: 0L,
                        warrantyCount = warranty.toLongOrNull() ?: 0L,
                        freeWarrantyCount = freeWarranty.toLongOrNull() ?: 0L,
                        jumpstartCount = jumpstart.toLongOrNull() ?: 0L,
                        troubleshootCount = troubleshoot.toLongOrNull() ?: 0L,
                        chargingCount = charging.toLongOrNull() ?: 0L,
                        secondHandCount = secondHand.toLongOrNull() ?: 0L,
                        totalBatterySalesNote = noteTotal.toLongOrNull() ?: 0L
                    )
                )
                onDismiss()
            }) { Text("Save") }
        }
    )
}
