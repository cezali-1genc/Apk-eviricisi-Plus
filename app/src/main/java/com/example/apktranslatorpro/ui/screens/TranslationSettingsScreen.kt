package com.example.apktranslatorpro.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.apktranslatorpro.core.text.PlaceholderProtector
import com.example.apktranslatorpro.core.text.TranslationProtectionConfig
import com.example.apktranslatorpro.ui.components.StudioCodeBox
import com.example.apktranslatorpro.ui.components.StudioEmptyState
import com.example.apktranslatorpro.ui.components.StudioMetricTile
import com.example.apktranslatorpro.ui.components.StudioSectionHeader
import com.example.apktranslatorpro.ui.components.UltraGlassCard
import com.example.apktranslatorpro.ui.components.UltraStatusPill
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TranslationSettingsScreen(
    protectionConfig: TranslationProtectionConfig,
    onUpdateConfig: (TranslationProtectionConfig) -> Unit,
    onAddExcludedTerm: (String) -> Unit,
    onRemoveExcludedTerm: (String) -> Unit,
    onResetDefaultTerms: () -> Unit,
    modifier: Modifier = Modifier
) {
    var newTermInput by remember { mutableStateOf("") }
    var samplePreviewInput by remember {
        mutableStateOf("Merhaba <b>%1\$s</b>!\\nBluetooth, API ve APK paketi {count} dosya için hazır.")
    }

    val liveProtectionResult = remember(samplePreviewInput, protectionConfig) {
        PlaceholderProtector.protect(samplePreviewInput, protectionConfig)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .testTag("translation_rules_lazy_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioMetricTile(
                        label = "Yer Tutucular",
                        value = if (protectionConfig.preservePlaceholders) "Aktif" else "Kapalı",
                        accentColor = if (protectionConfig.preservePlaceholders) StatusSuccess else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.weight(1f)
                    )
                    StudioMetricTile(
                        label = "XML / HTML",
                        value = if (protectionConfig.preserveMarkupTags) "Korumalı" else "Serbest",
                        accentColor = if (protectionConfig.preserveMarkupTags) StatusInfo else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.weight(1f)
                    )
                    StudioMetricTile(
                        label = "Hariç Terim",
                        value = "${protectionConfig.excludedTerms.size}",
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                UltraGlassCard(
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioSectionHeader(
                            icon = Icons.Filled.Tune,
                            title = "Çeviri Kuralları & Özelleştirme",
                            subtitle = "Motora gönderilmeden önce korunacak format, etiket ve terimleri yapılandırın",
                            accentColor = MaterialTheme.colorScheme.primary
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        RuleToggleRow(
                            title = "Yer Tutucuları Otomatik Koru",
                            subtitle = "%1\$s, %d, {var}, {{var}}, \${var}, URL, @string/... ve \\n ifadelerini bozulmadan korur.",
                            checked = protectionConfig.preservePlaceholders,
                            onCheckedChange = { checked ->
                                onUpdateConfig(protectionConfig.copy(preservePlaceholders = checked))
                            },
                            switchTestTag = "toggle_preserve_placeholders"
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        RuleToggleRow(
                            title = "XML / HTML Etiketlerini Koru",
                            subtitle = "<b>, <i>, <xliff:g>, <font ...> gibi biçimlendirme etiketlerini çeviri dışında tutar.",
                            checked = protectionConfig.preserveMarkupTags,
                            onCheckedChange = { checked ->
                                onUpdateConfig(protectionConfig.copy(preserveMarkupTags = checked))
                            },
                            switchTestTag = "toggle_preserve_markup"
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        RuleToggleRow(
                            title = "Teknik Terimleri Çeviri Dışında Bırak",
                            subtitle = "Aşağıdaki özel listedeki kelime ve marka/teknik ifadeleri kaynak dilde olduğu gibi bırakır.",
                            checked = protectionConfig.excludeTechnicalTerms,
                            onCheckedChange = { checked ->
                                onUpdateConfig(protectionConfig.copy(excludeTechnicalTerms = checked))
                            },
                            switchTestTag = "toggle_exclude_terms"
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
                            icon = Icons.Filled.Shield,
                            title = "Hariç Tutulan Terimler (${protectionConfig.excludedTerms.size})",
                            subtitle = "Marka adları, protokol kısaltmaları ve özel anahtar kelimeler",
                            accentColor = MaterialTheme.colorScheme.secondary,
                            trailing = {
                                TextButton(
                                    onClick = onResetDefaultTerms,
                                    modifier = Modifier.testTag("reset_excluded_terms_button")
                                ) {
                                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Sıfırla")
                                }
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newTermInput,
                                onValueChange = { newTermInput = it },
                                label = { Text("Özel terim veya ifade ekle") },
                                placeholder = { Text("Örn: Cezalı 1Genç, TensorFlow") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("excluded_term_input")
                            )
                            Button(
                                onClick = {
                                    if (newTermInput.isNotBlank()) {
                                        onAddExcludedTerm(newTermInput)
                                        newTermInput = ""
                                    }
                                },
                                enabled = newTermInput.isNotBlank(),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("add_excluded_term_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Ekle")
                            }
                        }

                        if (protectionConfig.excludedTerms.isEmpty()) {
                            StudioEmptyState(
                                icon = Icons.Filled.Shield,
                                title = "Hariç Tutulan Terim Yok",
                                subtitle = "Yukarıdan teknik terim veya marka adı ekleyerek çeviri sırasında bozulmasını önleyebilirsiniz."
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                protectionConfig.excludedTerms.forEach { term ->
                                    InputChip(
                                        selected = protectionConfig.excludeTechnicalTerms,
                                        onClick = { onRemoveExcludedTerm(term) },
                                        label = { Text(term) },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "$term terimini kaldır",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        modifier = Modifier.testTag("excluded_term_chip_${term.lowercase()}")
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioSectionHeader(
                            icon = Icons.Filled.Visibility,
                            title = "Canlı Koruma Simülasyonu",
                            subtitle = "PlaceholderProtector maskeleme ve geri yükleme önizlemesi",
                            accentColor = MaterialTheme.colorScheme.tertiary,
                            trailing = {
                                UltraStatusPill(
                                    text = "${liveProtectionResult.tokens.size} Token",
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        )

                        OutlinedTextField(
                            value = samplePreviewInput,
                            onValueChange = { samplePreviewInput = it },
                            label = { Text("Test Metni") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("protection_sample_input")
                        )

                        Text(
                            text = "Motora Gönderilen Maskelenmiş Metin:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        StudioCodeBox(
                            code = liveProtectionResult.maskedText,
                            languageLabel = "MASKED",
                            maxHeightDp = 150
                        )

                        if (liveProtectionResult.tokens.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                liveProtectionResult.tokens.forEach { token ->
                                    UltraStatusPill(
                                        text = token,
                                        color = MaterialTheme.colorScheme.secondary,
                                        leadingIcon = Icons.Filled.Code
                                    )
                                }
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Korunan parça: Yok",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp)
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

@Composable
private fun RuleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(switchTestTag)
        )
    }
}
