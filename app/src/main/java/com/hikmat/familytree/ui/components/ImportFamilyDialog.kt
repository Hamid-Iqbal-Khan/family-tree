package com.hikmat.familytree.ui.components

import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import com.hikmat.familytree.data.export.FamilyTreeExporter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.ByteArrayOutputStream
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportFamilyDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Unit,
    onError: (String) -> Unit = {},
    /** Contents of a file opened from another app (WhatsApp, Files…), if any. */
    initialFileText: String? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var jsonText by rememberSaveable { mutableStateOf("") }
    // A received file is kept out of the text box (multi-MB text fields are slow) and summarised.
    var fileText by remember(initialFileText) { mutableStateOf(initialFileText) }
    val source = fileText ?: jsonText
    // Preview: how many people the package contains, parsed off the main thread.
    val preview by produceState<Result<Int>?>(initialValue = null, source) {
        value = if (source.isBlank()) null else withContext(Dispatchers.Default) {
            runCatching { FamilyTreeExporter.parseImportJson(source).size }
        }
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Lets relatives import the .json file they received instead of copy-pasting its contents.
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val bytes = input.readBytesLimited(MAX_IMPORT_FILE_BYTES)
                        bytes?.toString(Charsets.UTF_8)
                    }
                }.getOrNull()
            }
            if (text != null) fileText = text
            else onError("Couldn't read that file (it may be larger than 5 MB or not a text file)")
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("import_family_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.FileDownload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Import Shared Family Records",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_import_button")) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Open the .json file a relative shared with you (or paste its contents). People you " +
                    "already have are updated, not duplicated.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = { pickFile.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pick_import_file_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Choose .json file…")
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (fileText != null) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth().testTag("import_file_summary")
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("File received", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { fileText = null }) { Text("Clear") }
                    }
                }
            } else OutlinedTextField(
                value = jsonText,
                onValueChange = { jsonText = it },
                placeholder = { Text("Paste {\"app\": \"FamilyTreeRecords\", ...} here") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .testTag("import_json_input"),
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
            )

            Spacer(modifier = Modifier.height(10.dp))
            preview?.let { result ->
                val (msg, isError) = result.fold(
                    onSuccess = { n -> "Ready to import $n ${if (n == 1) "person" else "people"}." to false },
                    onFailure = { e -> "This doesn't look like a Family Tree export: ${e.localizedMessage ?: "invalid"}" to true }
                )
                Text(
                    msg,
                    fontSize = 13.sp,
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("import_preview")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = { onImport(source) },
                enabled = preview?.isSuccess == true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("execute_import_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Import & Merge Records", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private const val MAX_IMPORT_FILE_BYTES = 5 * 1024 * 1024

/** Reads at most [limit] bytes; returns null if the stream is larger than that. */
private fun InputStream.readBytesLimited(limit: Int): ByteArray? {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    var total = 0
    while (true) {
        val n = read(buffer)
        if (n < 0) break
        total += n
        if (total > limit) return null
        out.write(buffer, 0, n)
    }
    return out.toByteArray()
}
