package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ParsedStockRow
import com.example.data.ReportFormatter
import com.example.data.StockImportMode
import com.example.data.StockImportParser
import com.example.ui.theme.CautionAmber100
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.ChargeEmerald100
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.InfoSlateBlue
import com.example.ui.theme.InfoSlateBlue100
import com.example.util.ExcelExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun StockImportDialog(
    branchName: String = "",
    activeDate: String = ReportFormatter.todayIsoDate(),
    onDismiss: () -> Unit,
    onConfirmImport: (rows: List<ParsedStockRow>, mode: StockImportMode, sourceLabel: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var usePasteTab by remember { mutableStateOf(false) }
    var pastedText by remember { mutableStateOf("") }
    var sourceLabel by remember { mutableStateOf("") }
    var parsedRows by remember { mutableStateOf<List<ParsedStockRow>>(emptyList()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isParsing by remember { mutableStateOf(false) }

    val groupedRows = remember(parsedRows) {
        parsedRows.groupBy { it.groupName.ifBlank { "GENERAL" } }
    }

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isParsing = true
        errorMsg = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                StockImportParser.parseStockOnlyFromUri(context.contentResolver, uri)
            }
            sourceLabel = result.sourceLabel
            parsedRows = result.rows
            errorMsg = result.error
            isParsing = false
        }
    }

    fun shareParsedStockList() {
        val text = buildString {
            appendLine("*${branchName.uppercase().ifBlank { "BRANCH" }} Stock List — ${ReportFormatter.formatDisplayDate(activeDate)}*")
            appendLine()
            groupedRows.forEach { (group, items) ->
                val groupSum = items.sumOf { it.quantity }
                appendLine("*$group* ($groupSum)")
                items.forEach { item ->
                    val pricePart = item.unitPriceRm?.let { " [${ReportFormatter.formatRm(it)}]" } ?: ""
                    appendLine("- ${item.variantName}: ${item.quantity}$pricePart")
                }
                appendLine()
            }
            appendLine("*Total Stock: ${parsedRows.sumOf { it.quantity }} units*")
        }.trimEnd()

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Stock List"))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.UploadFile,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text("Upload Stock List")
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !usePasteTab,
                        onClick = { usePasteTab = false; errorMsg = null },
                        label = { Text("Upload File") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("import_tab_file")
                    )
                    FilterChip(
                        selected = usePasteTab,
                        onClick = { usePasteTab = true; errorMsg = null },
                        label = { Text("Paste List") },
                        leadingIcon = {
                            Icon(Icons.Rounded.NoteAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("import_tab_paste")
                    )
                }

                if (!usePasteTab) {
                    Surface(
                        color = InfoSlateBlue100.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Stock List Only (.xlsx / .csv / .docx / .txt)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = InfoSlateBlue
                            )
                            Text(
                                text = "Reads battery categories accurately (e.g. NS40ZL, NS60L, DIN55) from sheets, columns, or WhatsApp stock notes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            documentLauncher.launch(
                                arrayOf(
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    "text/csv",
                                    "text/comma-separated-values",
                                    "text/tab-separated-values",
                                    "text/plain",
                                    "*/*"
                                )
                            )
                        },
                        enabled = !isParsing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_stock_file_button")
                    ) {
                        if (isParsing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reading file...")
                        } else {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (sourceLabel.isBlank()) "Choose Stock File" else "Change: $sourceLabel")
                        }
                    }

                    TextButton(
                        onClick = { ExcelExportHelper.shareStockTemplateCsv(context, branchName) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_stock_template_button")
                    ) {
                        Icon(Icons.Rounded.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export Excel Template (.csv)")
                    }
                } else {
                    OutlinedTextField(
                        value = pastedText,
                        onValueChange = { pastedText = it; errorMsg = null },
                        label = { Text("Paste stock list") },
                        placeholder = { Text("*NS40ZL*\nAMARON GO - 2\n*DIN55*\nCENTURY - 1") },
                        minLines = 4,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("paste_stock_note_input")
                    )
                    Button(
                        onClick = {
                            val result = StockImportParser.parseStockOnlyTextNoteResult("Pasted Stock List", pastedText)
                            sourceLabel = result.sourceLabel
                            parsedRows = result.rows
                            errorMsg = result.error
                        },
                        enabled = pastedText.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("parse_pasted_note_button")
                    ) {
                        Text("Preview by Category")
                    }
                }

                if (errorMsg != null) {
                    Surface(
                        color = CautionAmber100,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = CautionAmber600,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (parsedRows.isNotEmpty()) {
                    HorizontalDivider()
                    Surface(
                        color = CautionAmber100,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_exact_sync_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                tint = CautionAmber600,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Stock sync only: Replaces current stock list to match these ${groupedRows.size} categories. Jobs, sales & riders are not affected.",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = CautionAmber600
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${groupedRows.size} categories • ${parsedRows.size} SKUs (${parsedRows.sumOf { it.quantity }})",
                            style = MaterialTheme.typography.labelLarge,
                            color = ChargeEmerald600,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = ::shareParsedStockList,
                            modifier = Modifier.testTag("share_parsed_stock_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share stock list", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share")
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        groupedRows.forEach { (group, rowsInGroup) ->
                            item(key = "hdr_$group") {
                                Surface(
                                    color = InfoSlateBlue100.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = group,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = InfoSlateBlue
                                        )
                                        Text(
                                            text = "${rowsInGroup.size} SKU • ${rowsInGroup.sumOf { it.quantity }} units",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InfoSlateBlue
                                        )
                                    }
                                }
                            }
                            items(rowsInGroup, key = { it.id }) { row ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, top = 4.dp, bottom = 4.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = row.variantName,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                StatusPill(
                                                    text = "Qty ${row.quantity}",
                                                    containerColor = ChargeEmerald100,
                                                    contentColor = ChargeEmerald600
                                                )
                                                row.unitPriceRm?.let { p ->
                                                    StatusPill(
                                                        text = ReportFormatter.formatRm(p),
                                                        containerColor = InfoSlateBlue100,
                                                        contentColor = InfoSlateBlue
                                                    )
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = { parsedRows = parsedRows.filterNot { it.id == row.id } }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove ${row.variantName}",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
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
                    val label = sourceLabel.ifBlank { "Stock Upload" }
                    onConfirmImport(parsedRows, StockImportMode.SET_QTY, label)
                    onDismiss()
                },
                enabled = parsedRows.isNotEmpty() && !isParsing,
                modifier = Modifier.testTag("confirm_import_stock_button")
            ) {
                Text("Sync Stock (${parsedRows.size})")
            }
        }
    )
}
