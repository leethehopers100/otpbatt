package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ReportFormatter
import com.example.data.RiderProfile
import com.example.ui.theme.CautionAmber100
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.ChargeEmerald100
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.InfoSlateBlue
import com.example.ui.theme.LocalAppTemplatePalette
import com.example.ui.theme.MonoFontFamily
import com.example.util.ExcelExportHelper
import com.example.util.RiderAttendanceRecord
import com.example.util.RiderAttendanceStore
import java.util.Calendar
import java.util.Locale

private fun shiftYearMonth(ym: String, deltaMonths: Int): String {
    val parts = ym.split("-")
    val y = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
    val m = (parts.getOrNull(1)?.toIntOrNull() ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)) - 1
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, y)
        set(Calendar.MONTH, m)
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, deltaMonths)
    }
    return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

private fun formatYearMonthLabel(ym: String): String {
    val parts = ym.split("-")
    val y = parts.getOrNull(0)?.toIntOrNull() ?: return ym
    val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
    val monthNames = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val mLabel = monthNames.getOrNull(m.coerceIn(0, 11)) ?: "Jan"
    return "$mLabel $y"
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EmployerAttendanceTab(
    branchId: String,
    branchName: String,
    activeDate: String,
    riderProfiles: List<RiderProfile>
) {
    val context = LocalContext.current
    val tpl = LocalAppTemplatePalette.current
    val version by RiderAttendanceStore.version.collectAsStateWithLifecycle()

    var selectedYearMonth by remember(activeDate) {
        mutableStateOf(activeDate.take(7).ifBlank { ReportFormatter.todayIsoDate().take(7) })
    }
    var selectedRiderFilter by remember { mutableStateOf<String?>(null) }
    var editingRecord by remember { mutableStateOf<RiderAttendanceRecord?>(null) }
    var deletingRecord by remember { mutableStateOf<RiderAttendanceRecord?>(null) }
    var showShareDialog by remember { mutableStateOf(false) }

    val monthRecords = remember(version, branchId, selectedYearMonth) {
        RiderAttendanceStore.getForBranchAndMonth(context, branchId, selectedYearMonth)
    }
    val riderNames = remember(riderProfiles, monthRecords) {
        (riderProfiles.map { it.name.trim().uppercase() } + monthRecords.map { it.riderName.trim().uppercase() })
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }
    val filteredRecords = remember(monthRecords, selectedRiderFilter) {
        if (selectedRiderFilter == null) monthRecords
        else monthRecords.filter { it.riderName.trim().equals(selectedRiderFilter, ignoreCase = true) }
    }

    val totalShifts = filteredRecords.size
    val totalMinutes = remember(filteredRecords) {
        filteredRecords.sumOf { RiderAttendanceStore.computeDurationMinutes(it) }
    }
    val onDutyCount = remember(filteredRecords) {
        filteredRecords.count { it.isOpen }
    }
    val monthLabel = remember(selectedYearMonth) { formatYearMonthLabel(selectedYearMonth) }

    val perRiderStats = remember(filteredRecords) {
        filteredRecords.groupBy { it.riderName.trim().uppercase() }
            .map { (name, list) ->
                Triple(
                    name,
                    list.size,
                    list.sumOf { RiderAttendanceStore.computeDurationMinutes(it) }
                )
            }
            .sortedBy { it.first }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 820.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { selectedYearMonth = shiftYearMonth(selectedYearMonth, -1) }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = monthLabel,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Employer-only attendance log",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { selectedYearMonth = shiftYearMonth(selectedYearMonth, 1) }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                    }
                }
            }
        }

        // Hero summary card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.linearGradient(listOf(tpl.heroStart, tpl.heroMid, tpl.heroEnd)),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "WORKING HOURS SUMMARY",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        if (onDutyCount > 0) {
                            Surface(
                                color = ChargeEmerald100.copy(alpha = 0.9f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "$onDutyCount On Duty",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ChargeEmerald600,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = RiderAttendanceStore.formatDuration(totalMinutes),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color.White
                    )
                    Text(
                        text = "$totalShifts shift(s) recorded in $monthLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }
        }

        // Action buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showShareDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("attendance_share_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        ExcelExportHelper.shareAttendanceReportCsv(
                            context = context,
                            branchName = branchName,
                            monthLabel = monthLabel.replace(" ", "_"),
                            records = filteredRecords
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("attendance_export_excel_button")
                ) {
                    Icon(Icons.Rounded.TableView, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Excel", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = {
                        val defaultName = selectedRiderFilter
                            ?: riderProfiles.firstOrNull()?.name
                            ?: ""
                        val defaultProfileId = riderProfiles.firstOrNull {
                            it.name.equals(defaultName, ignoreCase = true)
                        }?.id.orEmpty()
                        editingRecord = RiderAttendanceRecord(
                            branchId = branchId,
                            riderProfileId = defaultProfileId,
                            riderName = defaultName,
                            date = activeDate.ifBlank { ReportFormatter.todayIsoDate() },
                            clockInTime = RiderAttendanceStore.currentTimeHm(),
                            clockOutTime = ""
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("attendance_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", maxLines = 1)
                }
            }
        }

        // Rider filter chips
        if (riderNames.isNotEmpty()) {
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedRiderFilter == null,
                        onClick = { selectedRiderFilter = null },
                        label = { Text("All Riders") }
                    )
                    riderNames.forEach { name ->
                        FilterChip(
                            selected = selectedRiderFilter.equals(name, ignoreCase = true),
                            onClick = {
                                selectedRiderFilter = if (selectedRiderFilter.equals(name, ignoreCase = true)) null else name
                            },
                            label = { Text(name) }
                        )
                    }
                }
            }
        }

        // Per-rider totals card
        if (perRiderStats.isNotEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Rider Totals ($monthLabel)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        perRiderStats.forEach { (name, shifts, mins) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$name • $shifts shift(s)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = RiderAttendanceStore.formatDuration(mins),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = InfoSlateBlue
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filteredRecords.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AccessTime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No working hours recorded",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "Clock-in and clock-out times entered when riders toggle Working ON/OFF appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredRecords, key = { it.id }) { rec ->
                val durMins = RiderAttendanceStore.computeDurationMinutes(rec)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (rec.isOpen) ChargeEmerald600.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = rec.riderName.ifBlank { "Rider" },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    StatusPill(
                                        text = if (rec.isOpen) "On Duty" else RiderAttendanceStore.formatDuration(durMins),
                                        containerColor = if (rec.isOpen) ChargeEmerald100 else CautionAmber100,
                                        contentColor = if (rec.isOpen) ChargeEmerald600 else CautionAmber600
                                    )
                                }
                                Text(
                                    text = ReportFormatter.formatDisplayDate(rec.date),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = { editingRecord = rec }) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Edit attendance record",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { deletingRecord = rec }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete attendance record",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Clock In", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (rec.clockInTime.isNotBlank()) RiderAttendanceStore.formatTime12h(rec.clockInTime) else "—",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = ChargeEmerald600
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Clock Out", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (rec.clockOutTime.isNotBlank()) RiderAttendanceStore.formatTime12h(rec.clockOutTime) else "Still Working",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (rec.isOpen) CautionAmber600 else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (rec.note.isNotBlank()) {
                            Text(
                                text = rec.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    editingRecord?.let { rec ->
        EditAttendanceDialog(
            record = rec,
            riderProfiles = riderProfiles,
            onDismiss = { editingRecord = null },
            onSave = { updated ->
                RiderAttendanceStore.saveRecord(context, updated)
                editingRecord = null
                Toast.makeText(context, "Attendance saved", Toast.LENGTH_SHORT).show()
            }
        )
    }

    deletingRecord?.let { rec ->
        AlertDialog(
            onDismissRequest = { deletingRecord = null },
            title = { Text("Delete Attendance Record?") },
            text = { Text("Remove ${rec.riderName}'s working hours entry on ${ReportFormatter.formatDisplayDate(rec.date)}?") },
            dismissButton = {
                TextButton(onClick = { deletingRecord = null }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        RiderAttendanceStore.delete(context, rec.id)
                        deletingRecord = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            }
        )
    }

    if (showShareDialog) {
        val reportText = remember(branchName, monthLabel, filteredRecords) {
            RiderAttendanceStore.buildAttendanceReportNote(branchName, monthLabel, filteredRecords)
        }
        ShareReportDialog(
            reportText = reportText,
            onDismiss = { showShareDialog = false },
            onCopied = {
                showShareDialog = false
                Toast.makeText(context, "Working hours report copied", Toast.LENGTH_SHORT).show()
            },
            onExportExcel = {
                ExcelExportHelper.shareAttendanceReportCsv(
                    context = context,
                    branchName = branchName,
                    monthLabel = monthLabel.replace(" ", "_"),
                    records = filteredRecords
                )
            },
            title = "Working Hours Report",
            subtitle = monthLabel
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditAttendanceDialog(
    record: RiderAttendanceRecord,
    riderProfiles: List<RiderProfile>,
    onDismiss: () -> Unit,
    onSave: (RiderAttendanceRecord) -> Unit
) {
    var riderName by remember(record.id) { mutableStateOf(record.riderName) }
    var riderProfileId by remember(record.id) { mutableStateOf(record.riderProfileId) }
    var date by remember(record.id) { mutableStateOf(record.date) }
    var clockIn by remember(record.id) { mutableStateOf(record.clockInTime) }
    var clockOut by remember(record.id) { mutableStateOf(record.clockOutTime) }
    var note by remember(record.id) { mutableStateOf(record.note) }
    var pickingField by remember { mutableStateOf<String?>(null) } // "in" or "out"

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (record.clockInTime.isBlank() && record.clockOutTime.isBlank()) "Add Shift" else "Edit Working Hours") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (riderProfiles.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        riderProfiles.forEach { p ->
                            FilterChip(
                                selected = riderName.equals(p.name, ignoreCase = true),
                                onClick = {
                                    riderName = p.name
                                    riderProfileId = p.id
                                },
                                label = { Text(p.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = riderName,
                    onValueChange = { riderName = it },
                    label = { Text("Rider Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { pickingField = "in" },
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Clock In", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = if (clockIn.isNotBlank()) RiderAttendanceStore.formatTime12h(clockIn) else "Set",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily)
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { pickingField = "out" },
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Clock Out", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = if (clockOut.isNotBlank()) RiderAttendanceStore.formatTime12h(clockOut) else "On Duty",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily)
                            )
                        }
                    }
                }
                if (clockOut.isNotBlank()) {
                    TextButton(onClick = { clockOut = "" }) {
                        Text("Clear Clock Out (mark On Duty)")
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                enabled = riderName.isNotBlank() && date.matches(Regex("\\d{4}-\\d{2}-\\d{2}")),
                onClick = {
                    onSave(
                        record.copy(
                            riderName = riderName.trim(),
                            riderProfileId = riderProfileId,
                            date = date.trim(),
                            clockInTime = clockIn,
                            clockOutTime = clockOut,
                            note = note.trim()
                        )
                    )
                }
            ) {
                Text("Save")
            }
        }
    )

    pickingField?.let { field ->
        val initialHm = if (field == "in") clockIn.ifBlank { RiderAttendanceStore.currentTimeHm() }
        else clockOut.ifBlank { RiderAttendanceStore.currentTimeHm() }
        val (initH, initM) = RiderAttendanceStore.parseHm(initialHm)
        val pickerState = rememberTimePickerState(initialHour = initH, initialMinute = initM, is24Hour = false)
        AlertDialog(
            onDismissRequest = { pickingField = null },
            title = { Text(if (field == "in") "Select Clock-In Time" else "Select Clock-Out Time") },
            text = { TimePicker(state = pickerState) },
            dismissButton = {
                TextButton(onClick = { pickingField = null }) { Text("Cancel") }
            },
            confirmButton = {
                Button(onClick = {
                    val hm = String.format(Locale.US, "%02d:%02d", pickerState.hour, pickerState.minute)
                    if (field == "in") clockIn = hm else clockOut = hm
                    pickingField = null
                }) {
                    Text("Set Time")
                }
            }
        )
    }
}
