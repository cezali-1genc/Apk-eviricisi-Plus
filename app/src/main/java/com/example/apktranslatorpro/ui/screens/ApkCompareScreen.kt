package com.example.apktranslatorpro.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.apktranslatorpro.domain.model.ApkMetadata
import com.example.apktranslatorpro.ui.components.StudioEmptyState
import com.example.apktranslatorpro.ui.components.StudioMetricTile
import com.example.apktranslatorpro.ui.components.StudioSectionHeader
import com.example.apktranslatorpro.ui.components.UltraGlassCard
import com.example.apktranslatorpro.ui.components.UltraStatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

/**
 * APK-to-APK Comparison Screen highlighting differences in metadata, SDK targets,
 * cryptographic SHA-256 digests, permissions, DEX/ZIP entries, and resource string counts.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApkCompareScreen(
    primaryApk: ApkMetadata?,
    secondaryApk: ApkMetadata?,
    isInspectingSecondary: Boolean,
    onPickSecondaryApkClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .testTag("apk_compare_screen"),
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
                            .testTag("apk_compare_back")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("APK Dosya Karşılaştırma", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = "İki APK arasındaki sürüm, SDK, SHA-256, izin ve kaynak farklarını yan yana inceleyin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    UltraStatusPill(text = "DIFF", color = MaterialTheme.colorScheme.primary)
                }
            }

            item {
                UltraGlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioSectionHeader(
                            icon = Icons.Filled.Compare,
                            title = "2. APK Dosyasını Seçin",
                            subtitle = if (secondaryApk != null) secondaryApk.fileName else "Karşılaştırma için hedef APK seçin (SAF)"
                        )
                        Button(
                            onClick = onPickSecondaryApkClick,
                            enabled = !isInspectingSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_comparison_apk_button")
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (secondaryApk == null) "Karşılaştırılacak 2. APK Seç (SAF)" else "Farklı 2. APK Seç")
                        }
                        if (isInspectingSecondary) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            if (primaryApk == null || secondaryApk == null) {
                item {
                    UltraGlassCard(accentColor = MaterialTheme.colorScheme.secondary) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            StudioEmptyState(
                                icon = Icons.Filled.Compare,
                                title = if (primaryApk == null) "1. APK Henüz Seçilmedi" else "2. APK Bekleniyor",
                                subtitle = when {
                                    primaryApk == null -> "Önce Çalışma Alanı'ndan 1. (ana) APK'yı seçin."
                                    else -> "Karşılaştırma tablosu için yukarıdan 2. APK dosyasını seçin."
                                }
                            )
                        }
                    }
                }
            } else {
                val perms1 = primaryApk.fullInspection?.usesPermissions.orEmpty().toSet()
                val perms2 = secondaryApk.fullInspection?.usesPermissions.orEmpty().toSet()
                val addedPerms = perms2 - perms1
                val removedPerms = perms1 - perms2
                val sizeDeltaKb = (secondaryApk.fileSizeBytes - primaryApk.fileSizeBytes) / 1024

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioMetricTile(
                            label = "Boyut Farkı",
                            value = "${if (sizeDeltaKb >= 0) "+" else ""}$sizeDeltaKb KB",
                            accentColor = if (sizeDeltaKb == 0L) StatusSuccess else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        StudioMetricTile(
                            label = "Eklenen İzin",
                            value = "+${addedPerms.size}",
                            accentColor = if (addedPerms.isEmpty()) StatusSuccess else StatusWarning,
                            modifier = Modifier.weight(1f)
                        )
                        StudioMetricTile(
                            label = "Kaldırılan İzin",
                            value = "-${removedPerms.size}",
                            accentColor = if (removedPerms.isEmpty()) StatusSuccess else StatusError,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    UltraGlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompareRow("Özellik", "APK #1 (${primaryApk.fileName})", "APK #2 (${secondaryApk.fileName})", header = true)
                            HorizontalDivider()
                            CompareRow("Uygulama Adı", primaryApk.appLabel, secondaryApk.appLabel)
                            CompareRow("Paket Adı", primaryApk.packageName, secondaryApk.packageName)
                            CompareRow("Sürüm", "${primaryApk.versionName} (${primaryApk.versionCode})", "${secondaryApk.versionName} (${secondaryApk.versionCode})")
                            CompareRow("SDK (min–target)", "${primaryApk.minSdkVersion}–${primaryApk.targetSdkVersion}", "${secondaryApk.minSdkVersion}–${secondaryApk.targetSdkVersion}")
                            CompareRow("Boyut", "${primaryApk.fileSizeBytes / 1024} KB", "${secondaryApk.fileSizeBytes / 1024} KB")
                            CompareRow("Metinler", "${primaryApk.totalStringCount} str / ${primaryApk.totalArrayItemCount} arr", "${secondaryApk.totalStringCount} str / ${secondaryApk.totalArrayItemCount} arr")
                            CompareRow("Algılanan Dil", primaryApk.detectedSourceLanguage.displayNameTr, secondaryApk.detectedSourceLanguage.displayNameTr)
                            CompareRow("Mevcut Diller", "${primaryApk.availableLocales.size} dil", "${secondaryApk.availableLocales.size} dil")
                            CompareRow("SHA-256", primaryApk.sha256.take(14) + "...", secondaryApk.sha256.take(14) + "...")
                        }
                    }
                }

                item {
                    UltraGlassCard(accentColor = MaterialTheme.colorScheme.secondary) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StudioSectionHeader(
                                icon = Icons.Filled.Security,
                                title = "İzin Farkları (Permissions Diff)",
                                subtitle = "+${addedPerms.size} eklendi • -${removedPerms.size} kaldırıldı",
                                accentColor = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "+2. APK'da Eklenen İzinler (${addedPerms.size}): ${addedPerms.joinToString { p -> p.substringAfterLast('.') }.ifEmpty { "Yok" }}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (addedPerms.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    addedPerms.forEach { p ->
                                        UltraStatusPill(text = "+ ${p.substringAfterLast('.')}", color = StatusWarning)
                                    }
                                }
                            }
                            Text(
                                text = "-1. APK'da Olup 2.'de Kaldırılanlar (${removedPerms.size}): ${removedPerms.joinToString { p -> p.substringAfterLast('.') }.ifEmpty { "Yok" }}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (removedPerms.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    removedPerms.forEach { p ->
                                        UltraStatusPill(text = "- ${p.substringAfterLast('.')}", color = StatusError)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun CompareRow(label: String, v1: String, v2: String, header: Boolean = false) {
    val style = if (header) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodySmall
    val weight = if (header) FontWeight.Bold else FontWeight.Normal
    val differs = !header && v1 != v2
    Surface(
        color = if (differs) StatusWarning.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
        border = if (differs) BorderStroke(1.dp, StatusWarning.copy(alpha = 0.25f)) else null,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(label, style = style, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.8f))
            Text(v1, style = style, fontWeight = weight, fontFamily = if (!header) JetBrainsMonoFontFamily else null, modifier = Modifier.weight(1f))
            Text(
                text = v2,
                style = style,
                fontWeight = if (differs) FontWeight.SemiBold else weight,
                color = if (differs) StatusWarning else MaterialTheme.colorScheme.onSurface,
                fontFamily = if (!header) JetBrainsMonoFontFamily else null,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
