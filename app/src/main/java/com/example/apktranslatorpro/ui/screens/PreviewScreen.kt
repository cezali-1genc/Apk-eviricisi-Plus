package com.example.apktranslatorpro.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.apktranslatorpro.core.apk.ApkRecoveryValidator
import com.example.apktranslatorpro.core.text.PlaceholderProtector
import com.example.apktranslatorpro.core.text.TranslationProtectionConfig
import com.example.apktranslatorpro.core.text.TranslationQualityTools
import com.example.apktranslatorpro.domain.model.ResourceCategory
import com.example.apktranslatorpro.domain.model.ResourceEntryItem
import com.example.apktranslatorpro.domain.model.ResourceKind
import com.example.apktranslatorpro.domain.model.TranslationOrigin
import com.example.apktranslatorpro.ui.viewmodel.MainUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusWarning

private enum class PreviewFilter(val labelTr: String) {
    ALL("Tümü"),
    STRINGS("Metinler"),
    ARRAYS("Diziler"),
    PLURALS("Çoğullar"),
    TRANSLATED("Çevrilenler"),
    UNTRANSLATED("Çevrilmeyen")
}

private enum class PreviewMode(val labelTr: String) {
    LIST("Liste"),
    STRINGS_XML("strings.xml"),
    BINARY_XML("İkili XML")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PreviewScreen(
    uiState: MainUiState,
    generateXmlPreview: (Boolean) -> String,
    onEditTranslation: (uniqueKey: String, newText: String) -> Unit,
    onToggleLockEntry: (uniqueKey: String) -> Unit = {},
    onRevertEntry: (uniqueKey: String) -> Unit = {},
    onSearchAndReplace: (find: String, replace: String, matchCase: Boolean) -> Unit = { _, _, _ -> },
    onAutoSpellFixClick: () -> Unit = {},
    onTranslateMissingClick: (onlyKey: String?) -> Unit = {},
    onExportReportUri: (Uri, String) -> Unit = { _, _ -> },
    onOpenSideBySideXmlDiff: () -> Unit = {},
    onSelectBinaryXml: (entryPath: String) -> Unit,
    onRebuildWithEditsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(PreviewFilter.ALL) }
    var selectedCategory by remember { mutableStateOf<ResourceCategory?>(null) }
    var viewMode by remember { mutableStateOf(PreviewMode.LIST) }
    var editingItem by remember { mutableStateOf<ResourceEntryItem?>(null) }
    var editDraft by remember { mutableStateOf("") }
    var xmlDropdownExpanded by remember { mutableStateOf(false) }
    var showSearchReplaceDialog by remember { mutableStateOf(false) }
    var pendingExportFormat by remember { mutableStateOf("json") }

