package com.example.apktranslatorpro.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.apktranslatorpro.core.apk.ApkRecoveryValidator
import com.example.apktranslatorpro.core.text.TranslationQualityTools
import com.example.apktranslatorpro.domain.model.ResourceCategory
import com.example.apktranslatorpro.domain.model.ResourceEntryItem
import com.example.apktranslatorpro.domain.model.ResourceKind
import com.example.apktranslatorpro.domain.model.TranslationOrigin
import com.example.apktranslatorpro.ui.components.StudioBannerTone
import com.example.apktranslatorpro.ui.components.StudioCalloutBanner
import com.example.apktranslatorpro.ui.components.StudioEmptyState
import com.example.apktranslatorpro.ui.components.UltraGlassCard
import com.example.apktranslatorpro.ui.components.UltraStatusPill
import com.example.apktranslatorpro.ui.viewmodel.MainUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.studioCodeBackground
import com.example.ui.theme.studioCodeBorderColor

private enum class PreviewFilter(val labelTr: String) {
    ALL("Tümü"),
    STRINGS("Metinler"),
    ARRAYS("Diziler"),
    PLURALS("Çoğullar"),
    TRANSLATED("Çevrilenler"),
    UNTRANSLATED("Çevrilmeyen"),
    MODIFIED("Düzenlenen"),
    LOCKED("Kilitli"),
    WARNINGS("Uyarılı")
}

private enum class PreviewMode(val labelTr: String) {
    LIST("Liste"),
    STRINGS_XML("strings.xml"),
    BINARY_XML("İkili XML")
}

@OptIn(ExperimentalMaterial3Api::class)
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
    val clipboard = LocalClipboardManager.current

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
        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = { Text("Çeviriyi Düzenle: ${current.key}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Orijinal (${current.originalText.length} krk):",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = { clipboard.setText(AnnotatedString(current.originalText)) }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Kopyala")
                        }
                    }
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
                    if (current.protectedTokens.isNotEmpty()) {
                        Text(
                            text = "Parametre Ekle (Dokun):",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            current.protectedTokens.forEach { tok ->
                                AssistChip(
                                    onClick = {
                                        editDraft = if (editDraft.isEmpty() || editDraft.endsWith(" ")) {
                                            "$editDraft$tok"
                                        } else {
                                            "$editDraft $tok"
                                        }
                                    },
                                    label = { Text(tok, fontFamily = JetBrainsMonoFontFamily) }
                                )
                            }
                        }
                    }
                    if (suggestions.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            suggestions.forEach { alt ->
                                AssistChip(onClick = { editDraft = alt }, label = { Text(alt, maxLines = 1) })
                            }
                        }
                    }
                    OutlinedTextField(
                        value = editDraft,
                        onValueChange = { editDraft = it },
                        label = { Text("Hedef Dil (${uiState.targetLanguage.displayNameTr}) • ${editDraft.length} krk") },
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                StudioEmptyState(
                    icon = Icons.Filled.Translate,
                    title = "Önizlenecek Kaynak Yok",
                    subtitle = "Çalışma Alanı sekmesinden bir APK seçtiğinizde çıkarılan string, string-array ve plurals kayıtları burada listelenir.",
                    modifier = Modifier.widthIn(max = 520.dp)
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
                    PreviewFilter.MODIFIED -> item.origin == TranslationOrigin.MANUAL_EDIT
                    PreviewFilter.LOCKED -> item.isLocked
                    PreviewFilter.WARNINGS -> item.translatedText.isNotBlank() &&
                        ApkRecoveryValidator.isOverlyLongTranslation(item.originalText, item.translatedText)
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
                .widthIn(max = 820.dp)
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
                        .height(48.dp)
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

                    if (filtered.isEmpty()) {
                        StudioEmptyState(
                            icon = Icons.Filled.Search,
                            title = "Eşleşen Kayıt Bulunamadı",
                            subtitle = "Arama sorgusunu veya aktif filtreleri değiştirerek tüm kaynakları görüntüleyebilirsiniz."
                        )
                    } else {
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
                }

                PreviewMode.STRINGS_XML -> {
                    val xmlText = remember(uiState.resources) { generateXmlPreview(true) }
                    XmlCodePreviewBox(
                        title = "Oluşturulan values-${uiState.targetLanguage.resourceFolderSuffix}/strings.xml",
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
                        title = "${uiState.selectedBinaryXmlPath} (AXML)",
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
    val accent = when {
        item.isLocked -> MaterialTheme.colorScheme.primary
        item.origin == TranslationOrigin.MANUAL_EDIT -> MaterialTheme.colorScheme.secondary
        item.translatedText.isNotBlank() -> StatusSuccess
        else -> MaterialTheme.colorScheme.outline
    }

    UltraGlassCard(
        accentColor = accent,
        onClick = onEditClick,
        modifier = Modifier.fillMaxWidth()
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    UltraStatusPill(text = item.kind.tagName, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "${item.key}${if (item.subKey.isNotEmpty()) " (${item.subKey})" else ""}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.previousTranslatedText.isNotBlank() && !item.isLocked) {
                        IconButton(
                            onClick = onRevert,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Önceki çeviriye dön",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleLock,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (item.isLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                            contentDescription = if (item.isLocked) "Kilidi aç" else "Çeviriyi kilitle",
                            tint = if (item.isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    UltraStatusPill(
                        text = if (qualityScore > 0) "${item.origin.labelTr} $qualityScore%" else item.origin.labelTr,
                        color = if (qualityScore >= 80) StatusSuccess else StatusInfo,
                        leadingIcon = Icons.Filled.Edit
                    )
                }
            }

            Text(
                text = item.originalText,
                style = MaterialTheme.typography.bodyMedium
            )

            if (item.translatedText.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
                    StudioCalloutBanner(
                        text = "Uzun çeviri (${item.translatedText.length} karakter) — buton/menü taşması kontrol edilmeli.",
                        tone = StudioBannerTone.WARNING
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
    val clipboard = LocalClipboardManager.current
    var copied by remember(xmlText) { mutableStateOf(false) }
    val lineCount = remember(xmlText) { if (xmlText.isEmpty()) 0 else xmlText.count { it == '\n' } + 1 }

    UltraGlassCard(
        accentColor = MaterialTheme.colorScheme.primary,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UltraStatusPill(text = "$lineCount satır", color = StatusInfo)
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(xmlText))
                            copied = true
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                            contentDescription = stringResource(R.string.action_copy_code),
                            tint = if (copied) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Surface(
                color = studioCodeBackground(),
                border = BorderStroke(1.dp, studioCodeBorderColor()),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp)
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
}
