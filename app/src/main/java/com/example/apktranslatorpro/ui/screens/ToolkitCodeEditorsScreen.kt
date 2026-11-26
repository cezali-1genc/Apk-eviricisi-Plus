package com.example.apktranslatorpro.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apktranslatorpro.ui.components.SmaliSyntaxHighlighter
import com.example.apktranslatorpro.ui.components.StudioBannerTone
import com.example.apktranslatorpro.ui.components.StudioCalloutBanner
import com.example.apktranslatorpro.ui.components.StudioCodeBox
import com.example.apktranslatorpro.ui.components.StudioEmptyState
import com.example.apktranslatorpro.ui.components.StudioMetricTile
import com.example.apktranslatorpro.ui.components.StudioSectionHeader
import com.example.apktranslatorpro.ui.components.UltraGlassCard
import com.example.apktranslatorpro.ui.components.UltraStatusPill
import com.example.apktranslatorpro.ui.viewmodel.BuildProcessUiState
import com.example.apktranslatorpro.ui.viewmodel.MainUiState
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.studioCodeBackground
import com.example.ui.theme.studioCodeBorderColor
import java.io.File

@Composable
fun ToolkitCodeEditorModuleScreen(
    module: ToolkitModule,
    uiState: MainUiState,
    buildState: BuildProcessUiState,
    themeMode: AppThemeMode,
    onDecompileApk: () -> Unit,
    onRebuildApk: () -> Unit,
    onSaveWorkingFile: (File, String) -> Unit,
    onUpdateResourceTranslation: (String, String) -> Unit,
    onOpenXmlEditor: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    val context = LocalContext.current
    val workspace = buildState.workspace
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    var statusNote by remember { mutableStateOf<String?>(null) }
    var classSearchQuery by remember { mutableStateOf("") }

    val exportPatchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { targetUri: Uri? ->
        if (targetUri != null) {
            val changed = uiState.resources.filter { it.translatedText.isNotBlank() && it.translatedText != it.originalText }
            val json = buildString {
                appendLine("{")
                appendLine("  \"packageName\": \"${uiState.apkMetadata?.packageName ?: "unknown"}\",")
                appendLine("  \"patchEntries\": [")
                changed.forEachIndexed { idx, item ->
                    val comma = if (idx < changed.lastIndex) "," else ""
                    val orig = item.originalText.replace("\"", "\\\"").replace("\n", "\\n")
                    val tr = item.translatedText.replace("\"", "\\\"").replace("\n", "\\n")
                    appendLine("    {\"key\": \"${item.key}\", \"from\": \"$orig\", \"to\": \"$tr\"}$comma")
                }
                appendLine("  ]")
                appendLine("}")
            }
            runCatching {
                context.contentResolver.openOutputStream(targetUri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            }.onSuccess {
                statusNote = "Yama JSON dosyası kaydedildi (${changed.size} kayıt)."
            }.onFailure {
                statusNote = "Yama kaydedilemedi: ${it.message}"
            }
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
                .testTag("toolkit_code_module_${module.id}"),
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
                            .testTag("module_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(module.titleTr, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = module.subtitleTr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    UltraStatusPill(
                        text = if (module.category == ToolkitCategory.CODE_AND_APK) "KOD & APK" else "YARDIMCI",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            statusNote?.takeIf { it.isNotBlank() }?.let { note ->
                item {
                    StudioCalloutBanner(
                        text = note,
                        tone = if (note.contains("kaydedilemedi", ignoreCase = true)) {
                            StudioBannerTone.ERROR
                        } else {
                            StudioBannerTone.SUCCESS
                        }
                    )
                }
            }

            when (module) {
                ToolkitModule.SIMPLE_EDIT -> {
                    item {
                        UltraGlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                StudioSectionHeader(
                                    icon = Icons.Filled.Edit,
                                    title = "Hızlı APK Metin Düzenleyici",
                                    subtitle = "En çok kullanılan string kaynaklarını doğrudan güncelleyin"
                                )
                                if (uiState.resources.isEmpty()) {
                                    StudioEmptyState(
                                        icon = Icons.Filled.FolderOpen,
                                        title = "Henüz APK yüklenmedi",
                                        subtitle = "Hızlı metin düzenleme için önce Çalıştır sekmesinden bir APK seçin."
                                    )
                                } else {
                                    uiState.resources.take(15).forEach { entry ->
                                        var draft by remember(entry.uniqueKey, entry.translatedText) {
                                            mutableStateOf(entry.translatedText.ifBlank { entry.originalText })
                                        }
                                        OutlinedTextField(
                                            value = draft,
                                            onValueChange = {
                                                draft = it
                                                onUpdateResourceTranslation(entry.uniqueKey, it)
                                            },
                                            label = { Text("${entry.key} (${entry.localeQualifier})") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Button(onClick = onRebuildApk, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Filled.Build, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Değişikliklerle APK Derle ve İmzala")
                                    }
                                }
                            }
                        }
                    }
                }

                ToolkitModule.APK_DECOMPILER -> {
                    item {
                        UltraGlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                StudioSectionHeader(
                                    icon = Icons.Filled.FolderOpen,
                                    title = "Apktool Önbellek Çözümleyici",
                                    subtitle = "resources.arsc, AndroidManifest.xml, res/*.xml ve classes*.dex çıkarımı"
                                )
                                Button(
                                    onClick = onDecompileApk,
                                    enabled = uiState.selectedApkUri != null && !buildState.isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("run_decompile_button")
                                ) {
                                    Icon(Icons.Filled.FolderOpen, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("APK'yı Decompile Et")
                                }
                                if (workspace != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        StudioMetricTile(
                                            label = "XML",
                                            value = "${workspace.resXmlFiles.size}",
                                            modifier = Modifier.weight(1f)
                                        )
                                        StudioMetricTile(
                                            label = "Smali",
                                            value = "${workspace.smaliFiles.size}",
                                            accentColor = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StudioMetricTile(
                                            label = "DEX",
                                            value = "${workspace.dexSummaries.size}",
                                            accentColor = StatusSuccess,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    StudioCodeBox(
                                        code = workspace.workDir.absolutePath,
                                        languageLabel = "CACHE DIR",
                                        maxHeightDp = 96
                                    )
                                    OutlinedButton(onClick = onOpenXmlEditor, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("XML Editörü Aç")
                                    }
                                }
                            }
                        }
                    }
                }

                ToolkitModule.APK_REBUILDER -> {
                    item {
                        UltraGlassCard(accentColor = MaterialTheme.colorScheme.secondary) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                StudioSectionHeader(
                                    icon = Icons.Filled.Build,
                                    title = "APK Yeniden Derleme & İmzalama",
                                    subtitle = "resources.arsc derlemesi + zipalign + RSA-2048 v1/v2/v3 imzalama",
                                    accentColor = MaterialTheme.colorScheme.secondary
                                )
                                Button(
                                    onClick = onRebuildApk,
                                    enabled = uiState.apkMetadata != null && !uiState.isRunning,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("run_rebuild_button")
                                ) {
                                    Icon(Icons.Filled.Build, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("APK'yı Yeniden Derle & İmzala")
                                }
                            }
                        }
                    }
                }

                ToolkitModule.SMALI_EDITOR -> {
                    item {
                        SmaliEditorCard(
                            workspace = workspace,
                            isDark = isDark,
                            onDecompileApk = onDecompileApk,
                            hasApk = uiState.selectedApkUri != null,
                            onSaveSmali = onSaveWorkingFile
                        )
                    }
                }

                ToolkitModule.DEX_EDITOR, ToolkitModule.JAVA_VIEWER -> {
                    if (workspace == null || workspace.dexSummaries.isEmpty()) {
                        item {
                            RequireDecompileCard(
                                hasApk = uiState.selectedApkUri != null,
                                isBusy = buildState.isBusy,
                                onDecompileApk = onDecompileApk
                            )
                        }
                    } else {
                        item {
                            OutlinedTextField(
                                value = classSearchQuery,
                                onValueChange = { classSearchQuery = it },
                                label = { Text("Sınıf veya Paket Filtrele (örn: MainActivity)") },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (classSearchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { classSearchQuery = "" },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = "Aramayı temizle")
                                        }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        workspace.dexSummaries.forEach { summary ->
                            val q = classSearchQuery.trim().lowercase()
                            val filteredClasses = if (q.isEmpty()) {
                                summary.classes.take(20)
                            } else {
                                summary.classes.filter { it.descriptor.lowercase().contains(q) }.take(20)
                            }
                            item {
                                UltraGlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        StudioSectionHeader(
                                            icon = Icons.Filled.Memory,
                                            title = "${summary.dexName} • DEX ${summary.version}",
                                            subtitle = "${summary.classCount} Sınıf • ${summary.methodCount} Metot"
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            StudioMetricTile(
                                                label = "Sınıf",
                                                value = "${summary.classCount}",
                                                modifier = Modifier.weight(1f)
                                            )
                                            StudioMetricTile(
                                                label = "Metot",
                                                value = "${summary.methodCount}",
                                                accentColor = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            StudioMetricTile(
                                                label = "Dize",
                                                value = "${summary.stringCount}",
                                                accentColor = StatusSuccess,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                            items(filteredClasses) { cls ->
                                UltraGlassCard(accentColor = MaterialTheme.colorScheme.outline) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = cls.descriptor,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        StudioCodeBox(
                                            code = if (module == ToolkitModule.JAVA_VIEWER) cls.javaSource else cls.smaliSource,
                                            languageLabel = if (module == ToolkitModule.JAVA_VIEWER) "JAVA" else "SMALI",
                                            maxHeightDp = 240
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ToolkitModule.STRING_CREATOR -> {
                    item {
                        StringCreatorCard(
                            workspace = workspace,
                            hasApk = uiState.selectedApkUri != null,
                            isBusy = buildState.isBusy,
                            onDecompileApk = onDecompileApk,
                            onSaveFile = { file, content ->
                                onSaveWorkingFile(file, content)
                                statusNote = "Yeni string kaynağı strings.xml içine eklendi."
                            }
                        )
                    }
                }

                ToolkitModule.PATCH_CREATOR -> {
                    item {
                        UltraGlassCard(accentColor = MaterialTheme.colorScheme.tertiary) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                val changed = uiState.resources.filter {
                                    it.translatedText.isNotBlank() && it.translatedText != it.originalText
                                }
                                StudioSectionHeader(
                                    icon = Icons.Filled.Download,
                                    title = "Yama (Patch) Oluşturucu",
                                    subtitle = "Çeviri farklarını taşınabilir JSON yaması olarak dışa aktarın",
                                    accentColor = MaterialTheme.colorScheme.tertiary,
                                    trailing = {
                                        UltraStatusPill(
                                            text = "${changed.size} kayıt",
                                            color = if (changed.isNotEmpty()) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                )
                                Button(
                                    onClick = {
                                        val pkg = uiState.apkMetadata?.packageName ?: "app"
                                        exportPatchLauncher.launch("${pkg}_translation_patch.json")
                                    },
                                    enabled = changed.isNotEmpty(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("export_patch_button")
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("JSON Yama Dosyası Oluştur & Kaydet")
                                }
                            }
                        }
                    }
                }

                else -> Unit
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun RequireDecompileCard(
    hasApk: Boolean,
    isBusy: Boolean,
    onDecompileApk: () -> Unit
) {
    UltraGlassCard(accentColor = MaterialTheme.colorScheme.primary) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StudioEmptyState(
                icon = Icons.Filled.FolderOpen,
                title = "Önce APK'yı Decompile Edin",
                subtitle = "DEX, Smali, Java ve Manifest önbellek dosyalarını incelemek için decompile işlemini başlatın.",
                actionLabel = if (hasApk && !isBusy) "APK'yı Decompile Et" else null,
                onAction = if (hasApk && !isBusy) onDecompileApk else null
            )
        }
    }
}

@Composable
private fun SmaliEditorCard(
    workspace: com.example.apktranslatorpro.core.apk.DecompiledWorkspace?,
    isDark: Boolean,
    onDecompileApk: () -> Unit,
    hasApk: Boolean,
    onSaveSmali: (File, String) -> Unit
) {
    val sampleSmali = """
        .class public Lcom/example/app/MainScreen;
        .super Ljava/lang/Object;

        .method public static greet(Ljava/lang/String;)V
            .locals 2
            :cond_0
            const-string v0, "Apk Çeviricisi Plus"
            invoke-static {v0, p0}, Lcom/example/Logger;->log(Ljava/lang/String;Ljava/lang/String;)V
            goto :goto_exit
            :goto_exit
            return-void
        .end method
    """.trimIndent()

    val files = workspace?.smaliFiles.orEmpty()
    var selectedFile by remember(files) { mutableStateOf(files.firstOrNull()) }
    var codeText by remember(selectedFile) {
        mutableStateOf(selectedFile?.takeIf { it.exists() }?.readText(Charsets.UTF_8) ?: sampleSmali)
    }
    var editMode by remember { mutableStateOf(false) }

    val clipboard = LocalClipboardManager.current
    var copied by remember(codeText) { mutableStateOf(false) }
    val lineCount = remember(codeText) { if (codeText.isEmpty()) 0 else codeText.count { it == '\n' } + 1 }

    val scheme = if (isDark) SmaliSyntaxHighlighter.DarkSmaliScheme else SmaliSyntaxHighlighter.LightSmaliScheme
    val highlighted = remember(codeText, scheme) {
        SmaliSyntaxHighlighter.highlight(codeText, scheme)
    }

    UltraGlassCard(accentColor = MaterialTheme.colorScheme.secondary) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StudioSectionHeader(
                icon = Icons.Filled.Code,
                title = "Smali Editörü & Sözdizimi Vurgulama",
                subtitle = if (files.isNotEmpty()) "${files.size} Smali dosyası yüklü" else "Örnek önizleme modu",
                accentColor = MaterialTheme.colorScheme.secondary
            )

            if (files.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    files.take(25).forEach { file ->
                        FilterChip(
                            selected = selectedFile?.absolutePath == file.absolutePath,
                            onClick = {
                                selectedFile = file
                                codeText = file.readText(Charsets.UTF_8)
                            },
                            label = { Text(file.name) }
                        )
                    }
                }
            } else {
                OutlinedButton(onClick = onDecompileApk, enabled = hasApk, modifier = Modifier.fillMaxWidth()) {
                    Text("Seçili APK'dan Gerçek Smali Sınıflarını Çıkar")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !editMode, onClick = { editMode = false }, label = { Text("Renkli Vurgulama") })
                FilterChip(selected = editMode, onClick = { editMode = true }, label = { Text("Düzenle") })
            }

            if (editMode) {
                OutlinedTextField(
                    value = codeText,
                    onValueChange = { codeText = it },
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp),
                    minLines = 12,
                    maxLines = 22,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smali_editor_input")
                )
            } else {
                Surface(
                    color = studioCodeBackground(),
                    border = BorderStroke(1.dp, studioCodeBorderColor()),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smali_highlighted_code")
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UltraStatusPill(text = "SMALI", color = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = "$lineCount satır",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(codeText))
                                    copied = true
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                    contentDescription = "Kodu kopyala",
                                    tint = if (copied) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = studioCodeBorderColor())
                        Text(
                            text = highlighted,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            modifier = Modifier
                                .padding(12.dp)
                                .horizontalScroll(rememberScrollState())
                        )
                    }
                }
            }

            selectedFile?.let { fileToSave ->
                Button(
                    onClick = { onSaveSmali(fileToSave, codeText) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_smali_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Smali Dosyasını Önbelleğe Kaydet")
                }
            }
        }
    }
}

@Composable
private fun StringCreatorCard(
    workspace: com.example.apktranslatorpro.core.apk.DecompiledWorkspace?,
    hasApk: Boolean,
    isBusy: Boolean,
    onDecompileApk: () -> Unit,
    onSaveFile: (File, String) -> Unit
) {
    var keyName by remember { mutableStateOf("") }
    var keyValue by remember { mutableStateOf("") }
    val stringsFile = workspace?.resXmlFiles?.firstOrNull { it.name == "strings.xml" }

    if (stringsFile == null) {
        RequireDecompileCard(hasApk = hasApk, isBusy = isBusy, onDecompileApk = onDecompileApk)
    } else {
        UltraGlassCard(accentColor = MaterialTheme.colorScheme.primary) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StudioSectionHeader(
                    icon = Icons.Filled.Code,
                    title = "Yeni <string> Kaynağı Oluştur",
                    subtitle = "Geçerli XML kaçış karakterleriyle doğrudan strings.xml içine eklenir"
                )
                OutlinedTextField(
                    value = keyName,
                    onValueChange = { keyName = it },
                    label = { Text("Anahtar Adı (örn: custom_welcome_msg)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = keyValue,
                    onValueChange = { keyValue = it },
                    label = { Text("Metin Değeri") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val existing = stringsFile.readText(Charsets.UTF_8)
                        val escaped = keyValue.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                        val newEntry = "    <string name=\"${keyName.trim()}\">$escaped</string>\n</resources>"
                        val updated = if (existing.contains("</resources>")) {
                            existing.replace("</resources>", newEntry)
                        } else {
                            "$existing\n$newEntry"
                        }
                        onSaveFile(stringsFile, updated)
                        keyName = ""
                        keyValue = ""
                    },
                    enabled = Regex("^[A-Za-z_][A-Za-z0-9_]*$").matches(keyName.trim()) && keyValue.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("strings.xml Dosyasına Ekle")
                }
            }
        }
    }
}