    val exportDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        if (uri != null) onExportReportUri(uri, pendingExportFormat)
    }

    if (showSearchReplaceDialog) {
        SearchAndReplaceDialog(
            onDismiss = { showSearchReplaceDialog = false },
            onApply = onSearchAndReplace
        )
    }

    editingItem?.let { current ->
        val suggestions = remember(current) { TranslationQualityTools.suggestAlternatives(current) }
        val validationConfig = remember { TranslationProtectionConfig(excludeTechnicalTerms = false) }
        val expectedTokens = remember(current.originalText, current.protectedTokens) {
            (current.protectedTokens + PlaceholderProtector.extractTokens(current.originalText, validationConfig)).distinct()
        }
        val missingTokens = remember(editDraft, expectedTokens) {
            expectedTokens.filter { token -> !editDraft.contains(token) }
        }
        AlertDialog(
            onDismissRequest = { editingItem = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 24.dp),
            title = { Text("Çeviriyi Düzenle: ${current.key}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Orijinal:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = current.originalText,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    if (expectedTokens.isNotEmpty()) {
                        Text(
                            text = "Korunan parametreler: ${expectedTokens.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (missingTokens.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("missing_placeholder_warning")
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Eksik yer tutucu / etiket tespit edildi: ${missingTokens.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                TextButton(
                                    onClick = {
                                        editDraft = PlaceholderProtector.repairMissingPlaceholders(
                                            current.originalText,
                                            editDraft,
                                            validationConfig
                                        )
                                    },
                                    modifier = Modifier.testTag("restore_placeholders_button")
                                ) {
                                    Text("Eksik Yer Tutucuları Geri Yükle")
                                }
                            }
                        }
                    }
                    if (suggestions.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            suggestions.forEach { alt ->
                                AssistChip(onClick = { editDraft = alt }, label = { Text(alt, maxLines = 1) })
                            }
                        }
                    }
                    OutlinedTextField(
                        value = editDraft,
                        onValueChange = { editDraft = it },
                        label = { Text("Hedef Dil (${uiState.targetLanguage.displayNameTr})") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_translation_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditTranslation(current.uniqueKey, editDraft)
                        editingItem = null
                    },
                    modifier = Modifier.testTag("save_translation_edit_button")
                ) {
                    Text("Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingItem = null }) {
                    Text("İptal")
                }
            }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (uiState.resources.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.Translate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Text(
                    text = "Önizlenecek Kaynak Yok",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Çalışma Alanı sekmesinden bir APK seçtiğinizde çıkarılan string, string-array ve plurals kayıtları burada listelenir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Box
        }

        val filtered = remember(uiState.resources, searchQuery, filter, selectedCategory) {
            val q = searchQuery.trim().lowercase()
            uiState.resources.filter { item ->
                val matchesFilter = when (filter) {
                    PreviewFilter.ALL -> true
                    PreviewFilter.STRINGS -> item.kind == ResourceKind.STRING
                    PreviewFilter.ARRAYS -> item.kind == ResourceKind.STRING_ARRAY
                    PreviewFilter.PLURALS -> item.kind == ResourceKind.PLURALS
                    PreviewFilter.TRANSLATED -> item.translatedText.isNotBlank()
                    PreviewFilter.UNTRANSLATED -> item.isTranslatable && item.translatedText.isBlank()
                }
                val matchesCat = selectedCategory == null ||
                    TranslationQualityTools.classifyCategory(item.key, item.originalText) == selectedCategory
                val matchesSearch = q.isEmpty() ||
                    item.key.lowercase().contains(q) ||
                    item.originalText.lowercase().contains(q) ||
                    item.translatedText.lowercase().contains(q)
                matchesFilter && matchesCat && matchesSearch
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 800.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                PreviewMode.entries.forEachIndexed { idx, mode ->
                    SegmentedButton(
                        selected = viewMode == mode,
                        onClick = { viewMode = mode },
                        shape = SegmentedButtonDefaults.itemShape(idx, PreviewMode.entries.size),
                        modifier = Modifier.testTag("preview_mode_${mode.name.lowercase()}")
                    ) {
                        Text(mode.labelTr, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (uiState.resources.any { it.origin == TranslationOrigin.MANUAL_EDIT }) {
                Button(
                    onClick = onRebuildWithEditsClick,
                    enabled = !uiState.isRunning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rebuild_with_edits_button")
                ) {
                    Icon(Icons.Filled.Build, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Düzenlenen Metinlerle APK'yı Yeniden Paketle & İmzala")
                }
            }

            when (viewMode) {
                PreviewMode.LIST -> {
                    PreviewToolsPanel(
                        resources = uiState.resources,
                        selectedCategory = selectedCategory,
                        onSelectCategory = { selectedCategory = it },
                        onOpenSearchReplace = { showSearchReplaceDialog = true },
                        onAutoSpellFixClick = onAutoSpellFixClick,
                        onTranslateUntranslatedClick = { onTranslateMissingClick(null) },
                        onExportFormatClick = { fmt ->
                            pendingExportFormat = fmt
                            exportDocLauncher.launch("translations.$fmt")
                        },
                        onOpenSideBySideXmlDiff = onOpenSideBySideXmlDiff
                    )

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        placeholder = { Text("Anahtar veya metin ara...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preview_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PreviewFilter.entries.forEach { f ->
                            FilterChip(
                                selected = filter == f,
                                onClick = { filter = f },
                                label = { Text(f.labelTr) }
                            )
                        }
                    }

                    Text(
                        text = "${filtered.size} kayıt gösteriliyor (Toplam ${uiState.resources.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filtered.take(400), key = { it.uniqueKey }) { item ->
                            ResourcePreviewCard(
                                item = item,
                                isTargetRtl = uiState.targetLanguage.isRtl,
                                onEditClick = {
                                    if (!item.isLocked) {
                                        editDraft = item.translatedText.ifBlank { item.originalText }
                                        editingItem = item
                                    }
                                },
                                onToggleLock = { onToggleLockEntry(item.uniqueKey) },
                                onRevert = { onRevertEntry(item.uniqueKey) }
                            )
                        }
                    }
                }

                PreviewMode.STRINGS_XML -> {
                    val xmlText = remember(uiState.resources) { generateXmlPreview(true) }
                    XmlCodePreviewBox(
                        title = "Oluşturulan values-${uiState.targetLanguage.resourceFolderSuffix}/strings.xml Önizlemesi",
                        xmlText = xmlText,
                        modifier = Modifier.weight(1f)
                    )
                }

                PreviewMode.BINARY_XML -> {
                    val xmlEntries = uiState.apkMetadata?.binaryXmlFiles.orEmpty()
                        .ifEmpty { listOf("AndroidManifest.xml") }
                    ExposedDropdownMenuBox(
                        expanded = xmlDropdownExpanded,
                        onExpandedChange = { xmlDropdownExpanded = it },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = uiState.selectedBinaryXmlPath,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("İkili XML Dosyası (${xmlEntries.size})") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = xmlDropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("binary_xml_selector")
                        )
                        ExposedDropdownMenu(
                            expanded = xmlDropdownExpanded,
                            onDismissRequest = { xmlDropdownExpanded = false }
                        ) {
                            xmlEntries.take(80).forEach { entryPath ->
                                DropdownMenuItem(
                                    text = { Text(entryPath, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    onClick = {
                                        xmlDropdownExpanded = false
                                        onSelectBinaryXml(entryPath)
                                    }
                                )
                            }
                        }
                    }

                    val displayedXml = uiState.selectedBinaryXmlPreview.ifBlank {
                        uiState.apkMetadata?.manifestXmlPreview ?: "İkili XML verisi yok."
                    }
                    XmlCodePreviewBox(
                        title = "${uiState.selectedBinaryXmlPath} (İkili AXML Çözümlemesi)",
                        xmlText = displayedXml,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ResourcePreviewCard(
    item: ResourceEntryItem,
    isTargetRtl: Boolean,
    onEditClick: () -> Unit,
    onToggleLock: () -> Unit,
    onRevert: () -> Unit
) {
    val qualityScore = remember(item.translatedText, item.originalText) {
        TranslationQualityTools.scoreTranslation(item)
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEditClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${item.kind.tagName}: ${item.key}${if (item.subKey.isNotEmpty()) " (${item.subKey})" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.previousTranslatedText.isNotBlank() && !item.isLocked) {
                        IconButton(onClick = onRevert) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Önceki çeviriye dön", modifier = Modifier.height(16.dp))
                        }
                    }
                    IconButton(onClick = onToggleLock) {
                        Icon(
                            imageVector = if (item.isLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                            contentDescription = if (item.isLocked) "Kilidi aç" else "Çeviriyi kilitle",
                            tint = if (item.isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.height(16.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Düzenle", modifier = Modifier.height(12.dp))
                            Text(
                                text = if (qualityScore > 0) "${item.origin.labelTr} ($qualityScore%)" else item.origin.labelTr,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            Text(
                text = item.originalText,
                style = MaterialTheme.typography.bodyMedium
            )

            if (item.translatedText.isNotBlank()) {
                HorizontalDivider()
                val dir = if (isTargetRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                CompositionLocalProvider(LocalLayoutDirection provides dir) {
                    Text(
                        text = item.translatedText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (ApkRecoveryValidator.isOverlyLongTranslation(item.originalText, item.translatedText)) {
                    Text(
                        text = "Uyarı: Uzun çeviri (${item.translatedText.length} karakter) — buton/menü taşması kontrol edilmeli.",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusWarning
                    )
                }
            }
        }
    }
}

@Composable
private fun XmlCodePreviewBox(
    title: String,
    xmlText: String,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(text = title, style = MaterialTheme.typography.titleMedium)
            }
            HorizontalDivider()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
            ) {
                Text(
                    text = xmlText,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}
