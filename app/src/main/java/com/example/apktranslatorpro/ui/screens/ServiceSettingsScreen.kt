package com.example.apktranslatorpro.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.apktranslatorpro.domain.model.MultiProviderApiConfig
import com.example.apktranslatorpro.domain.model.OnlineProviderPreset
import com.example.apktranslatorpro.domain.model.ProviderEndpointConfig
import com.example.apktranslatorpro.domain.model.ProviderRuntimeStatus
import com.example.apktranslatorpro.ui.components.UltraGlassCard
import com.example.apktranslatorpro.ui.components.UltraStatusPill
import com.example.apktranslatorpro.ui.viewmodel.MainUiState
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

/**
 * API Fix V2 — Multi-Provider Translation API Management Panel.
 * Supports DeepL Free/Pro, Google Cloud v2, Microsoft Translator v3, LibreTranslate, and Custom REST
 * with AES-256-GCM encrypted persistence, automatic failover on HTTP 456 / quota limits,
 * masked API key inputs, and per-provider live connection testing.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServiceSettingsScreen(
    uiState: MainUiState,
    multiConfig: MultiProviderApiConfig,
    providerStatuses: Map<OnlineProviderPreset, ProviderRuntimeStatus>,
    onSaveMultiConfig: (MultiProviderApiConfig) -> Unit,
    onTestProvider: (OnlineProviderPreset, ProviderEndpointConfig) -> Unit,
    onResetProviderQuota: (OnlineProviderPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    var primaryPreset by remember { mutableStateOf(multiConfig.primaryPreset) }
    var autoFailoverEnabled by remember { mutableStateOf(multiConfig.autoFailoverEnabled) }
    var activeFocusPreset by remember { mutableStateOf(multiConfig.primaryPreset) }
    val providerDrafts = remember {
        mutableStateMapOf<OnlineProviderPreset, ProviderEndpointConfig>().apply {
            OnlineProviderPreset.entries.forEach { p -> put(p, multiConfig.resolveConfig(p)) }
        }
    }
    val revealedKeys = remember { mutableStateMapOf<OnlineProviderPreset, Boolean>() }

    LaunchedEffect(multiConfig) {
        primaryPreset = multiConfig.primaryPreset
        autoFailoverEnabled = multiConfig.autoFailoverEnabled
        if (activeFocusPreset !in OnlineProviderPreset.entries) {
            activeFocusPreset = multiConfig.primaryPreset
        }
        OnlineProviderPreset.entries.forEach { p ->
            providerDrafts[p] = multiConfig.resolveConfig(p)
        }
    }

    fun buildDraftMultiConfig(): MultiProviderApiConfig {
        val map = OnlineProviderPreset.entries.associateWith { p ->
            providerDrafts[p] ?: multiConfig.resolveConfig(p)
        }
        return MultiProviderApiConfig(
            primaryPreset = primaryPreset,
            autoFailoverEnabled = autoFailoverEnabled,
            providers = map
        )
    }

    UltraGlassCard(
        accentColor = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .fillMaxWidth()
            .testTag("service_settings_panel")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    Icon(Icons.Filled.CloudQueue, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = "Çoklu Çeviri API Yönetimi (API Fix V2)",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "DeepL (HTTP 456 akıllı geçiş), Google v2, Microsoft v3, LibreTranslate & Özel REST",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                UltraStatusPill(
                    text = if (autoFailoverEnabled) "Oto-Geçiş Aktif" else "Tekil Mod",
                    color = if (autoFailoverEnabled) StatusSuccess else StatusWarning
                )
            }

            if (!uiState.failoverBannerMessage.isNullOrBlank()) {
                Surface(
                    color = StatusWarning.copy(alpha = 0.16f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_failover_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.AutoFixHigh, contentDescription = null, tint = StatusWarning)
                        Text(
                            text = uiState.failoverBannerMessage,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Akıllı Otomatik Sağlayıcı Geçişi (Failover)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "HTTP 456 (DeepL kota) veya HTTP 429 alındığında geçici devre dışı bırakıp sonraki aktif API'ye geçer.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoFailoverEnabled,
                        onCheckedChange = { autoFailoverEnabled = it },
                        modifier = Modifier.testTag("auto_failover_switch")
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OnlineProviderPreset.entries.forEach { preset ->
                    val status = providerStatuses[preset]
                    val badgeSuffix = when {
                        status?.isQuotaExceeded == true -> " [456]"
                        status?.isTemporarilyDisabled == true -> " [Durduruldu]"
                        primaryPreset == preset -> " ★"
                        else -> ""
                    }
                    FilterChip(
                        selected = activeFocusPreset == preset,
                        onClick = { activeFocusPreset = preset },
                        label = { Text("${preset.displayName}$badgeSuffix") },
                        modifier = Modifier.testTag("provider_chip_${preset.name.lowercase()}")
                    )
                }
            }

            // Show active focused provider detail editor (using primary Robolectric tags), plus compact cards for all other providers
            val focusedDraft = providerDrafts[activeFocusPreset] ?: multiConfig.resolveConfig(activeFocusPreset)
            val focusedStatus = providerStatuses[activeFocusPreset]
            ProviderCardEditor(
                preset = activeFocusPreset,
                draft = focusedDraft,
                isPrimary = primaryPreset == activeFocusPreset,
                isKeyVisible = revealedKeys[activeFocusPreset] == true,
                status = focusedStatus,
                testResultMessage = uiState.providerTestMessages[activeFocusPreset] ?: uiState.apiTestMessage,
                isTesting = uiState.testingProviderPreset == activeFocusPreset || uiState.isTestingApi,
                useLegacyPrimaryTestTags = true,
                onUpdateDraft = { updated -> providerDrafts[activeFocusPreset] = updated },
                onSetAsPrimary = {
                    primaryPreset = activeFocusPreset
                    val current = providerDrafts[activeFocusPreset] ?: focusedDraft
                    providerDrafts[activeFocusPreset] = current.copy(isEnabled = true)
                },
                onToggleKeyVisibility = {
                    revealedKeys[activeFocusPreset] = !(revealedKeys[activeFocusPreset] == true)
                },
                onTestClick = { onTestProvider(activeFocusPreset, focusedDraft) },
                onResetQuotaClick = { onResetProviderQuota(activeFocusPreset) }
            )

            HorizontalDivider()
            Text(
                text = "Tüm Yapılandırılmış Sağlayıcı Kartları",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )

            OnlineProviderPreset.entries.forEach { preset ->
                if (preset == activeFocusPreset) return@forEach
                val draft = providerDrafts[preset] ?: multiConfig.resolveConfig(preset)
                val status = providerStatuses[preset]
                ProviderCardEditor(
                    preset = preset,
                    draft = draft,
                    isPrimary = primaryPreset == preset,
                    isKeyVisible = revealedKeys[preset] == true,
                    status = status,
                    testResultMessage = uiState.providerTestMessages[preset],
                    isTesting = uiState.testingProviderPreset == preset,
                    useLegacyPrimaryTestTags = false,
                    onUpdateDraft = { updated -> providerDrafts[preset] = updated },
                    onSetAsPrimary = {
                        primaryPreset = preset
                        providerDrafts[preset] = draft.copy(isEnabled = true)
                    },
                    onToggleKeyVisibility = {
                        revealedKeys[preset] = !(revealedKeys[preset] == true)
                    },
                    onTestClick = { onTestProvider(preset, draft) },
                    onResetQuotaClick = { onResetProviderQuota(preset) }
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Tüm API anahtarları Android Keystore AES-256-GCM ile şifrelenerek saklanır.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = { onSaveMultiConfig(buildDraftMultiConfig()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_api_config_button")
            ) {
                Text("Tüm API Yapılandırmasını Şifreli Kaydet")
            }
        }
    }
}

@Composable
private fun ProviderCardEditor(
    preset: OnlineProviderPreset,
    draft: ProviderEndpointConfig,
    isPrimary: Boolean,
    isKeyVisible: Boolean,
    status: ProviderRuntimeStatus?,
    testResultMessage: String?,
    isTesting: Boolean,
    useLegacyPrimaryTestTags: Boolean,
    onUpdateDraft: (ProviderEndpointConfig) -> Unit,
    onSetAsPrimary: () -> Unit,
    onToggleKeyVisibility: () -> Unit,
    onTestClick: () -> Unit,
    onResetQuotaClick: () -> Unit
) {
    val statusLabel: String
    val statusColor = when {
        status?.isQuotaExceeded == true -> {
            statusLabel = "Kota Aşıldı (HTTP ${status.lastHttpCode ?: 456})"
            StatusError
        }
        status?.isTemporarilyDisabled == true -> {
            statusLabel = "Geçici Devre Dışı (HTTP ${status.lastHttpCode ?: 429})"
            StatusWarning
        }
        status?.lastHttpCode != null && status.lastHttpCode >= 400 -> {
            statusLabel = "Hata: HTTP ${status.lastHttpCode}"
            StatusError
        }
        draft.isConfigured() -> {
            statusLabel = "Aktif & Hazır"
            StatusSuccess
        }
        draft.isEnabled -> {
            statusLabel = "Anahtar / Adres Eksik"
            StatusInfo
        }
        else -> {
            statusLabel = "Pasif"
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isPrimary) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            }
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("provider_card_${preset.name.lowercase()}")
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
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(preset.displayName, style = MaterialTheme.typography.titleMedium)
                        if (isPrimary) {
                            UltraStatusPill(text = "Birincil", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Text(
                        text = preset.descriptionTr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = draft.isEnabled,
                    onCheckedChange = { enabled -> onUpdateDraft(draft.copy(isEnabled = enabled)) },
                    modifier = Modifier.testTag("provider_enable_${preset.name.lowercase()}")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                UltraStatusPill(text = statusLabel, color = statusColor)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!isPrimary) {
                        TextButton(onClick = onSetAsPrimary) {
                            Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Birincil Yap")
                        }
                    }
                    if (status?.isQuotaExceeded == true || status?.isTemporarilyDisabled == true) {
                        TextButton(
                            onClick = onResetQuotaClick,
                            modifier = Modifier.testTag("reset_quota_${preset.name.lowercase()}")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Kotayı Sıfırla")
                        }
                    }
                }
            }

            if (!status?.lastErrorMessageTr.isNullOrBlank()) {
                Surface(
                    color = StatusError.copy(alpha = 0.14f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = StatusError, modifier = Modifier.size(16.dp))
                        Text(
                            text = status?.lastErrorMessageTr ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            OutlinedTextField(
                value = draft.endpointUrl,
                onValueChange = { onUpdateDraft(draft.copy(endpointUrl = it)) },
                label = { Text("API Adresi (HTTPS)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(if (useLegacyPrimaryTestTags) "api_endpoint_input" else "provider_url_${preset.name.lowercase()}")
            )

            OutlinedTextField(
                value = draft.apiKey,
                onValueChange = { onUpdateDraft(draft.copy(apiKey = it)) },
                label = {
                    Text(if (preset.requiresKey) "API Anahtarı (Zorunlu • Gizli)" else "API Anahtarı (İsteğe bağlı • Gizli)")
                },
                singleLine = true,
                visualTransformation = if (isKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = onToggleKeyVisibility) {
                        Icon(
                            imageVector = if (isKeyVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = "API anahtarını göster veya gizle"
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(if (useLegacyPrimaryTestTags) "api_key_input" else "provider_key_${preset.name.lowercase()}")
            )

            if (preset == OnlineProviderPreset.MICROSOFT_TRANSLATOR || preset == OnlineProviderPreset.CUSTOM_JSON) {
                OutlinedTextField(
                    value = draft.regionOrHeader,
                    onValueChange = { onUpdateDraft(draft.copy(regionOrHeader = it)) },
                    label = {
                        Text(
                            if (preset == OnlineProviderPreset.MICROSOFT_TRANSLATOR) {
                                "Azure Bölge Kodu (örn: westeurope, global)"
                            } else {
                                "Yetkilendirme Başlık Adı (örn: Authorization, X-API-Key)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedButton(
                onClick = onTestClick,
                enabled = !isTesting,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(if (useLegacyPrimaryTestTags) "test_api_button" else "test_provider_${preset.name.lowercase()}")
            ) {
                if (isTesting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Bağlantı Test Ediliyor...")
                } else {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("${preset.displayName} Bağlantısını Test Et")
                }
            }

            if (!testResultMessage.isNullOrBlank()) {
                val isOk = testResultMessage.contains("başarılı", ignoreCase = true) ||
                    testResultMessage.contains("doğrulandı", ignoreCase = true)
                Surface(
                    color = (if (isOk) StatusSuccess else StatusWarning).copy(alpha = 0.14f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isOk) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                            contentDescription = null,
                            tint = if (isOk) StatusSuccess else StatusWarning,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(testResultMessage, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
