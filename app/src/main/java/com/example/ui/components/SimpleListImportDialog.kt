package com.example.ui.components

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.NoteAlt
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
import androidx.compose.ui.unit.dp
import com.example.data.ParsedScrapRow
import com.example.data.ParsedSecondHandRow
import com.example.data.SimpleListImportParser
import com.example.ui.theme.CautionAmber100
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.ChargeEmerald100
import com.example.ui.theme.ChargeEmerald600
import com.example.util.ExcelExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SimpleListImportDialog(
    title: String,
    placeholderHint: String,
    isSecondHand: Boolean,
    onDismiss: () -> Unit,
    onConfirmSecondHand: (List<ParsedSecondHandRow>) -> Unit = {},
    onConfirmScrap: (List<ParsedScrapRow>) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var usePaste by remember { mutableStateOf(false) }
    var pasteText by remember { mutableStateOf("") }
    var sourceLabel by remember { mutableStateOf("") }
    var isParsing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var shRows by remember { mutableStateOf<List<ParsedSecondHandRow>>(emptyList()) }
    var scrapRows by remember { mutableStateOf<List<ParsedScrapRow>>(emptyList()) }

    fun parseText(label: String, text: String) {
        sourceLabel = label
        if (isSecondHand) {
            val parsed = SimpleListImportParser.parseSecondHandText(text)
            shRows = parsed
            errorMsg = if (parsed.isEmpty()) "No 2nd-hand items found. Example:\nNS40ZL : 2\nNS60L : 3 (Floating: 1)" else null
        } else {
            val parsed = SimpleListImportParser.parseScrapText(text)
            scrapRows = parsed
            errorMsg = if (parsed.isEmpty()) "No scrap items found. Example:\nS : 12\nM : 8\nL : 5" else null
        }
    }

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isParsing = true
        errorMsg = null
        scope.launch {
            val (name, text) = withContext(Dispatchers.IO) {
                SimpleListImportParser.readRawTextFromUri(context.contentResolver, uri)
            }
            if (text == null) {
                errorMsg = "Unable to read $name."
            } else {
                parseText(name, text)
            }
            isParsing = false
        }
    }

    val count = if (isSecondHand) shRows.size else scrapRows.size

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !usePaste,
                        onClick = { usePaste = false; errorMsg = null },
                        label = { Text("Upload File") },
                        leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = usePaste,
                        onClick = { usePaste = true; errorMsg = null },
                        label = { Text("Paste Note") },
                        leadingIcon = { Icon(Icons.Rounded.NoteAlt, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }

                if (!usePaste) {
                    OutlinedButton(
                        onClick = {
                            fileLauncher.launch(
                                arrayOf(
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    "text/csv",
                                    "text/plain",
                                    "*/*"
                                )
                            )
                        },
                        enabled = !isParsing,
                        modifier = Modifier.fillMaxWidth().testTag("simple_list_pick_file_button")
                    ) {
                        if (isParsing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reading file...")
                        } else {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (sourceLabel.isBlank()) "Choose Excel / Word / Note" else "Change: $sourceLabel")
                        }
                    }
                    TextButton(
                        onClick = {
                            if (isSecondHand) ExcelExportHelper.shareSecondHandTemplateCsv(context)
                            else ExcelExportHelper.shareScrapTemplateCsv(context)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("simple_list_export_template_button")
                    ) {
                        Icon(Icons.Rounded.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isSecondHand) "Export 2nd-Hand Excel Template (.csv)" else "Export Scrap Excel Template (.csv)")
                    }
                } else {
                    OutlinedTextField(
                        value = pasteText,
                        onValueChange = { pasteText = it; errorMsg = null },
                        placeholder = { Text(placeholderHint) },
                        minLines = 4,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().testTag("simple_list_paste_input")
                    )
                    Button(
                        onClick = { parseText("Pasted Note", pasteText) },
                        enabled = pasteText.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("simple_list_preview_button")
                    ) {
                        Text("Preview List")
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

                if (count > 0) {
                    HorizontalDivider()
                    Text(
                        text = "Preview ($count items — updates matching names or adds new)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ChargeEmerald600
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isSecondHand) {
                            itemsIndexed(shRows) { idx, row ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${row.sizeCode} : ${row.quantity}", style = MaterialTheme.typography.titleSmall)
                                            if (row.floatingQty > 0L || row.detailText.isNotBlank()) {
                                                Text(
                                                    text = buildList {
                                                        if (row.floatingQty > 0L) add("Floating: ${row.floatingQty}")
                                                        if (row.detailText.isNotBlank()) add(row.detailText)
                                                    }.joinToString(" • "),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(onClick = { shRows = shRows.filterIndexed { i, _ -> i != idx } }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove ${row.sizeCode}", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(scrapRows) { idx, row ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${row.categoryName} : ${row.quantity}",
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { scrapRows = scrapRows.filterIndexed { i, _ -> i != idx } }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove ${row.categoryName}", modifier = Modifier.size(18.dp))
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
                    if (isSecondHand) onConfirmSecondHand(shRows) else onConfirmScrap(scrapRows)
                    onDismiss()
                },
                enabled = count > 0 && !isParsing,
                modifier = Modifier.testTag("simple_list_confirm_button")
            ) {
                Text("Import ($count)")
            }
        }
    )
}
