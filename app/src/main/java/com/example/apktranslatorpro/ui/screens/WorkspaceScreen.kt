package com.example.apktranslatorpro.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SaveAs
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.apktranslatorpro.data.local.AppUserSettings
import com.example.apktranslatorpro.domain.model.LanguageOption
import com.example.apktranslatorpro.domain.model.LanguageResourceScopeConfig
import com.example.apktranslatorpro.domain.model.LogEntry
import com.example.apktranslatorpro.domain.model.LogLevel
import com.example.apktranslatorpro.domain.model.OutputApkResult
import com.example.apktranslatorpro.domain.model.PipelineStage
import com.example.apktranslatorpro.domain.model.TranslationMode
import com.example.apktranslatorpro.ui.components.ApkSafFilePickerComponent
import com.example.apktranslatorpro.ui.components.StudioBannerTone
import com.example.apktranslatorpro.ui.components.StudioCalloutBanner
import com.example.apktranslatorpro.ui.components.StudioMetricTile
import com.example.apktranslatorpro.ui.components.StudioPipelineStepper
import com.example.apktranslatorpro.ui.components.StudioSearchableLanguageSheet
import com.example.apktranslatorpro.ui.components.StudioSectionHeader
import com.example.apktranslatorpro.ui.components.UltraGlassCard
import com.example.apktranslatorpro.ui.components.UltraStatusPill
import com.example.apktranslatorpro.ui.viewmodel.MainUiState
import com.example.ui.theme.DarkPrimary
import com.example.ui.theme.DarkSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.studioCodeBackground
import com.example.ui.theme.studioCodeBorderColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkspaceScreen(
    uiState: MainUiState,
    settings: AppUserSettings,
    onPickApkClick: () -> Unit,
    onPickBatchApksClick: () -> Unit = {},
    onRunBatchApksClick: () -> Unit = {},
    onVerifySafExistenceClick: () -> Unit = {},
    onPickOutputFolderClick: () -> Unit,
    onSelectSourceLanguage: (LanguageOption) -> Unit,
    onSelectTargetLanguage: (LanguageOption) -> Unit,
    onSelectTranslationMode: (TranslationMode) -> Unit,
    onUpdateResourceScopeConfig: (LanguageResourceScopeConfig) -> Unit = {},
    onStartPipelineClick: () -> Unit,
    onStartBackgroundWorkClick: () -> Unit = {},
    onCancelPipelineClick: () -> Unit,
    onConfirmOnlineConsent: () -> Unit,
    onDismissOnlineConsent: () -> Unit,
    onInstallOutputApk: (OutputApkResult) -> Unit,
    onShareOutputApk: (OutputApkResult) -> Unit,
    onSaveOutputAs: (OutputApkResult) -> Unit,
    onOpenPreviewTab: () -> Unit,
    onOpenRulesTab: () -> Unit,
    onOpenToolsTab: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (uiState.showOnlineConsentDialog) {
        AlertDialog(
            onDismissRequest = onDismissOnlineConsent,
            icon = { Icon(Icons.Filled.Cloud, contentDescription = null) },
            title = { Text(stringResource(R.string.online_consent_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.online_consent_message))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "Hedef API: ${settings.onlineApiConfig.endpointUrl.ifBlank { "Tanımsız" }}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onConfirmOnlineConsent,
                    modifier = Modifier.testTag("confirm_online_consent_button")
                ) {
                    Text("Onayla ve Çevir")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissOnlineConsent,
                    modifier = Modifier.testTag("cancel_online_consent_button")
                ) {
                    Text("İptal")
                }
            }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .testTag("workspace_lazy_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                StudioHeroBanner(uiState = uiState, settings = settings)
            }

            item {
                ApkSelectorCard(
                    uiState = uiState,
                    onPickApkClick = onPickApkClick,
                    onPickBatchApksClick = onPickBatchApksClick,
                    onRunBatchApksClick = onRunBatchApksClick,
                    onVerifySafExistenceClick = onVerifySafExistenceClick,
                    onOpenPreviewTab = onOpenPreviewTab,
                    onOpenToolsTab = onOpenToolsTab
                )
            }

            item {
                LanguageAndEngineCard(
                    uiState = uiState,
                    settings = settings,
                    onPickOutputFolderClick = onPickOutputFolderClick,
                    onSelectSourceLanguage = onSelectSourceLanguage,
                    onSelectTargetLanguage = onSelectTargetLanguage,
                    onSelectTranslationMode = onSelectTranslationMode,
                    onUpdateResourceScopeConfig = onUpdateResourceScopeConfig,
                    onOpenRulesTab = onOpenRulesTab
                )
            }

            item {
                PipelineControlCard(
                    uiState = uiState,
                    onStartClick = onStartPipelineClick,
                    onStartBackgroundWorkClick = onStartBackgroundWorkClick,
                    onCancelClick = onCancelPipelineClick
                )
            }

            if (uiState.outputResult != null) {
                item {
                    OutputVerificationCard(
                        result = uiState.outputResult,
                        onInstallClick = { onInstallOutputApk(uiState.outputResult) },
                        onShareClick = { onShareOutputApk(uiState.outputResult) },
                        onSaveAsClick = { onSaveOutputAs(uiState.outputResult) }
                    )
                }
            }

            item {
                LogConsoleCard(logs = uiState.logs)
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudioHeroBanner(
    uiState: MainUiState,
    settings: AppUserSettings
) {
    Card(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(DarkPrimary.copy(alpha = 0.5f), DarkSecondary.copy(alpha = 0.4f))
            )
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 158.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_studio_banner),
                contentDescription = "Apk Çeviricisi Plus stüdyo başlık görseli",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xBB070C17),
                                Color(0xEC091020)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UltraStatusPill(
                        text = "CEZALI 1GENÇ • SERHAT GÜNER",
                        color = DarkPrimary,
                        showDot = true
                    )
                    UltraStatusPill(
                        text = "ARSC • GEMINI • v3",
                        color = Color(0xFFD8B4FE)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${stringResource(R.string.app_name)} Ultra",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "APK araçları, Gemini AI & ML Kit çeviri, binary resources.arsc derleme ve v1/v2/v3 imzalama.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UltraStatusPill(
                        text = if (uiState.apkMetadata != null) uiState.apkMetadata.appLabel else "APK Bekleniyor",
                        color = if (uiState.apkMetadata != null) StatusSuccess else Color(0xFF94A3B8)
                    )
                    UltraStatusPill(
                        text = "Motor: ${settings.translationMode.labelTr}",
                        color = StatusInfo
                    )
                    UltraStatusPill(
                        text = "Hedef: ${uiState.targetLanguage.code.uppercase()}",
                        color = Color(0xFFD8B4FE)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ApkSelectorCard(
    uiState: MainUiState,
    onPickApkClick: () -> Unit,
    onPickBatchApksClick: () -> Unit,
    onRunBatchApksClick: () -> Unit,
    onVerifySafExistenceClick: () -> Unit,
    onOpenPreviewTab: () -> Unit,
    onOpenToolsTab: () -> Unit
) {
    val metadata = uiState.apkMetadata
    val isInspecting = uiState.isInspecting
    UltraGlassCard(
        accentColor = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StudioSectionHeader(
                icon = Icons.Filled.Android,
                title = "1. Kaynak APK Seçimi (SAF)",
                subtitle = "Salt okunur SAF akışı ve SHA-256 doğrulama",
                accentColor = MaterialTheme.colorScheme.primary,
                trailing = if (metadata != null) {
                    {
                        TextButton(
                            onClick = onOpenToolsTab,
                            modifier = Modifier.testTag("jump_to_tools_button")
                        ) {
                            Text("Araçlar")
                        }
                        TextButton(
                            onClick = onOpenPreviewTab,
                            modifier = Modifier.testTag("jump_to_preview_button")
                        ) {
                            Text("Metinler")
                        }
                    }
                } else null
            )

            ApkSafFilePickerComponent(
                selectedApkUri = uiState.selectedApkUri,
                safFileVerified = uiState.safFileVerified,
                safVerificationSummary = uiState.safVerificationSummary,
                isInspecting = isInspecting,
                hasSelectedApk = metadata != null,
                primaryButtonLabel = if (metadata == null) stringResource(R.string.action_select_apk) else "Başka APK Seç (SAF)",
                onPickApkClick = onPickApkClick,
                onVerifyExistenceClick = onVerifySafExistenceClick
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPickBatchApksClick,
                    enabled = !uiState.isRunning && !isInspecting,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pick_batch_apks_button")
                ) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Çoklu APK Kuyruğu (${uiState.batchApkUris.size})")
                }
                if (uiState.batchApkUris.isNotEmpty()) {
                    Button(
                        onClick = onRunBatchApksClick,
                        enabled = !uiState.isRunning,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("run_batch_apks_button")
                    ) {
                        Text("Toplu Çevir")
                    }
                }
            }
            if (uiState.batchStatusSummary.isNotBlank()) {
                StudioCalloutBanner(text = uiState.batchStatusSummary, tone = StudioBannerTone.INFO)
            }

            if (isInspecting) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
                Text(
                    text = "APK bütünlüğü (SHA-256) ve binary resources.arsc çözümleniyor...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (metadata != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (uiState.appIconBitmap != null) {
                                Image(
                                    bitmap = uiState.appIconBitmap,
                                    contentDescription = "${metadata.appLabel} uygulama simgesi",
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Android,
                                            contentDescription = "${metadata.appLabel} simgesi",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${metadata.appLabel} (${metadata.versionName})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = metadata.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${metadata.fileName} • ${formatBytes(metadata.fileSizeBytes)} • SDK ${metadata.minSdkVersion}–${metadata.targetSdkVersion}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudioMetricTile(
                                label = "Metin",
                                value = "${metadata.totalStringCount}",
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            StudioMetricTile(
                                label = "Dizi",
                                value = "${metadata.totalArrayItemCount}",
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            StudioMetricTile(
                                label = "Çoğul",
                                value = "${metadata.totalPluralItemCount}",
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            UltraStatusPill(
                                text = "Algılanan: ${metadata.detectedSourceLanguage.displayNameTr} (%${(metadata.detectedConfidence * 100).toInt()})",
                                color = StatusInfo
                            )
                            UltraStatusPill(
                                text = "SHA-256: ${metadata.sha256.take(16)}…",
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        if (metadata.availableLocales.isNotEmpty()) {
                            Text(
                                text = "Mevcut Diller: ${metadata.availableLocales.take(10).joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                for (warning in metadata.securityWarnings) {
                    StudioCalloutBanner(
                        text = warning,
                        tone = StudioBannerTone.WARNING
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun LanguageAndEngineCard(
    uiState: MainUiState,
    settings: AppUserSettings,
    onPickOutputFolderClick: () -> Unit,
    onSelectSourceLanguage: (LanguageOption) -> Unit,
    onSelectTargetLanguage: (LanguageOption) -> Unit,
    onSelectTranslationMode: (TranslationMode) -> Unit,
    onUpdateResourceScopeConfig: (LanguageResourceScopeConfig) -> Unit,
    onOpenRulesTab: () -> Unit
) {
    var showSourceSheet by remember { mutableStateOf(false) }
    var showTargetSheet by remember { mutableStateOf(false) }

    if (showSourceSheet) {
        StudioSearchableLanguageSheet(
            title = "Kaynak Dil Seç (${LanguageOption.entries.size} Dil)",
            selected = uiState.selectedSourceLanguage,
            languages = LanguageOption.entries,
            onSelect = onSelectSourceLanguage,
            onDismiss = { showSourceSheet = false }
        )
    }

    if (showTargetSheet) {
        StudioSearchableLanguageSheet(
            title = "Hedef Dil Seç (${LanguageOption.targetLanguages.size} Dil)",
            selected = uiState.targetLanguage,
            languages = LanguageOption.targetLanguages,
            onSelect = onSelectTargetLanguage,
            onDismiss = { showTargetSheet = false }
        )
    }

    val quickTargets = remember {
        listOf(
            LanguageOption.TURKISH,
            LanguageOption.ENGLISH,
            LanguageOption.GERMAN,
            LanguageOption.FRENCH,
            LanguageOption.ARABIC,
            LanguageOption.RUSSIAN,
            LanguageOption.SPANISH,
            LanguageOption.ITALIAN,
            LanguageOption.JAPANESE,
            LanguageOption.KOREAN,
            LanguageOption.CHINESE_SIMPLIFIED
        )
    }

    UltraGlassCard(
        accentColor = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StudioSectionHeader(
                icon = Icons.Filled.Translate,
                title = "2. Dil ve Çeviri Motoru",
                subtitle = "${LanguageOption.totalSupportedCount} dil desteği • ML Kit, Çevrimiçi API & Gemini AI",
                accentColor = MaterialTheme.colorScheme.secondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val srcLabel = if (uiState.selectedSourceLanguage == LanguageOption.AUTO && uiState.apkMetadata != null) {
                    "Oto (${uiState.apkMetadata.detectedSourceLanguage.displayNameTr})"
                } else {
                    uiState.selectedSourceLanguage.displayNameTr
                }

                LanguagePickerTrigger(
                    label = "Kaynak Dil",
                    value = srcLabel,
                    code = uiState.selectedSourceLanguage.code,
                    onClick = { showSourceSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("source_language_dropdown")
                )

                IconButton(
                    onClick = {
                        val effectiveSource = if (uiState.selectedSourceLanguage == LanguageOption.AUTO) {
                            uiState.apkMetadata?.detectedSourceLanguage ?: LanguageOption.ENGLISH
                        } else {
                            uiState.selectedSourceLanguage
                        }
                        val prevTarget = uiState.targetLanguage
                        if (prevTarget != LanguageOption.AUTO && effectiveSource != LanguageOption.AUTO) {
                            onSelectSourceLanguage(prevTarget)
                            onSelectTargetLanguage(effectiveSource)
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("swap_languages_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapHoriz,
                        contentDescription = stringResource(R.string.swap_languages),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                LanguagePickerTrigger(
                    label = "Hedef Dil",
                    value = uiState.targetLanguage.displayNameTr,
                    code = uiState.targetLanguage.code,
                    onClick = { showTargetSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("target_language_dropdown")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickTargets.forEach { lang ->
                    FilterChip(
                        selected = uiState.targetLanguage == lang,
                        onClick = { onSelectTargetLanguage(lang) },
                        label = {
                            Text(if (lang.isRtl) "${lang.code.uppercase()} (RTL)" else lang.code.uppercase())
                        },
                        modifier = Modifier.testTag("quick_lang_${lang.code}")
                    )
                }
            }

            if (uiState.targetLanguage.isRtl) {
                StudioCalloutBanner(
                    text = "RTL (Sağdan Sola) dil seçildi: ${uiState.targetLanguage.displayNameTr}. Önizleme ve XML çıktısı RTL uyumlu korunacaktır.",
                    tone = StudioBannerTone.INFO
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TranslationMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.translationMode == mode,
                        onClick = { onSelectTranslationMode(mode) },
                        label = { Text(mode.labelTr, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("mode_segment_${mode.name.lowercase()}")
                    )
                }
            }

            Text(
                text = settings.translationMode.descriptionTr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                val scopeCfg = settings.resourceScopeConfig
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sadece Uygulama Dili (strings.xml)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Diğer APK dosyalarına (DEX, Manifest, layout, assets, lib, array, plurals) dokunulmaz.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = scopeCfg.strictStringsOnly,
                            onCheckedChange = {
                                onUpdateResourceScopeConfig(scopeCfg.copy(strictStringsOnly = it))
                            },
                            modifier = Modifier.testTag("toggle_strict_strings_only")
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = scopeCfg.translateDefaultStrings,
                            onClick = {
                                onUpdateResourceScopeConfig(
                                    scopeCfg.copy(translateDefaultStrings = !scopeCfg.translateDefaultStrings)
                                )
                            },
                            label = { Text("res/values/strings.xml (Default)") },
                            modifier = Modifier.testTag("scope_chip_default")
                        )
                        FilterChip(
                            selected = scopeCfg.translateValuesTr,
                            onClick = {
                                onUpdateResourceScopeConfig(
                                    scopeCfg.copy(translateValuesTr = !scopeCfg.translateValuesTr)
                                )
                            },
                            label = { Text("res/values-tr/strings.xml") },
                            modifier = Modifier.testTag("scope_chip_tr")
                        )
                        FilterChip(
                            selected = scopeCfg.translateValuesEn,
                            onClick = {
                                onUpdateResourceScopeConfig(
                                    scopeCfg.copy(translateValuesEn = !scopeCfg.translateValuesEn)
                                )
                            },
                            label = { Text("res/values-en/strings.xml") },
                            modifier = Modifier.testTag("scope_chip_en")
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onPickOutputFolderClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("select_output_folder_button")
            ) {
                Icon(Icons.Filled.FolderOpen, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Çıktı Klasörü: ${settings.outputTreeLabel}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            TextButton(
                onClick = onOpenRulesTab,
                modifier = Modifier
                    .align(Alignment.End)
                    .testTag("open_rules_shortcut_button")
            ) {
                Text(
                    text = "Koruma Kuralları: Yer tutucu=${yesNo(settings.protectionConfig.preservePlaceholders)} • Terim hariç=${if (settings.protectionConfig.excludeTechnicalTerms) settings.protectionConfig.excludedTerms.size else 0}"
                )
            }
        }
    }
}

@Composable
private fun LanguagePickerTrigger(
    label: String,
    value: String,
    code: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$label (${code.uppercase()})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PipelineControlCard(
    uiState: MainUiState,
    onStartClick: () -> Unit,
    onStartBackgroundWorkClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    UltraGlassCard(
        accentColor = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StudioSectionHeader(
                icon = Icons.Filled.Build,
                title = "3. Çeviri, Paketleme & İmzalama",
                subtitle = "8 aşamalı binary ARSC + apksig v1/v2/v3 üretim hattı",
                accentColor = MaterialTheme.colorScheme.tertiary,
                trailing = if (uiState.isRunning || uiState.stage == PipelineStage.COMPLETED) {
                    {
                        UltraStatusPill(
                            text = "%${(uiState.progress * 100).toInt()}",
                            color = if (uiState.stage == PipelineStage.COMPLETED) StatusSuccess else MaterialTheme.colorScheme.primary,
                            showDot = true
                        )
                    }
                } else null
            )

            AnimatedVisibility(visible = uiState.isRunning || uiState.stage != PipelineStage.IDLE) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioPipelineStepper(stage = uiState.stage)
                    LinearProgressIndicator(
                        progress = { uiState.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .testTag("pipeline_progress_bar")
                    )
                    Text(
                        text = "${uiState.stage.labelTr}${if (uiState.progressDetail.isNotBlank()) " — ${uiState.progressDetail}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onStartClick,
                    enabled = uiState.apkMetadata != null && !uiState.isRunning && !uiState.isInspecting,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("start_translation_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_start_translation))
                }
                if (uiState.isRunning) {
                    OutlinedButton(
                        onClick = onCancelClick,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("cancel_pipeline_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "İşlemi durdur")
                    }
                }
            }
            OutlinedButton(
                onClick = onStartBackgroundWorkClick,
                enabled = uiState.apkMetadata != null && !uiState.isRunning,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("workspace_workmanager_button")
            ) {
                Text("Arka Planda Çalıştır (WorkManager: ${uiState.backgroundWorkStatus})")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Orijinal APK asla değiştirilmez; işlem öncesi ve sonrası SHA-256 doğrulanır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OutputVerificationCard(
    result: OutputApkResult,
    onInstallClick: () -> Unit,
    onShareClick: () -> Unit,
    onSaveAsClick: () -> Unit
) {
    UltraGlassCard(
        accentColor = StatusSuccess,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("output_result_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StudioSectionHeader(
                icon = Icons.Filled.VerifiedUser,
                title = "Çıktı APK Hazır ve Doğrulandı",
                subtitle = "${result.fileName} (${formatBytes(result.fileSizeBytes)})",
                accentColor = StatusSuccess,
                trailing = {
                    UltraStatusPill(
                        text = if (result.originalIntegrityOk) "SHA OK" else "UYARI",
                        color = if (result.originalIntegrityOk) StatusSuccess else StatusError,
                        showDot = true
                    )
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioMetricTile(
                    label = "Çevrilen",
                    value = "${result.translatedCount}",
                    accentColor = StatusSuccess,
                    modifier = Modifier.weight(1f)
                )
                StudioMetricTile(
                    label = "Önbellek",
                    value = "${result.cachedCount}",
                    accentColor = StatusInfo,
                    modifier = Modifier.weight(1f)
                )
                StudioMetricTile(
                    label = "Korunan",
                    value = "${result.skippedCount}",
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Konum: ${result.savedDisplayLocation}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Çıktı SHA-256: ${result.outputSha256.take(28)}...",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = "Sertifika SHA-256: ${result.signerCertSha256.take(24)}...",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        UltraStatusPill(
                            text = "v1 ${yesNo(result.v1Verified)}",
                            color = if (result.v1Verified) StatusSuccess else StatusWarning
                        )
                        UltraStatusPill(
                            text = "v2 ${yesNo(result.v2Verified)}",
                            color = if (result.v2Verified) StatusSuccess else StatusWarning
                        )
                        UltraStatusPill(
                            text = "v3 ${yesNo(result.v3Verified)}",
                            color = if (result.v3Verified) StatusSuccess else StatusWarning
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.signing_warning_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onInstallClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("install_apk_button")
                ) {
                    Icon(Icons.Filled.InstallMobile, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Yükle")
                }
                OutlinedButton(
                    onClick = onShareClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_apk_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Paylaş")
                }
                OutlinedButton(
                    onClick = onSaveAsClick,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("save_as_apk_button")
                ) {
                    Icon(Icons.Filled.SaveAs, contentDescription = stringResource(R.string.action_save_as))
                }
            }
        }
    }
}

@Composable
private fun LogConsoleCard(logs: List<LogEntry>) {
    var selectedLevel by remember { mutableStateOf<LogLevel?>(null) }
    var copied by remember(logs.size) { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    val visibleLogs = remember(logs, selectedLevel) {
        if (selectedLevel == null) logs else logs.filter { it.level == selectedLevel }
    }

    UltraGlassCard(
        accentColor = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StudioSectionHeader(
                icon = Icons.Filled.Terminal,
                title = "İşlem Günlüğü (${logs.size})",
                subtitle = "Canlı pipeline teşhis ve imza çıktıları",
                accentColor = MaterialTheme.colorScheme.primary,
                trailing = if (logs.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = {
                                val text = visibleLogs.joinToString("\n") {
                                    "[${it.timestamp}] [${it.level.name}] ${it.message}"
                                }
                                clipboard.setText(AnnotatedString(text))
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
                } else null
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedLevel == null,
                    onClick = { selectedLevel = null },
                    label = { Text("Tümü (${logs.size})") }
                )
                LogLevel.entries.forEach { lvl ->
                    val cnt = logs.count { it.level == lvl }
                    FilterChip(
                        selected = selectedLevel == lvl,
                        onClick = { selectedLevel = if (selectedLevel == lvl) null else lvl },
                        label = { Text("${lvl.name} ($cnt)") }
                    )
                }
            }

            Surface(
                color = studioCodeBackground(),
                border = BorderStroke(1.dp, studioCodeBorderColor()),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 110.dp, max = 240.dp)
            ) {
                if (visibleLogs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (logs.isEmpty()) {
                                "Henüz işlem kaydı yok. Başlamak için bir APK seçin."
                            } else {
                                "Seçili filtre için günlük kaydı bulunmuyor."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        reverseLayout = true
                    ) {
                        items(visibleLogs.asReversed(), key = { it.id }) { entry ->
                            val color = when (entry.level) {
                                LogLevel.INFO -> StatusInfo
                                LogLevel.SUCCESS -> StatusSuccess
                                LogLevel.WARN -> StatusWarning
                                LogLevel.ERROR -> StatusError
                            }
                            Text(
                                text = "[${entry.timestamp}] [${entry.level.name}] ${entry.message}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = color
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun yesNo(v: Boolean): String = if (v) "✓" else "✗"

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "%.1f KB".format(kb)
    val mb = kb / 1024.0
    return "%.2f MB".format(mb)
}
