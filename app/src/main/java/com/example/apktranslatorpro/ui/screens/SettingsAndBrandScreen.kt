package com.example.apktranslatorpro.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.apktranslatorpro.data.local.AppUiLanguage
import com.example.apktranslatorpro.data.local.AppUserSettings
import com.example.apktranslatorpro.domain.model.OnlineApiConfig
import com.example.apktranslatorpro.domain.model.OnlineProviderPreset
import com.example.apktranslatorpro.ui.components.PhoneOwnerPermissionsCard
import com.example.apktranslatorpro.ui.components.StudioBannerTone
import com.example.apktranslatorpro.ui.components.StudioCalloutBanner
import com.example.apktranslatorpro.ui.components.StudioSectionHeader
import com.example.apktranslatorpro.ui.components.UltraGlassCard
import com.example.apktranslatorpro.ui.components.UltraStatusPill
import com.example.apktranslatorpro.ui.viewmodel.LinuxEnvUiState
import com.example.apktranslatorpro.ui.viewmodel.MainUiState
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAndBrandScreen(
    uiState: MainUiState,
    settings: AppUserSettings,
    isGuestMode: Boolean = false,
    userDisplayName: String = "",
    userEmail: String? = null,
    onSignOutClick: () -> Unit = {},
    onUpgradeGuestToGoogleClick: () -> Unit = {},
    onSelectAppUiLanguage: (AppUiLanguage) -> Unit = {},
    onSelectTheme: (AppThemeMode) -> Unit,
    onSaveOnlineApiConfig: (OnlineApiConfig) -> Unit,
    onTestOnlineApiConnection: (OnlineApiConfig) -> Unit,
    onRegenerateSignerKey: () -> Unit,
    linuxEnvState: LinuxEnvUiState = LinuxEnvUiState(),
    onRunPermissionFixer: () -> Unit = {},
    onOpenLinuxDashboard: () -> Unit = {},
    onRequestSafOutputFolder: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedPreset by remember { mutableStateOf(settings.onlineApiConfig.preset) }
    var endpointUrl by remember { mutableStateOf(settings.onlineApiConfig.endpointUrl) }
    var apiKey by remember { mutableStateOf(settings.onlineApiConfig.apiKey) }
    var customHeader by remember { mutableStateOf(settings.onlineApiConfig.customHeaderName) }
    var showApiKey by remember { mutableStateOf(false) }

    var notificationGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationGranted = granted
    }
    val installPermissionGranted = remember(settings) {
        runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
    }

    LaunchedEffect(settings.onlineApiConfig) {
        selectedPreset = settings.onlineApiConfig.preset
        endpointUrl = settings.onlineApiConfig.endpointUrl
        apiKey = settings.onlineApiConfig.apiKey
        customHeader = settings.onlineApiConfig.customHeaderName
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .testTag("settings_lazy_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                UltraGlassCard(
                    accentColor = if (isGuestMode) StatusWarning else StatusSuccess,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isGuestMode) {
                            StudioSectionHeader(
                                icon = Icons.Filled.AccountCircle,
                                title = stringResource(
                                    R.string.guest_mode_badge,
                                    settings.guestTranslationsUsed,
                                    AppUserSettings.MAX_GUEST_TRIAL_TRANSLATIONS
                                ),
                                subtitle = "Deneme erişiminde toplam 2 APK çevirisi yapılabilir.",
                                accentColor = StatusWarning,
                                trailing = {
                                    UltraStatusPill(text = "Deneme", color = StatusWarning, showDot = true)
                                }
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onUpgradeGuestToGoogleClick,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("guest_upgrade_google_button")
                                ) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.auth_google_sign_in))
                                }
                                OutlinedButton(
                                    onClick = onSignOutClick,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("sign_out_button")
                                ) {
                                    Text(stringResource(R.string.action_exit_guest))
                                }
                            }
                        } else if (userDisplayName.isNotBlank() || !userEmail.isNullOrBlank()) {
                            StudioSectionHeader(
                                icon = Icons.Filled.AccountCircle,
                                title = userDisplayName.ifBlank { "Oturum Açık" },
                                subtitle = userEmail ?: "Google Hesabı & Bulut Senkronizasyonu",
                                accentColor = StatusSuccess,
                                trailing = {
                                    UltraStatusPill(text = "Cloud Sync", color = StatusSuccess, showDot = true)
                                }
                            )
                            OutlinedButton(
                                onClick = onSignOutClick,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("sign_out_button")
                            ) {
                                Text("Hesaptan Çıkış Yap")
                            }
                        }
                    }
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
                            icon = Icons.Filled.Translate,
                            title = stringResource(R.string.settings_app_language_title),
                            subtitle = "Anlık arayüz yerelleştirmesi",
                            accentColor = MaterialTheme.colorScheme.primary
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            AppUiLanguage.entries.forEachIndexed { idx, lang ->
                                SegmentedButton(
                                    selected = settings.appUiLanguage == lang,
                                    onClick = { onSelectAppUiLanguage(lang) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, AppUiLanguage.entries.size),
                                    modifier = Modifier.testTag("ui_lang_${lang.code}")
                                ) {
                                    Text("${lang.code.uppercase()} • ${lang.label}")
                                }
                            }
                        }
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
                            icon = Icons.Filled.DarkMode,
                            title = "Görünüm ve Tema",
                            subtitle = "Karanlık Obsidian Studio, Aydınlık veya Sistem",
                            accentColor = MaterialTheme.colorScheme.secondary
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            AppThemeMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = settings.themeMode == mode,
                                    onClick = { onSelectTheme(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, AppThemeMode.entries.size),
                                    modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                                ) {
                                    Text(mode.labelTr)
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
                            icon = Icons.Filled.CloudQueue,
                            title = "Çevrimiçi Çeviri API Yapılandırması",
                            subtitle = "Android Keystore AES-256-GCM ile şifrelenerek saklanır",
                            accentColor = StatusInfo
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OnlineProviderPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = selectedPreset == preset,
                                    onClick = {
                                        selectedPreset = preset
                                        if (preset.defaultUrl.isNotBlank()) {
                                            endpointUrl = preset.defaultUrl
                                        }
                                    },
                                    label = { Text(preset.displayName) }
                                )
                            }
                        }

                        Text(
                            text = selectedPreset.descriptionTr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = endpointUrl,
                            onValueChange = { endpointUrl = it },
                            label = { Text("API Uç Nokta Adresi (HTTPS)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("api_endpoint_input")
                        )

                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            label = { Text("API Anahtarı (İsteğe bağlı / Sağlayıcıya göre)") },
                            singleLine = true,
                            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showApiKey = !showApiKey }) {
                                    Icon(
                                        imageVector = if (showApiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Anahtarı göster/gizle"
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("api_key_input")
                        )

                        if (selectedPreset == OnlineProviderPreset.CUSTOM_JSON ||
                            selectedPreset == OnlineProviderPreset.MICROSOFT_TRANSLATOR
                        ) {
                            OutlinedTextField(
                                value = customHeader,
                                onValueChange = { customHeader = it },
                                label = {
                                    Text(
                                        if (selectedPreset == OnlineProviderPreset.MICROSOFT_TRANSLATOR) {
                                            "Azure Bölgesi (örn: westeurope, global — Ocp-Apim-Subscription-Region)"
                                        } else {
                                            "Yetkilendirme Başlık Adı (örn: Authorization veya X-API-Key)"
                                        }
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        val draftConfig = OnlineApiConfig(
                            preset = selectedPreset,
                            endpointUrl = endpointUrl,
                            apiKey = apiKey,
                            customHeaderName = customHeader
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onSaveOnlineApiConfig(draftConfig) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("save_api_config_button")
                            ) {
                                Text("Şifreli Kaydet")
                            }
                            OutlinedButton(
                                onClick = { onTestOnlineApiConnection(draftConfig) },
                                enabled = !uiState.isTestingApi,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("test_api_button")
                            ) {
                                Text(if (uiState.isTestingApi) "Test Ediliyor..." else "Bağlantıyı Test Et")
                            }
                        }

                        if (!uiState.apiTestMessage.isNullOrBlank()) {
                            StudioCalloutBanner(
                                text = uiState.apiTestMessage,
                                tone = if (uiState.apiTestMessage.contains("başarılı", ignoreCase = true)) {
                                    StudioBannerTone.SUCCESS
                                } else {
                                    StudioBannerTone.INFO
                                }
                            )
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
                            icon = Icons.Filled.Key,
                            title = "Yerel APK İmzalama Anahtarı (PKCS#12)",
                            subtitle = "RSA-2048 X.509 sertifikasıyla APK Signature Scheme v1/v2/v3",
                            accentColor = MaterialTheme.colorScheme.tertiary
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Sertifika SHA-256:\n${uiState.signerCertSha256.ifBlank { "Henüz oluşturulmadı" }}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        OutlinedButton(
                            onClick = onRegenerateSignerKey,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("regenerate_key_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Yeni İmza Anahtarı Üret")
                        }
                    }
                }
            }

            item {
                PhoneOwnerPermissionsCard(
                    notificationGranted = notificationGranted,
                    installPermissionGranted = installPermissionGranted,
                    hasSafOutputFolder = !settings.outputTreeUri.isNullOrBlank(),
                    outputFolderLabel = settings.outputTreeLabel,
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            notificationGranted = true
                        }
                    },
                    onRequestInstallPermission = {
                        runCatching {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:${context.packageName}")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        }
                    },
                    onRequestSafOutputFolder = onRequestSafOutputFolder
                )
            }

            item {
                UltraGlassCard(
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioSectionHeader(
                            icon = Icons.Filled.Terminal,
                            title = "Terminal, Termux, Nix & AndroidIDE Ortamı",
                            subtitle = linuxEnvState.serviceSnapshot.detailMessageTr,
                            accentColor = MaterialTheme.colorScheme.secondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onRunPermissionFixer,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("İzinleri Onar (+x)")
                            }
                            OutlinedButton(
                                onClick = onOpenLinuxDashboard,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_open_linux_dashboard_button")
                            ) {
                                Text("Linux Panelini Aç")
                            }
                        }
                    }
                }
            }

            item {
                CezaliCorporateCard()
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CezaliCorporateCard() {
    val licenses = remember {
        listOf(
            "Android apksig (Apache 2.0)" to "APK v1/v2/v3 imzalama ve doğrulama",
            "Firebase AI Logic & Firestore" to "Gemini 3.8 Flash analizi ve bulut senkronizasyonu",
            "Google ML Kit Translate & ID" to "Cihaz içi çevrimdışı çeviri ve dil algılama",
            "Jetpack Compose & Room" to "Material 3 arayüz, DataStore ve yerel önbellek",
            "OkHttp & Moshi (Apache 2.0)" to "Çevrimiçi çeviri API istemcisi",
            "Binary ARSC & AXML Codec" to "Saf Kotlin uygulaması (Cezalı 1Genç)"
        )
    }

    UltraGlassCard(
        accentColor = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StudioSectionHeader(
                icon = Icons.Filled.Info,
                title = "CEZALI 1GENÇ • Kurumsal & Lisanslar",
                subtitle = "DİJİTAL TEKNOLOJİ • YAZILIM • ANDROID • PROJE GELİŞTİRME",
                accentColor = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "İşletme Sahibi: Serhat Güner — Cezalı 1Genç; Android yazılımları, mobil uygulamalar, teknik arşivler ve yazılım geliştirme projeleri üreten bağımsız dijital teknoloji platformudur.",
                style = MaterialTheme.typography.bodySmall
            )
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "TEKNOLOJİYİ KEŞFET. YAZILIMI GELİŞTİR. DİJİTAL DÜNYAYI YÖNET.",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("Açık Kaynak Bağımlılık ve Lisans Bildirimleri", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                licenses.forEach { (lib, role) ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(lib, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(role, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
