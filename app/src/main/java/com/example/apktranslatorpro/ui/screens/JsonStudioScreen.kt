package com.example.apktranslatorpro.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apktranslatorpro.ui.components.UltraGlassCard
import com.example.apktranslatorpro.ui.components.UltraStatusPill
import com.example.apktranslatorpro.ui.viewmodel.BuildProcessUiState
import com.example.apktranslatorpro.ui.viewmodel.MainUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener
import java.io.File

data class JsonValidationReport(
    val isValid: Boolean,
    val summary: String,
    val errorDetail: String? = null
)

object JsonStudioHelper {
    fun validate(raw: String): JsonValidationReport {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return JsonValidationReport(false, "Boş içerik", "JSON içeriği boş.")
        }
        return try {
            when (val parsed = JSONTokener(trimmed).nextValue()) {
                is JSONObject -> JsonValidationReport(true, "Geçerli JSON Nesnesi (${parsed.length()} anahtar)")
                is JSONArray -> JsonValidationReport(true, "Geçerli JSON Dizisi (${parsed.length()} öğe)")
                else -> JsonValidationReport(false, "Kök JSON değil", "Kök değer { } veya [ ] olmalıdır.")
            }
        } catch (ex: JSONException) {
            JsonValidationReport(false, "Sözdizimi Hatası", ex.message ?: "Geçersiz JSON")
        }
    }

    fun formatPretty(raw: String, indentSpaces: Int = 2): Result<String> = runCatching {
        val trimmed = raw.trim()
        when (val parsed = JSONTokener(trimmed).nextValue()) {
            is JSONObject -> parsed.toString(indentSpaces)
            is JSONArray -> parsed.toString(indentSpaces)
            else -> throw IllegalArgumentException("Kök JSON nesne veya dizi değil.")
        }
    }

    fun minify(raw: String): Result<String> = runCatching {
        val trimmed = raw.trim()
        when (val parsed = JSONTokener(trimmed).nextValue()) {
            is JSONObject -> parsed.toString()
            is JSONArray -> parsed.toString()
            else -> throw IllegalArgumentException("Kök JSON nesne veya dizi değil.")
        }
    }

    fun searchMatchingLines(raw: String, query: String): List<Pair<Int, String>> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return raw.lines().mapIndexedNotNull { idx, line ->
            if (line.lowercase().contains(q)) (idx + 1) to line.trim() else null
        }
    }

    fun buildSimpleDiff(before: String, after: String): List<String> {
        val oldLines = before.lines()
        val newLines = after.lines()
        val max = maxOf(oldLines.size, newLines.size).coerceAtMost(200)
        val diffs = mutableListOf<String>()
        for (i in 0 until max) {
            val o = oldLines.getOrNull(i)
            val n = newLines.getOrNull(i)
            if (o != n) {
                if (o != null) diffs.add("- ${i + 1}: $o")
                if (n != null) diffs.add("+ ${i + 1}: $n")
            }
        }
        return diffs
    }
}

