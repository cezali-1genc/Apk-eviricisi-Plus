package com.example.apktranslatorpro.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.apktranslatorpro.data.local.JobHistoryEntity
import com.example.apktranslatorpro.domain.model.LanguageOption
import com.example.apktranslatorpro.domain.model.OfflineModelState
import com.example.apktranslatorpro.ui.components.StudioEmptyState
import com.example.apktranslatorpro.ui.components.StudioMetricTile
import com.example.apktranslatorpro.ui.components.StudioSectionHeader
import com.example.apktranslatorpro.ui.components.UltraGlassCard
import com.example.apktranslatorpro.ui.components.UltraStatusPill
import com.example.apktranslatorpro.ui.viewmodel.LanguageManagerUiState
import com.example.apktranslatorpro.ui.viewmodel.MainUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModelsAndCacheScreen(
    uiState: MainUiState,
    langManagerState: LanguageManagerUiState,
    availableXmlPaths: List<String>,
    cacheCount: Int,
    recentJobs: List<JobHistoryEntity>,
    onRefreshModels: () -> Unit,
    onDownloadModel: (LanguageOption) -> Unit,
    onDeleteModel: (LanguageOption) -> Unit,
    onDownloadActivePair: () -> Unit,
    onToggleQueueLocale: (LanguageOption) -> Unit,
    onToggleQueueFile: (String) -> Unit,
    onRunBulkQueue: () -> Unit,
    onClearCache: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFmt = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
    val modelsToShow = if (langManagerState.modelStates.isNotEmpty()) {
        langManagerState.modelStates
    } else {
        uiState.offlineModels
    }
    val installedCount = remember(modelsToShow) { modelsToShow.count { it.isDownloaded } }
    val missingCount = remember(modelsToShow) { modelsToShow.count { !it.isDownloaded } }
    val effectiveSource = remember(uiState.selectedSourceLanguage, uiState.apkMetadata) {
        if (uiState.selectedSourceLanguage == LanguageOption.AUTO) {
            uiState.apkMetadata?.detectedSourceLanguage ?: LanguageOption.ENGLISH
        } else {
            uiState.selectedSourceLanguage
        }
    }
    val sourceModelReady = remember(modelsToShow, effectiveSource) {
        modelsToShow.firstOrNull { it.language == effectiveSource }?.isDownloaded == true
    }
    val targetModelReady = remember(modelsToShow, uiState.targetLanguage) {
        modelsToShow.firstOrNull { it.language == uiState.targetLanguage }?.isDownloaded == true
    }
    val fileOptions = remember(availableXmlPaths) {
        (listOf("res/values/strings.xml", "res/values-en/strings.xml", "res/values-de/strings.xml") + availableXmlPaths)
            .distinct()
            .take(10)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .testTag("models_lazy_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioMetricTile(
                        label = "Yüklü Model",
                        value = "$installedCount",
                        accentColor = StatusSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    StudioMetricTile(
                        label = "Önbellek",
                        value = "$cacheCount",
                        accentColor = StatusInfo,
                        modifier = Modifier.weight(1f)
                    )
                    StudioMetricTile(
                        label = "Geçmiş İş",
                        value = "${recentJobs.size}",
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                UltraGlassCard(
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bulk_queue_section")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioSectionHeader(
                            icon = Icons.Filled.Queue,
                            title = stringResource(R.string.bulk_queue_title),
                            subtitle = "${langManagerState.availableMlKitCodes.size} ML Kit çevrimdışı dili desteklenir",
                            accentColor = MaterialTheme.colorScheme.primary
                        )

                        Text("1. Kuyruğa Alınacak XML Dosyaları:", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            fileOptions.forEach { filePath ->
                                val selected = filePath in langManagerState.queuedResourceFiles
                                FilterChip(
                                    selected = selected,
                                    onClick = { onToggleQueueFile(filePath) },
                                    label = { Text(filePath.substringAfter("res/"), style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Text("2. Hedef Diller (Çoklu Seçim):", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LanguageOption.targetLanguages.take(10).forEach { lang ->
                                val selected = lang in langManagerState.selectedQueueLocales
                                FilterChip(
                                    selected = selected,
                                    onClick = { onToggleQueueLocale(lang) },
                                    label = { Text("${lang.displayNameTr} (${lang.code.uppercase()})") },
                                    modifier = Modifier.testTag("queue_locale_${lang.code}")
                                )
                            }
                        }

                        if (langManagerState.isProcessingQueue || langManagerState.queueProgress > 0f) {
                            LinearProgressIndicator(
                                progress = { langManagerState.queueProgress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                        }

                        Button(
                            onClick = onRunBulkQueue,
                            enabled = !langManagerState.isProcessingQueue && uiState.resources.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("run_bulk_queue_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (langManagerState.isProcessingQueue) {
                                    "Kuyruk İşleniyor..."
                                } else {
                                    "Toplu Kuyruğu Başlat (${langManagerState.queuedResourceFiles.size} dosya × ${langManagerState.selectedQueueLocales.size} dil)"
                                }
                            )
                        }

                        if (langManagerState.bulkQueueJobs.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                langManagerState.bulkQueueJobs.forEach { job ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${job.fileLabel} → ${job.targetLocale.code.uppercase()}",
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                            UltraStatusPill(
                                                text = job.status,
                                                color = if (job.status.startsWith("Tamamlandı")) StatusSuccess else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                UltraGlassCard(
                    accentColor = StatusInfo,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioSectionHeader(
                            icon = Icons.Filled.Cached,
                            title = "Çeviri Önbelleği (Room)",
                            subtitle = "Kayıtlı önbellek öğesi: $cacheCount metin (tekrar çevirileri hızlandırır)",
                            accentColor = StatusInfo,
                            trailing = {
                                TextButton(
                                    onClick = onClearCache,
                                    enabled = cacheCount > 0,
                                    modifier = Modifier.testTag("clear_cache_button")
                                ) {
                                    Text("Temizle")
                                }
                            }
                        )
                    }
                }
            }

            item {
                UltraGlassCard(
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioSectionHeader(
                            icon = Icons.Filled.Language,
                            title = "ML Kit Çevrimdışı Dil Paketleri",
                            subtitle = "Yüklü: $installedCount • Yüklü Değil: $missingCount",
                            accentColor = MaterialTheme.colorScheme.secondary,
                            trailing = {
                                IconButton(
                                    onClick = onRefreshModels,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("refresh_models_button")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Modelleri yenile")
                                }
                            }
                        )

                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${effectiveSource.displayNameTr} → ${uiState.targetLanguage.displayNameTr}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    UltraStatusPill(
                                        text = if (sourceModelReady && targetModelReady) "Hazır" else "Eksik Model",
                                        color = if (sourceModelReady && targetModelReady) StatusSuccess else StatusWarning,
                                        showDot = true
                                    )
                                }
                                Button(
                                    onClick = onDownloadActivePair,
                                    enabled = !(sourceModelReady && targetModelReady),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("download_active_pair_button")
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (sourceModelReady && targetModelReady) "Aktif Çift Hazır (Yüklü)" else "Aktif Dil Çiftini İndir")
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        if (uiState.isLoadingModels || langManagerState.isRefreshing) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text("Yüklü dil paketleri kontrol ediliyor...", style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                modelsToShow.forEach { model ->
                                    OfflineModelRow(
                                        model = model,
                                        onDownload = { onDownloadModel(model.language) },
                                        onDelete = { onDeleteModel(model.language) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                UltraGlassCard(
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioSectionHeader(
                            icon = Icons.Filled.History,
                            title = "Son İşlem Geçmişi",
                            subtitle = "Tamamlanan APK derleme ve imzalama kayıtları",
                            accentColor = MaterialTheme.colorScheme.tertiary,
                            trailing = if (recentJobs.isNotEmpty()) {
                                {
                                    TextButton(onClick = onClearHistory) {
                                        Text("Temizle")
                                    }
                                }
                            } else null
                        )

                        if (recentJobs.isEmpty()) {
                            StudioEmptyState(
                                icon = Icons.Filled.History,
                                title = "İşlem Geçmişi Boş",
                                subtitle = "Henüz tamamlanmış APK çeviri kaydı bulunmuyor."
                            )
                        }
                    }
                }
            }

            items(recentJobs, key = { it.id }) { job ->
                UltraGlassCard(
                    accentColor = StatusSuccess,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = job.apkFileName,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            UltraStatusPill(
                                text = "${job.sourceLang.uppercase()} → ${job.targetLang.uppercase()}",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "${job.packageName} • ${job.translatedCount} metin çevrildi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Çıktı SHA-256: ${job.outputSha256.take(20)}... • ${dateFmt.format(Date(job.timestamp))}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun OfflineModelRow(
    model: OfflineModelState,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(
            width = 1.dp,
            color = if (model.isDownloaded) StatusSuccess.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${model.language.displayNameTr} (${model.language.nativeName})",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = when {
                        model.isDownloading -> "İndiriliyor..."
                        model.statusMessage.isNotBlank() -> model.statusMessage
                        model.isDownloaded -> "Yüklü — Cihazda hazır (Çevrimdışı)"
                        else -> "Yüklü Değil (~30 MB)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (model.isDownloaded) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (model.isDownloading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else if (model.isDownloaded) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "İndirildi",
                        tint = StatusSuccess,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_model_${model.language.code}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "${model.language.displayNameTr} paketini sil",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onDownload,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("download_model_${model.language.code}")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("İndir")
                }
            }
        }
    }
}
