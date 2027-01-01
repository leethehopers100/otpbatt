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
import com.example.data.ParsedWarrantyRow
import com.example.data.SimpleListImportParser
import com.example.data.WarrantyImportParser
import com.example.ui.theme.CautionAmber100
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.ChargeEmerald600
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WarrantyImportDialog(
    defaultDate: String,
    onDismiss: () -> Unit,
    onConfirmImport: (List<ParsedWarrantyRow>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var usePaste by remember { mutableStateOf(false) }
    var pasteText by remember { mutableStateOf("") }
    var sourceLabel by remember { mutableStateOf("") }
    var isParsing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var rows by remember { mutableStateOf<List<ParsedWarrantyRow>>(emptyList()) }

    fun parse(label: String, text: String) {
        sourceLabel = label
        val parsed = WarrantyImportParser.parseText(text, defaultDate)
        rows = parsed
        errorMsg = if (parsed.isEmpty()) {
            "No warranty claims found. Paste a shared Warranty Note or upload Excel/Word/CSV.\nExample:\nIN PROGRESS\n1. NS40ZL AMARON GO (Supplier Claim)\n   VAB1234 • 012-3456789\n   Supplier: AMARON HQ"
        } else null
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
                parse(name, text)
            }
            isParsing = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Import Warranty Claims")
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
                        modifier = Modifier.fillMaxWidth().testTag("warranty_import_pick_file")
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
                } else {
                    OutlinedTextField(
                        value = pasteText,
                        onValueChange = { pasteText = it; errorMsg = null },
                        placeholder = { Text("Paste warranty note or CSV rows...") },
                        minLines = 4,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().testTag("warranty_import_paste_input")
                    )
                    Button(
                        onClick = { parse("Pasted Note", pasteText) },
                        enabled = pasteText.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("warranty_import_preview_button")
                    ) {
                        Text("Preview Claims")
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

                if (rows.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = "Preview (${rows.size} claim(s) ready to import)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ChargeEmerald600
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(rows) { idx, row ->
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
                                        Text(
                                            text = "${row.batterySize} ${row.brandModel}".trim(),
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = buildList {
                                                add(row.status.label)
                                                if (row.customerPlate.isNotBlank()) add(row.customerPlate)
                                                if (row.supplier.isNotBlank()) add(row.supplier)
                                            }.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { rows = rows.filterIndexed { i, _ -> i != idx } }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove row", modifier = Modifier.size(18.dp))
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
                    onConfirmImport(rows)
                    onDismiss()
                },
                enabled = rows.isNotEmpty() && !isParsing,
                modifier = Modifier.testTag("warranty_import_confirm_button")
            ) {
                Text("Import (${rows.size})")
            }
        }
    )
}
