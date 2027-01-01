package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BranchSettings
import com.example.data.DailyJob
import com.example.data.JobType
import com.example.data.StockItem
import com.example.data.WarrantyClaim
import com.example.ui.AiSupportViewModel
import com.example.ui.theme.CautionAmber100
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.ChargeEmerald100
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.InfoSlateBlue
import com.example.ui.theme.InfoSlateBlue100
import com.example.ui.theme.ScrapCrimson100
import com.example.ui.theme.ScrapCrimson600
import com.example.util.AppDiagnosticsLog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSupportScreen(
    viewModel: AiSupportViewModel,
    branch: BranchSettings,
    activeDate: String,
    branchJobs: List<DailyJob>,
    stockItems: List<StockItem>,
    warrantyClaims: List<WarrantyClaim>,
    isAppLocked: Boolean,
    onRepairMonthlyCounters: (BranchSettings) -> Unit,
    onRepairBlankDates: (List<DailyJob>) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    val monthPrefix = activeDate.take(7)
    val monthJobs = remember(branchJobs, monthPrefix) {
        branchJobs.filter { it.date.startsWith(monthPrefix) }
    }
    val expectedBat = remember(monthJobs) { monthJobs.filter { it.parsedJobType == JobType.BATTERY }.sumOf { it.quantity } }
    val expectedSec = remember(monthJobs) { monthJobs.filter { it.parsedJobType == JobType.SECOND_HAND }.sumOf { it.quantity } }
    val expectedWar = remember(monthJobs) { monthJobs.filter { it.parsedJobType == JobType.WARRANTY }.sumOf { it.quantity } }
    val expectedFreeWar = remember(monthJobs) { monthJobs.filter { it.parsedJobType == JobType.FREE_WARRANTY }.sumOf { it.quantity } }
    val expectedJump = remember(monthJobs) { monthJobs.filter { it.parsedJobType == JobType.JUMPSTART }.sumOf { it.quantity } }
    val expectedFix = remember(monthJobs) { monthJobs.filter { it.parsedJobType == JobType.TROUBLESHOOT }.sumOf { it.quantity } }
    val expectedChg = remember(monthJobs) { monthJobs.filter { it.parsedJobType == JobType.CHARGING }.sumOf { it.quantity } }

    val counterMismatch = branch.batteriesSold != expectedBat ||
        branch.secondHandCount != expectedSec ||
        branch.warrantyCount != expectedWar ||
        branch.freeWarrantyCount != expectedFreeWar ||
        branch.jumpstartCount != expectedJump ||
        branch.troubleshootCount != expectedFix ||
        branch.chargingCount != expectedChg

    val blankDateJobs = remember(branchJobs) { branchJobs.filter { it.date.isBlank() } }
    val negativeStockCount = remember(stockItems) { stockItems.count { it.quantity < 0L } }

    val diagnosticSnapshot = remember(
        branch, activeDate, branchJobs.size, stockItems.size, warrantyClaims.size,
        isAppLocked, counterMismatch, blankDateJobs.size, negativeStockCount
    ) {
        buildString {
            appendLine("Branch: ${branch.branchName}, Active Date: $activeDate, Month: ${branch.reportMonthLabel}")
            appendLine("App Lock Active: $isAppLocked")
            appendLine("Total Jobs: ${branchJobs.size} (Current Month: ${monthJobs.size})")
            appendLine("Stock SKUs: ${stockItems.size}, Negative Stock Count: $negativeStockCount")
            appendLine("Warranty Claims: ${warrantyClaims.size}")
            appendLine("Blank Date Jobs: ${blankDateJobs.size}")
            appendLine("Monthly Counters -> Bat:${branch.batteriesSold}(exp $expectedBat), 2nd:${branch.secondHandCount}(exp $expectedSec), War:${branch.warrantyCount}(exp $expectedWar), FreeWar:${branch.freeWarrantyCount}(exp $expectedFreeWar), Jump:${branch.jumpstartCount}(exp $expectedJump), Fix:${branch.troubleshootCount}(exp $expectedFix), Chg:${branch.chargingCount}(exp $expectedChg)")
            appendLine("Recent Runtime Errors:")
            appendLine(AppDiagnosticsLog.formatForPrompt())
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(maxOf(0, messages.size + 1))
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.systemBars,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ai_support_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "AI Help & Diagnostics",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    if (messages.isNotEmpty()) {
                        IconButton(onClick = { viewModel.clearChat() }, modifier = Modifier.testTag("ai_support_clear_button")) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear chat")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Honest capability notice
                    item {
                        Surface(
                            color = InfoSlateBlue100.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = InfoSlateBlue, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "AI can diagnose errors, answer questions (Malay/English), and run safe data auto-repairs immediately. Compiled APK code fixes still require rebuilding the app (Android & Play policy forbid live code patching).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Live Health Check & Safe Auto-Repair Card
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val allGood = !counterMismatch && blankDateJobs.isEmpty() && negativeStockCount == 0
                                    Icon(
                                        imageVector = if (allGood) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                        contentDescription = null,
                                        tint = if (allGood) ChargeEmerald600 else CautionAmber600,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (allGood) "System Data Looks Healthy" else "Data Check Found Items to Repair",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                Text(
                                    text = "Jobs: ${branchJobs.size} • Stock SKUs: ${stockItems.size} • Claims: ${warrantyClaims.size} • Logged Errors: ${AppDiagnosticsLog.getRecentEvents().size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (counterMismatch) {
                                    OutlinedButton(
                                        onClick = {
                                            onRepairMonthlyCounters(
                                                branch.copy(
                                                    batteriesSold = expectedBat,
                                                    secondHandCount = expectedSec,
                                                    warrantyCount = expectedWar,
                                                    freeWarrantyCount = expectedFreeWar,
                                                    jumpstartCount = expectedJump,
                                                    troubleshootCount = expectedFix,
                                                    chargingCount = expectedChg,
                                                    totalBatterySalesNote = expectedBat + expectedSec
                                                )
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ai_repair_monthly_button")
                                    ) {
                                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Auto-Fix: Sync Monthly Counters from Jobs")
                                    }
                                }
                                if (blankDateJobs.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { onRepairBlankDates(blankDateJobs) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ai_repair_dates_button")
                                    ) {
                                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Auto-Fix: Fill ${blankDateJobs.size} Blank Job Dates")
                                    }
                                }
                            }
                        }
                    }

                    // Chat messages
                    items(messages, key = { it.id }) { msg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                color = when {
                                    msg.isError -> ScrapCrimson100
                                    msg.isUser -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.widthIn(max = 320.dp)
                            ) {
                                if (msg.text.isEmpty() && !msg.isUser) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                        Text("Diagnosing...", style = MaterialTheme.typography.bodySmall)
                                    }
                                } else {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (msg.isError) ScrapCrimson600 else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Isolated Input Bar so typing never recomposes the message list
                AiChatInputBar(
                    isGenerating = isGenerating,
                    onSend = { text -> viewModel.sendQuestion(text, diagnosticSnapshot) }
                )
            }
        }
    }
}

@Composable
private fun AiChatInputBar(
    isGenerating: Boolean,
    onSend: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }

    fun submit() {
        val clean = input.trim()
        if (clean.isNotEmpty() && !isGenerating) {
            input = ""
            onSend(clean)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = {
                    Text(
                        text = "Ask a question or describe a bug...",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = false,
                minLines = 1,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = { submit() }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_support_input")
            )
            Button(
                onClick = { submit() },
                enabled = input.isNotBlank() && !isGenerating,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .heightIn(min = 52.dp)
                    .testTag("ai_support_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send question",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
