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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apktranslatorpro.ui.components.StudioBannerTone
import com.example.apktranslatorpro.ui.components.StudioCalloutBanner
import com.example.apktranslatorpro.ui.components.StudioEmptyState
import com.example.apktranslatorpro.ui.components.StudioMetricTile
import com.example.apktranslatorpro.ui.components.StudioSectionHeader
import com.example.apktranslatorpro.ui.components.UltraGlassCard
import com.example.apktranslatorpro.ui.components.UltraStatusPill
import com.example.apktranslatorpro.ui.viewmodel.BuildProcessUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusSuccess
import java.io.File

/**
 * Interactive XML Resource Editor for decompiled `res/values/strings.xml`, arrays, plurals,
 * layout XMLs, and AndroidManifest.xml inside the temporary Apktool cache directory.
 * Also supports bulk string key renaming with automatic `@string/` layout reference updates.
 */
@Composable
fun XmlEditorScreen(
    buildState: BuildProcessUiState,
    hasApkSelected: Boolean,
    onDecompileApkClick: () -> Unit,
    onSaveXmlFile: (File, String) -> Unit,
    onBulkRenameKeys: (oldKeyOrPrefix: String, newKeyOrPrefix: String, prefixMode: Boolean) -> Unit,
    onOpenXmlDiffComparison: () -> Unit = {},
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    val workspace = buildState.workspace
    val availableFiles = remember(workspace) {
        if (workspace == null) {
            emptyList()
        } else {
            (listOf(workspace.manifestFile) + workspace.resXmlFiles).distinctBy { it.absolutePath }
        }
    }

    var selectedFile by remember(availableFiles) {
        mutableStateOf(availableFiles.firstOrNull { it.name == "strings.xml" } ?: availableFiles.firstOrNull())
    }
    var xmlText by remember(selectedFile) {
        mutableStateOf(selectedFile?.takeIf { it.exists() }?.readText(Charsets.UTF_8) ?: "")
    }
    var oldPrefixOrKey by remember { mutableStateOf("") }
    var newPrefixOrKey by remember { mutableStateOf("") }
    var prefixMode by remember { mutableStateOf(true) }

    val clipboard = LocalClipboardManager.current
    var copiedXml by remember(xmlText) { mutableStateOf(false) }

    LaunchedEffect(buildState.lastBulkRenameResult, selectedFile) {
        val f = selectedFile
        if (f != null && f.exists()) {
            xmlText = f.readText(Charsets.UTF_8)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .testTag("xml_editor_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("xml_editor_back")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("XML Kaynak Düzenleyici", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = "strings, string-array, plurals ve layout XML dosyalarını önbellek dizinine kaydedin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (workspace != null) {
                        UltraStatusPill(text = "${availableFiles.size} XML", color = StatusSuccess)
                    }
                }
            }

            if (workspace == null) {
                item {
                    UltraGlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StudioEmptyState(
                                icon = Icons.Filled.FolderOpen,
                                title = "Decompile Çalışma Alanı Hazır Değil",
                                subtitle = "XML dosyalarını doğrudan önbellekte düzenlemek için seçili APK'yı Apktool çalışma dizinine çıkarın."
                            )
                            Button(
                                onClick = onDecompileApkClick,
                                enabled = hasApkSelected && !buildState.isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("xml_editor_decompile_button")
                            ) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (hasApkSelected) "APK'yı Decompile Et" else "Önce APK Seçin")
                            }
                        }
                    }
                }
            } else {
                item {
                    val lineCount = remember(xmlText) { if (xmlText.isEmpty()) 0 else xmlText.count { it == '\n' } + 1 }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioMetricTile(
                            label = "XML Dosyası",
                            value = "${availableFiles.size}",
                            icon = Icons.Filled.Code,
                            modifier = Modifier.weight(1f)
                        )
                        StudioMetricTile(
                            label = "Satır",
                            value = "$lineCount",
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        StudioMetricTile(
                            label = "Boyut",
                            value = "${xmlText.toByteArray(Charsets.UTF_8).size / 1024} KB",
                            accentColor = StatusSuccess,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    UltraGlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StudioSectionHeader(
                                icon = Icons.Filled.Code,
                                title = "Önbellekteki XML Dosyaları (${availableFiles.size})",
                                subtitle = selectedFile?.let { f ->
                                    runCatching { f.relativeTo(workspace.workDir).path }.getOrDefault(f.name)
                                } ?: "Dosya seçin",
                                trailing = {
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(xmlText))
                                            copiedXml = true
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (copiedXml) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                            contentDescription = "XML içeriğini kopyala",
                                            tint = if (copiedXml) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                availableFiles.forEach { file ->
                                    val rel = runCatching { file.relativeTo(workspace.workDir).path }.getOrDefault(file.name)
                                    FilterChip(
                                        selected = selectedFile?.absolutePath == file.absolutePath,
                                        onClick = {
                                            selectedFile = file
                                            xmlText = if (file.exists()) file.readText(Charsets.UTF_8) else ""
                                        },
                                        label = { Text(rel) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = xmlText,
                                onValueChange = { xmlText = it },
                                label = {
                                    Text(
                                        selectedFile?.let { f ->
                                            runCatching { f.relativeTo(workspace.workDir).path }.getOrDefault(f.name)
                                        } ?: "XML İçeriği"
                                    )
                                },
                                textStyle = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                ),
                                minLines = 12,
                                maxLines = 22,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("xml_editor_textfield")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        selectedFile?.let { onSaveXmlFile(it, xmlText) }
                                    },
                                    enabled = selectedFile != null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("save_xml_file_button")
                                ) {
                                    Icon(Icons.Filled.Save, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Önbelleğe Kaydet")
                                }
                                OutlinedButton(
                                    onClick = {
                                        selectedFile?.let { f ->
                                            xmlText = if (f.exists()) f.readText(Charsets.UTF_8) else ""
                                        }
                                    },
                                    enabled = selectedFile != null
                                ) {
                                    Text("Geri Al")
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenXmlDiffComparison,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("xml_editor_open_diff_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Orijinal ile Yan Yana XML Karşılaştır (Diff)")
                            }
                        }
                    }
                }

                item {
                    UltraGlassCard(
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bulk_rename_section")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StudioSectionHeader(
                                icon = Icons.Filled.DriveFileRenameOutline,
                                title = "Toplu String Anahtarı Yeniden Adlandırma",
                                subtitle = "strings.xml anahtarlarını ve layout XML @string/ referanslarını otomatik günceller",
                                accentColor = MaterialTheme.colorScheme.secondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Ön ek (Prefix) modu", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = prefixMode, onCheckedChange = { prefixMode = it })
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = oldPrefixOrKey,
                                    onValueChange = { oldPrefixOrKey = it },
                                    label = { Text(if (prefixMode) "Eski Ön Ek (örn: btn_)" else "Eski Anahtar") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bulk_rename_old_input")
                                )
                                OutlinedTextField(
                                    value = newPrefixOrKey,
                                    onValueChange = { newPrefixOrKey = it },
                                    label = { Text(if (prefixMode) "Yeni Ön Ek (örn: action_)" else "Yeni Anahtar") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bulk_rename_new_input")
                                )
                            }
                            Button(
                                onClick = { onBulkRenameKeys(oldPrefixOrKey, newPrefixOrKey, prefixMode) },
                                enabled = oldPrefixOrKey.isNotBlank() && newPrefixOrKey.isNotBlank() && !buildState.isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bulk_rename_execute_button")
                            ) {
                                Text("Anahtarları ve @string/ Referanslarını Güncelle")
                            }
                            buildState.lastBulkRenameResult?.let { res ->
                                StudioCalloutBanner(
                                    text = "Güncellenen anahtar: ${res.renamedResourceCount} • Güncellenen @string/ layout referansı: ${res.updatedLayoutReferences} • Dosyalar: ${res.modifiedFiles.joinToString()}",
                                    tone = StudioBannerTone.SUCCESS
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