@Composable
fun JsonStudioScreen(
    uiState: MainUiState,
    buildState: BuildProcessUiState,
    onDecompileApk: () -> Unit,
    onStageJsonReplacement: (entryPath: String, bytes: ByteArray, label: String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    val jsonFiles = remember(buildState.workspace) {
        buildState.workspace?.workDir?.walkTopDown()
            ?.filter { it.isFile && it.extension.equals("json", ignoreCase = true) }
            ?.take(40)
            ?.toList()
            .orEmpty()
    }

    val defaultJsonSample = remember {
        """
        {
          "app": "APK Translator Pro",
          "engine": "Infinity Ultra Max",
          "localization": {
            "preservePlaceholders": true,
            "supportedSchemes": ["v1", "v2", "v3"]
          }
        }
        """.trimIndent()
    }

    var selectedFile by remember(jsonFiles) { mutableStateOf<File?>(jsonFiles.firstOrNull()) }
    var originalContent by remember(selectedFile) {
        mutableStateOf(selectedFile?.takeIf { it.exists() }?.readText(Charsets.UTF_8) ?: defaultJsonSample)
    }
    var jsonContent by remember(selectedFile) { mutableStateOf(originalContent) }
    var searchKey by remember { mutableStateOf("") }
    var actionNote by remember { mutableStateOf<String?>(null) }

    val validation = remember(jsonContent) { JsonStudioHelper.validate(jsonContent) }
    val matchingLines = remember(jsonContent, searchKey) { JsonStudioHelper.searchMatchingLines(jsonContent, searchKey) }
    val diffLines = remember(originalContent, jsonContent) { JsonStudioHelper.buildSimpleDiff(originalContent, jsonContent) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .testTag("json_studio_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onBackClick, modifier = Modifier.testTag("json_studio_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                    Column {
                        Text("JSON Studio", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "APK assets/res JSON doğrulama, biçimlendirme, küçültme, arama ve diff",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                UltraGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (jsonFiles.isNotEmpty()) {
                            Text("APK İçindeki JSON Dosyaları (${jsonFiles.size})", style = MaterialTheme.typography.titleSmall)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                jsonFiles.forEach { file ->
                                    FilterChip(
                                        selected = selectedFile?.absolutePath == file.absolutePath,
                                        onClick = {
                                            selectedFile = file
                                            val text = file.readText(Charsets.UTF_8)
                                            originalContent = text
                                            jsonContent = text
                                        },
                                        label = { Text(file.name) }
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "APK JSON taraması için decompile çalıştırabilir veya aşağıya doğrudan JSON yapıştırabilirsiniz.",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                if (uiState.selectedApkUri != null) {
                                    OutlinedButton(onClick = onDecompileApk, enabled = !buildState.isBusy) {
                                        Text("APK Tara")
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UltraStatusPill(
                                text = validation.summary,
                                color = if (validation.isValid) StatusSuccess else StatusError
                            )
                            Icon(
                                imageVector = if (validation.isValid) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = if (validation.isValid) StatusSuccess else StatusError
                            )
                        }

                        if (!validation.errorDetail.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = validation.errorDetail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    JsonStudioHelper.formatPretty(jsonContent)
                                        .onSuccess { jsonContent = it; actionNote = "JSON 2 boşlukla biçimlendirildi." }
                                        .onFailure { actionNote = "Biçimlendirilemedi: ${it.message}" }
                                },
                                modifier = Modifier.weight(1f).testTag("json_format_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.FormatAlignLeft, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Biçimlendir")
                            }
                            OutlinedButton(
                                onClick = {
                                    JsonStudioHelper.minify(jsonContent)
                                        .onSuccess { jsonContent = it; actionNote = "JSON küçültüldü (Minify)." }
                                        .onFailure { actionNote = "Küçültülemedi: ${it.message}" }
                                },
                                modifier = Modifier.weight(1f).testTag("json_minify_button")
                            ) {
                                Icon(Icons.Filled.Compress, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Küçült")
                            }
                        }

                        OutlinedTextField(
                            value = searchKey,
                            onValueChange = { searchKey = it },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            label = { Text("JSON Anahtar / Değer Ara") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("json_search_input")
                        )

                        if (matchingLines.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Eşleşen Satırlar (${matchingLines.size}):", style = MaterialTheme.typography.labelMedium)
                                    matchingLines.take(8).forEach { (lineNo, text) ->
                                        Text("Satır $lineNo: $text", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = jsonContent,
                            onValueChange = { jsonContent = it },
                            label = { Text(selectedFile?.name ?: "JSON Düzenleyici") },
                            textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp),
                            minLines = 10,
                            maxLines = 22,
                            modifier = Modifier.fillMaxWidth().testTag("json_editor_input")
                        )

                        if (!actionNote.isNullOrBlank()) {
                            Text(actionNote ?: "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }

                        val workspaceDir = buildState.workspace?.workDir
                        val activeEntryPath = remember(selectedFile, workspaceDir) {
                            val file = selectedFile
                            if (file != null && workspaceDir != null) {
                                runCatching { file.relativeTo(workspaceDir).invariantSeparatorsPath }.getOrNull()
                            } else null
                        }

                        Button(
                            onClick = {
                                val targetPath = activeEntryPath ?: "assets/${selectedFile?.name ?: "studio_config.json"}"
                                onStageJsonReplacement(targetPath, jsonContent.toByteArray(Charsets.UTF_8), selectedFile?.name ?: "JSON")
                                actionNote = "$targetPath APK paketleme kuyruğuna eklendi."
                            },
                            enabled = validation.isValid && uiState.apkMetadata != null,
                            modifier = Modifier.fillMaxWidth().testTag("json_stage_button")
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Değiştirilmiş JSON'u APK Kuyruğuna Ekle")
                        }
                    }
                }
            }

            if (diffLines.isNotEmpty()) {
                item {
                    UltraGlassCard(
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.DataObject, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text("Önce / Sonra JSON Diff (${diffLines.size} satır)", style = MaterialTheme.typography.titleSmall)
                            }
                            HorizontalDivider()
                            diffLines.take(40).forEach { line ->
                                Text(
                                    text = line,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (line.startsWith("+")) StatusSuccess else StatusError
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
