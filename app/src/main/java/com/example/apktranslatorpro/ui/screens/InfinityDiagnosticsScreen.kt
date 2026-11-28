package com.example.apktranslatorpro.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.apktranslatorpro.core.infinity.DeviceRuntimeTelemetry
import com.example.apktranslatorpro.core.infinity.InfinityModuleDescriptor
import com.example.apktranslatorpro.core.infinity.InfinityModuleState
import com.example.apktranslatorpro.ui.components.UltraGlassCard
import com.example.apktranslatorpro.ui.components.UltraStatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@Composable
fun InfinityTelemetryStripCard(
    telemetry: DeviceRuntimeTelemetry,
    activeModuleCount: Int,
    totalModuleCount: Int,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier
) {
    UltraGlassCard(
        accentColor = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpenDiagnostics)
            .testTag("infinity_telemetry_strip_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Speed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Smart Infinity Engine • Cihaz Telemetrisi",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                UltraStatusPill(
                    text = "$activeModuleCount/$totalModuleCount Modül",
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RAM: ${telemetry.usedHeapMb}/${telemetry.maxHeapMb} MB (%${telemetry.heapPercent})",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Depo: ${telemetry.freeStorageMb} MB boş",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily
                )
                Text(
                    text = if (telemetry.batteryPercent >= 0) "Pil: %${telemetry.batteryPercent}" else "Pil: -",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Profil: ${telemetry.profile.labelTr} • Ağ: ${if (telemetry.isNetworkConnected) "Çevrimiçi" else "Çevrimdışı"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onOpenDiagnostics,
                    modifier = Modifier.testTag("open_infinity_diagnostics_button")
                ) {
                    Text("Tanılama")
                }
            }
        }
    }
}

@Composable
fun InfinityDiagnosticsScreen(
    telemetry: DeviceRuntimeTelemetry,
    modules: List<InfinityModuleDescriptor>,
    onRefresh: () -> Unit,
    onToggleModule: (String) -> Unit,
    onTrimCaches: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    LaunchedEffect(Unit) {
        onRefresh()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("infinity_diagnostics_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri"
                        )
                    }
                    Column {
                        Text(
                            text = "Smart Infinity Engine",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Gerçek JVM bellek, depolama, pil ve modül yönetimi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_infinity_telemetry_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Telemetriyi Yenile"
                    )
                }
            }
        }

        item {
            UltraGlassCard(
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Canlı Sistem Telemetrisi", style = MaterialTheme.typography.titleMedium)
                        }
                        UltraStatusPill(
                            text = telemetry.profile.labelTr,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Text(
                        text = "JVM Heap: ${telemetry.usedHeapMb} / ${telemetry.maxHeapMb} MB (%${telemetry.heapPercent})",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                    LinearProgressIndicator(
                        progress = { (telemetry.heapPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Storage, contentDescription = null, modifier = Modifier.size(18.dp))
                                Column {
                                    Text("Depolama", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        text = "${telemetry.freeStorageMb} / ${telemetry.totalStorageMb} MB",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMonoFontFamily
                                    )
                                }
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (telemetry.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text("Batarya", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        text = if (telemetry.batteryPercent >= 0) {
                                            "%${telemetry.batteryPercent}" + if (telemetry.isCharging) " (Şarj)" else ""
                                        } else {
                                            "Bilinmiyor"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMonoFontFamily
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (telemetry.isNetworkConnected) Icons.Filled.Cloud else Icons.Filled.WifiOff,
                                contentDescription = null,
                                tint = if (telemetry.isNetworkConnected) StatusSuccess else StatusWarning,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Ağ: ${if (telemetry.isNetworkConnected) "Çevrimiçi" else "Çevrimdışı"} • Geçici Önbellek: ${telemetry.tempCacheKb} KB",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Button(
                        onClick = onTrimCaches,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("trim_infinity_cache_button")
                    ) {
                        Icon(Icons.Filled.CleaningServices, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Geçici Önbelleği Temizle")
                    }
                }
            }
        }

        item {
            Text(
                text = "Modül Kayıt Defteri (${modules.size} Modül)",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
                    .padding(top = 4.dp)
            )
        }

        items(modules, key = { it.id }) { mod ->
            val pillColor = when (mod.state) {
                InfinityModuleState.ACTIVE -> StatusSuccess
                InfinityModuleState.INSTALLED -> MaterialTheme.colorScheme.primary
                InfinityModuleState.AVAILABLE -> MaterialTheme.colorScheme.secondary
                InfinityModuleState.PREPARING -> StatusWarning
                InfinityModuleState.DISABLED -> MaterialTheme.colorScheme.outline
                InfinityModuleState.ERROR -> StatusError
            }
            UltraGlassCard(
                accentColor = pillColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
                    .testTag("infinity_module_card_${mod.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = mod.titleTr,
                                style = MaterialTheme.typography.titleSmall
                            )
                            UltraStatusPill(text = mod.state.labelTr, color = pillColor)
                        }
                        Text(
                            text = "${mod.categoryTr} • " + if (mod.requiresNetwork) "İnternet Gerektirir" else "Çevrimdışı Hazır",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (mod.detailTr.isNotBlank()) {
                            Text(
                                text = mod.detailTr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Switch(
                        checked = mod.state != InfinityModuleState.DISABLED,
                        onCheckedChange = { onToggleModule(mod.id) },
                        modifier = Modifier.testTag("infinity_module_toggle_${mod.id}")
                    )
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}
