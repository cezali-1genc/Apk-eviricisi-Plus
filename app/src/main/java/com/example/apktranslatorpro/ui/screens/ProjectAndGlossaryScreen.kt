package com.example.apktranslatorpro.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.apktranslatorpro.data.local.TranslationProjectEntity
import com.example.apktranslatorpro.data.local.UserGlossaryEntity
import com.example.apktranslatorpro.ui.components.StudioBannerTone
import com.example.apktranslatorpro.ui.components.StudioCalloutBanner
import com.example.apktranslatorpro.ui.components.StudioEmptyState
import com.example.apktranslatorpro.ui.components.StudioMetricTile
import com.example.apktranslatorpro.ui.components.StudioSectionHeader
import com.example.apktranslatorpro.ui.components.UltraGlassCard
import com.example.apktranslatorpro.ui.components.UltraStatusPill
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

/**
 * Manages saved Room translation projects (save/load/duplicate/delete/profiles),
 * user custom dictionary/glossary terms, Jetpack WorkManager background automation,
 * and built-in installation & usage guidance.
 */
@Composable
fun ProjectAndGlossaryScreen(
    hasApkLoaded: Boolean,
    defaultProjectName: String,
    projects: List<TranslationProjectEntity>,
    glossary: List<UserGlossaryEntity>,
    backgroundWorkStatus: String,
    isBackgroundWorkRunning: Boolean,
    onSaveProjectClick: (name: String, profile: String) -> Unit,
    onLoadProjectClick: (String) -> Unit,
    onDuplicateProjectClick: (String) -> Unit,
    onDeleteProjectClick: (String) -> Unit,
    onAddGlossaryTerm: (source: String, target: String) -> Unit,
    onDeleteGlossaryTerm: (source: String) -> Unit,
    onStartWorkManagerClick: () -> Unit,
    onCancelWorkManagerClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    var projectName by remember(defaultProjectName) { mutableStateOf(defaultProjectName) }
    var selectedProfile by remember { mutableStateOf("Standart Uygulama") }
    var glossarySource by remember { mutableStateOf("") }
    var glossaryTarget by remember { mutableStateOf("") }

    val profiles = listOf("Standart Uygulama", "Oyun & RPG", "E-Ticaret", "Geliştirici Aracı")

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .testTag("project_glossary_screen"),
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
                            .testTag("project_glossary_back")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Proje, Özel Sözlük & WorkManager", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Çeviri projelerini kaydedin/çoğaltın, özel sözlük terimlerini kilitleyin ve arka plan derlemesi çalıştırın.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    UltraStatusPill(text = "ROOM DB", color = MaterialTheme.colorScheme.primary)
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioMetricTile(
                        label = "Kayıtlı Proje",
                        value = "${projects.size}",
                        icon = Icons.Filled.FolderSpecial,
                        modifier = Modifier.weight(1f)
                    )
                    StudioMetricTile(
                        label = "Sözlük Terimi",
                        value = "${glossary.size}",
                        icon = Icons.Filled.Book,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    StudioMetricTile(
                        label = "Arka Plan",
                        value = if (isBackgroundWorkRunning) "Çalışıyor" else "Hazır",
                        icon = Icons.Filled.WorkHistory,
                        accentColor = if (isBackgroundWorkRunning) StatusWarning else StatusSuccess,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // WorkManager Card
            item {
                UltraGlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioSectionHeader(
                            icon = Icons.Filled.WorkHistory,
                            title = "WorkManager Arka Plan Otomasyonu",
                            subtitle = "Uzun APK çeviri ve derleme görevlerini arka planda yürütün",
                            trailing = {
                                UltraStatusPill(
                                    text = if (isBackgroundWorkRunning) "AKTİF" else "BEKLEMEDE",
                                    color = if (isBackgroundWorkRunning) StatusWarning else StatusSuccess,
                                    showDot = isBackgroundWorkRunning
                                )
                            }
                        )
                        StudioCalloutBanner(
                            text = "Durum: $backgroundWorkStatus",
                            tone = if (isBackgroundWorkRunning) StudioBannerTone.WARNING else StudioBannerTone.INFO
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onStartWorkManagerClick,
                                enabled = hasApkLoaded,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("workmanager_start_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Tek Tıkla Arka Plan")
                            }
                            OutlinedButton(
                                onClick = onCancelWorkManagerClick,
                                enabled = isBackgroundWorkRunning,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("workmanager_cancel_button")
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Durdur")
                            }
                        }
                    }
                }
            }

            // Save Project Card
            item {
                UltraGlassCard(accentColor = MaterialTheme.colorScheme.secondary) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioSectionHeader(
                            icon = Icons.Filled.FolderSpecial,
                            title = "Çeviri Projesi & Profiller",
                            subtitle = "Durumu yerel Room veritabanında saklayın ve istediğiniz zaman geri yükleyin",
                            accentColor = MaterialTheme.colorScheme.secondary
                        )
                        OutlinedTextField(
                            value = projectName,
                            onValueChange = { projectName = it },
                            label = { Text("Proje Adı") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("project_name_input")
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            profiles.forEach { prof ->
                                FilterChip(
                                    selected = selectedProfile == prof,
                                    onClick = { selectedProfile = prof },
                                    label = { Text(prof) }
                                )
                            }
                        }
                        Button(
                            onClick = { onSaveProjectClick(projectName, selectedProfile) },
                            enabled = hasApkLoaded,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_project_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Aktif APK Projesini Kaydet (Room)")
                        }
                    }
                }
            }

            if (projects.isEmpty()) {
                item {
                    StudioEmptyState(
                        icon = Icons.Filled.FolderSpecial,
                        title = "Henüz Kayıtlı Proje Yok",
                        subtitle = "Bir APK açtıktan sonra projenizi buradan anlık görüntü olarak kaydedebilirsiniz."
                    )
                }
            } else {
                items(projects, key = { it.projectId }) { proj ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(proj.projectName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${proj.profileName} • ${proj.sourceLangCode.uppercase()}→${proj.targetLangCode.uppercase()} • ${proj.translatedCount}/${proj.entryCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { onLoadProjectClick(proj.projectId) }) { Text("Yükle") }
                                IconButton(
                                    onClick = { onDuplicateProjectClick(proj.projectId) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Çoğalt")
                                }
                                IconButton(
                                    onClick = { onDeleteProjectClick(proj.projectId) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Sil", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            // Custom User Glossary Card
            item {
                UltraGlassCard(accentColor = MaterialTheme.colorScheme.tertiary) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioSectionHeader(
                            icon = Icons.Filled.Book,
                            title = "Özel Kullanıcı Sözlüğü (${glossary.size})",
                            subtitle = "Çeviri motorlarının dokunmayacağı sabit marka & terim eşleşmeleri",
                            accentColor = MaterialTheme.colorScheme.tertiary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = glossarySource,
                                onValueChange = { glossarySource = it },
                                label = { Text("Kaynak Terim") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("glossary_source_input")
                            )
                            OutlinedTextField(
                                value = glossaryTarget,
                                onValueChange = { glossaryTarget = it },
                                label = { Text("Sabit Çeviri") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("glossary_target_input")
                            )
                        }
                        Button(
                            onClick = {
                                onAddGlossaryTerm(glossarySource, glossaryTarget)
                                glossarySource = ""
                                glossaryTarget = ""
                            },
                            enabled = glossarySource.isNotBlank() && glossaryTarget.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_glossary_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Sözlük Terimini Sabitle")
                        }
                        if (glossary.isEmpty()) {
                            StudioEmptyState(
                                icon = Icons.Filled.Book,
                                title = "Özel Sözlük Boş",
                                subtitle = "Yukarıdan sabit çeviri çifti ekleyerek terminoloji tutarlılığı sağlayın."
                            )
                        } else {
                            glossary.forEach { term ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${term.sourceTerm} → ${term.preferredTranslation}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { onDeleteGlossaryTerm(term.sourceTerm) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Terimi sil", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Built-in Kurulum & Kullanım Rehberi
            item {
                val steps = listOf(
                    "Çalışma Alanı'ndan tek veya toplu APK seçin (orijinal dosya SAF üzerinde salt okunur korunur).",
                    "105+ dilden hedef dilinizi ve çeviri motorunu (Otomatik / ML Kit / Gemini AI / REST API) seçin.",
                    "Önizleme sekmesinde çevirileri düzenleyin, kilitleyin, kalite raporunu görün veya JSON/CSV/XML dışa aktarın.",
                    "Araçlar > Yan Yana XML Karşılaştırma ve Git Clone ile değişiklikleri inceleyin, tek dokunuşla v1/v2/v3 imzalı APK alın."
                )
                UltraGlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioSectionHeader(
                            icon = Icons.Filled.Info,
                            title = "Kısa Kullanım Rehberi",
                            subtitle = "4 adımda APK yerelleştirme iş akışı"
                        )
                        steps.forEachIndexed { idx, stepText ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = stepText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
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
