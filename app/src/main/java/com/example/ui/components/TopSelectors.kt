package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import com.example.data.BranchSettings
import com.example.data.ReportFormatter
import com.example.data.RiderProfile
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveDateBar(
    activeDate: String,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    val haptics = LocalHapticFeedback.current
    val animatedOffsetX by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "date_slide_offset"
    )
    val dragProgress = (abs(animatedOffsetX) / 36f).coerceIn(0f, 1f)
    val prevHighlight = animatedOffsetX > 10f
    val nextHighlight = animatedOffsetX < -10f
    val prevTint by animateColorAsState(
        targetValue = if (prevHighlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "date_prev_tint"
    )
    val nextTint by animateColorAsState(
        targetValue = if (nextHighlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "date_next_tint"
    )
    val currentOnPrev by rememberUpdatedState(onPreviousDay)
    val currentOnNext by rememberUpdatedState(onNextDay)
    val swipeThresholdPx = with(LocalDensity.current) { 48.dp.toPx() }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp)
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .graphicsLayer {
                translationX = animatedOffsetX
                val scale = 1f - (dragProgress * 0.025f)
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(swipeThresholdPx) {
                var totalDrag = 0f
                var hapticFired = false
                detectHorizontalDragGestures(
                    onDragStart = {
                        totalDrag = 0f
                        hapticFired = false
                    },
                    onDragEnd = {
                        when {
                            totalDrag <= -swipeThresholdPx -> currentOnNext()
                            totalDrag >= swipeThresholdPx -> currentOnPrev()
                        }
                        dragOffsetPx = 0f
                        totalDrag = 0f
                        hapticFired = false
                    },
                    onDragCancel = {
                        dragOffsetPx = 0f
                        totalDrag = 0f
                        hapticFired = false
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        totalDrag += dragAmount
                        if (!hapticFired && abs(totalDrag) >= swipeThresholdPx) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            hapticFired = true
                        }
                        dragOffsetPx = (totalDrag * 0.30f).coerceIn(-40f, 40f)
                    }
                )
            }
            .testTag("active_date_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPreviousDay,
                modifier = Modifier
                    .graphicsLayer {
                        val s = if (prevHighlight) 1.18f else 1f
                        scaleX = s
                        scaleY = s
                    }
                    .testTag("date_prev_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Previous day",
                    tint = prevTint
                )
            }

            AnimatedContent(
                targetState = activeDate,
                transitionSpec = {
                    val forward = targetState >= initialState
                    val slideIn = slideInHorizontally(
                        animationSpec = tween(260, easing = FastOutSlowInEasing)
                    ) { fullWidth -> if (forward) fullWidth / 2 else -fullWidth / 2 }
                    val slideOut = slideOutHorizontally(
                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                    ) { fullWidth -> if (forward) -fullWidth / 2 else fullWidth / 2 }
                    (slideIn + fadeIn(tween(220))) togetherWith (slideOut + fadeOut(tween(180)))
                },
                label = "date_text_slide",
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clipToBounds()
                    .clickable { showPicker = true }
                    .testTag("date_picker_trigger")
            ) { dateToDisplay ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Change date",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = ReportFormatter.formatDisplayDate(dateToDisplay),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            IconButton(
                onClick = onNextDay,
                modifier = Modifier
                    .graphicsLayer {
                        val s = if (nextHighlight) 1.18f else 1f
                        scaleX = s
                        scaleY = s
                    }
                    .testTag("date_next_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Next day",
                    tint = nextTint
                )
            }
        }
    }

    if (showPicker) {
        val initialMillis = remember(activeDate) {
            ReportFormatter.isoDateToEpochMillis(activeDate)
        }
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            onSelectDate(ReportFormatter.epochMillisToIsoDate(millis))
                        }
                        showPicker = false
                    },
                    modifier = Modifier.testTag("date_picker_confirm")
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
fun BranchManagerDialog(
    branches: List<BranchSettings>,
    activeBranchId: String,
    activeDate: String,
    onDismiss: () -> Unit,
    onSelectBranch: (String) -> Unit,
    onAddBranch: (String) -> Unit,
    onRenameBranch: (BranchSettings, String) -> Unit,
    onDeleteBranch: (BranchSettings) -> Unit
) {
    var newBranchName by remember { mutableStateOf("") }
    var editingBranch by remember { mutableStateOf<BranchSettings?>(null) }
    var editNameText by remember { mutableStateOf("") }
    var deletingBranch by remember { mutableStateOf<BranchSettings?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Store, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Branches")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Switch branch or add another depot outlet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                branches.forEach { b ->
                    val selected = b.id == activeBranchId
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onSelectBranch(b.id)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Active branch",
                                    tint = ChargeEmerald600,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = b.branchName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${b.reportMonthLabel} • ${b.totalMonthlyServices} services",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                editingBranch = b
                                editNameText = b.branchName
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Rename ${b.branchName}", modifier = Modifier.size(18.dp))
                            }
                            if (branches.size > 1) {
                                IconButton(onClick = { deletingBranch = b }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${b.branchName}", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                Text("Add New Branch", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newBranchName,
                        onValueChange = { newBranchName = it },
                        placeholder = { Text("e.g. KAJANG") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_branch_name_input")
                    )
                    Button(
                        enabled = newBranchName.isNotBlank(),
                        onClick = {
                            onAddBranch(newBranchName.trim().uppercase())
                            newBranchName = ""
                            onDismiss()
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_branch_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
                Text(
                    text = "New branches start on ${ReportFormatter.formatDisplayDate(activeDate)} with separate stock, jobs & riders.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )

    if (editingBranch != null) {
        val target = editingBranch!!
        AlertDialog(
            onDismissRequest = { editingBranch = null },
            shape = RoundedCornerShape(20.dp),
            title = { Text("Rename Branch") },
            text = {
                OutlinedTextField(
                    value = editNameText,
                    onValueChange = { editNameText = it },
                    label = { Text("Branch Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = { TextButton(onClick = { editingBranch = null }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    enabled = editNameText.isNotBlank(),
                    onClick = {
                        onRenameBranch(target, editNameText.trim().uppercase())
                        editingBranch = null
                    }
                ) { Text("Save") }
            }
        )
    }

    if (deletingBranch != null) {
        val target = deletingBranch!!
        AlertDialog(
            onDismissRequest = { deletingBranch = null },
            shape = RoundedCornerShape(20.dp),
            title = { Text("Remove ${target.branchName}?") },
            text = { Text("This removes the branch from your switcher. Records inside other branches remain untouched.") },
            dismissButton = { TextButton(onClick = { deletingBranch = null }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBranch(target)
                        deletingBranch = null
                    }
                ) { Text("Remove") }
            }
        )
    }
}

@Composable
fun ManageRidersDialog(
    profiles: List<RiderProfile>,
    branchName: String,
    onDismiss: () -> Unit,
    onAddRider: (String) -> Unit,
    onRenameRider: (RiderProfile, String) -> Unit,
    onDeleteRider: (RiderProfile) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var editingProfile by remember { mutableStateOf<RiderProfile?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deletingProfile by remember { mutableStateOf<RiderProfile?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("$branchName Riders")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Add, rename, or remove riders. Renaming automatically updates matching jobs & daily sales.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (profiles.isEmpty()) {
                    Text(
                        text = "No riders added yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    profiles.forEach { p ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = {
                                    editingProfile = p
                                    renameText = p.name
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Rename ${p.name}", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { deletingProfile = p }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove ${p.name}", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        placeholder = { Text("New rider name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("new_rider_profile_input")
                    )
                    Button(
                        enabled = newName.isNotBlank(),
                        onClick = {
                            onAddRider(newName.trim().uppercase())
                            newName = ""
                        },
                        modifier = Modifier.height(48.dp).testTag("add_rider_profile_button")
                    ) {
                        Text("Add")
                    }
                }
            }
        },
        confirmButton = {
            OutlinedButton(onClick = onDismiss) { Text("Done") }
        }
    )

    if (editingProfile != null) {
        val target = editingProfile!!
        AlertDialog(
            onDismissRequest = { editingProfile = null },
            shape = RoundedCornerShape(20.dp),
            title = { Text("Rename Rider") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Rider Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = { TextButton(onClick = { editingProfile = null }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    enabled = renameText.isNotBlank(),
                    onClick = {
                        onRenameRider(target, renameText.trim().uppercase())
                        editingProfile = null
                    }
                ) { Text("Save") }
            }
        )
    }

    if (deletingProfile != null) {
        val target = deletingProfile!!
        AlertDialog(
            onDismissRequest = { deletingProfile = null },
            shape = RoundedCornerShape(20.dp),
            title = { Text("Remove ${target.name}?") },
            text = { Text("This removes ${target.name} from the rider roster and clears their daily rider sales entries in this branch.") },
            dismissButton = { TextButton(onClick = { deletingProfile = null }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRider(target)
                        deletingProfile = null
                    }
                ) { Text("Remove") }
            }
        )
    }
}
