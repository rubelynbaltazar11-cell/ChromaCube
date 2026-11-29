package com.example.ui.solves

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CsTimerTransferDialog(
    activeSessionName: String,
    onDismiss: () -> Unit,
    onBuildExportJson: suspend (onlyCurrentSession: Boolean) -> Result<Pair<String, Int>>,
    onImportRawText: suspend (rawText: String, mergeIntoCurrent: Boolean) -> Result<Pair<Int, Int>>,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var exportCurrentOnly by remember { mutableStateOf(false) }
    var mergeIntoCurrent by remember { mutableStateOf(false) }
    var pasteText by remember { mutableStateOf("") }
    var showPasteBox by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }

    val saveFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            onBuildExportJson(exportCurrentOnly)
                .onSuccess { (json, count) ->
                    val writeRes = withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(json.toByteArray(Charsets.UTF_8))
                                out.flush()
                            } ?: error("Unable to open destination file")
                        }
                    }
                    writeRes.onSuccess {
                        val msg = "Exported $count solve${if (count == 1) "" else "s"} in csTimer format"
                        statusText = msg
                        onShowMessage(msg)
                    }.onFailure { e ->
                        statusText = e.localizedMessage ?: "Failed to write csTimer export"
                    }
                }
                .onFailure { e ->
                    statusText = e.localizedMessage ?: "Failed to build csTimer export"
                }
            busy = false
        }
    }

    val openFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val readRes = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Unable to read selected file")
                }
            }
            readRes.onSuccess { raw ->
                onImportRawText(raw, mergeIntoCurrent)
                    .onSuccess { (solveCount, sessCount) ->
                        val msg = "Imported $solveCount solve${if (solveCount == 1) "" else "s"} across $sessCount session${if (sessCount == 1) "" else "s"}"
                        statusText = msg
                        onShowMessage(msg)
                        onDismiss()
                    }
                    .onFailure { e ->
                        statusText = e.localizedMessage ?: "Invalid csTimer file"
                    }
            }.onFailure { e ->
                statusText = e.localizedMessage ?: "Unable to read file"
            }
            busy = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "csTimer Export & Import",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Compatible with csTimer .txt / .json backups and CSV solve exports.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(
                    text = "Export Times",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Only '$activeSessionName'",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = exportCurrentOnly,
                        onCheckedChange = { exportCurrentOnly = it },
                    )
                }

                Button(
                    enabled = !busy,
                    onClick = {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                        saveFileLauncher.launch("cstimer_chromacube_$stamp.txt")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cstimer_export_file_button"),
                ) {
                    Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save csTimer Backup File")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            busy = true
                            scope.launch {
                                onBuildExportJson(exportCurrentOnly)
                                    .onSuccess { (json, count) ->
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("csTimer Backup", json))
                                        val msg = "Copied $count solve${if (count == 1) "" else "s"} (csTimer JSON)"
                                        statusText = msg
                                        onShowMessage(msg)
                                    }
                                    .onFailure { e -> statusText = e.localizedMessage }
                                busy = false
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cstimer_copy_json_button"),
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy JSON")
                    }
                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            busy = true
                            scope.launch {
                                onBuildExportJson(exportCurrentOnly)
                                    .onSuccess { (json, _) ->
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "ChromaCube csTimer Export")
                                            putExtra(Intent.EXTRA_TEXT, json)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share csTimer Export"))
                                    }
                                    .onFailure { e -> statusText = e.localizedMessage }
                                busy = false
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cstimer_share_json_button"),
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share")
                    }
                }

                HorizontalDivider()

                Text(
                    text = "Import from csTimer",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Merge into '$activeSessionName'",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = mergeIntoCurrent,
                        onCheckedChange = { mergeIntoCurrent = it },
                    )
                }

                Button(
                    enabled = !busy,
                    onClick = {
                        openFileLauncher.launch(
                            arrayOf("application/json", "text/plain", "text/csv", "*/*")
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cstimer_import_file_button"),
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Import csTimer File (.txt / .json / .csv)")
                }

                TextButton(
                    onClick = { showPasteBox = !showPasteBox },
                    modifier = Modifier.align(Alignment.Start),
                ) {
                    Text(if (showPasteBox) "Hide Paste Box" else "Or Paste csTimer JSON / CSV")
                }

                if (showPasteBox) {
                    OutlinedTextField(
                        value = pasteText,
                        onValueChange = { pasteText = it },
                        label = { Text("Paste csTimer JSON or CSV") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cstimer_paste_input"),
                    )
                    Button(
                        enabled = !busy && pasteText.isNotBlank(),
                        onClick = {
                            busy = true
                            scope.launch {
                                onImportRawText(pasteText, mergeIntoCurrent)
                                    .onSuccess { (solveCount, sessCount) ->
                                        val msg = "Imported $solveCount solve${if (solveCount == 1) "" else "s"} across $sessCount session${if (sessCount == 1) "" else "s"}"
                                        onShowMessage(msg)
                                        onDismiss()
                                    }
                                    .onFailure { e ->
                                        statusText = e.localizedMessage ?: "Could not parse csTimer text"
                                    }
                                busy = false
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cstimer_import_paste_button"),
                    ) {
                        Text("Import Pasted Data")
                    }
                }

                statusText?.let { msg ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}
