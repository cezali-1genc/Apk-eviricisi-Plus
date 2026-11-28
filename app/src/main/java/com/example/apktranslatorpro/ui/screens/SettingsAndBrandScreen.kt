package com.example.apktranslatorpro.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.apktranslatorpro.data.local.AppUiLanguage
import com.example.apktranslatorpro.data.local.AppUserSettings
import com.example.apktranslatorpro.data.local.TranslationHistoryEntity
import com.example.apktranslatorpro.domain.model.MultiProviderApiConfig
import com.example.apktranslatorpro.domain.model.OnlineProviderPreset
import com.example.apktranslatorpro.domain.model.PerformanceProfile
import com.example.apktranslatorpro.domain.model.ProviderEndpointConfig
import com.example.apktranslatorpro.domain.model.ProviderRuntimeStatus
import com.example.apktranslatorpro.ui.components.PhoneOwnerPermissionsCard
import com.example.apktranslatorpro.ui.components.UltraGlassCard
import com.example.apktranslatorpro.ui.components.UltraStatusPill
import com.example.apktranslatorpro.ui.viewmodel.LinuxEnvUiState
import com.example.apktranslatorpro.ui.viewmodel.MainUiState
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAndBrandScreen(
    uiState: MainUiState,
    settings: AppUserSettings,
    isGuestMode: Boolean = false,
    userDisplayName: String = "",
    userEmail: String? = null,
    providerStatuses: Map<OnlineProviderPreset, ProviderRuntimeStatus> = emptyMap(),
    translationHistory: List<TranslationHistoryEntity> = emptyList(),
    onSignOutClick: () -> Unit = {},
    onUpgradeGuestToGoogleClick: () -> Unit = {},
    onSelectAppUiLanguage: (AppUiLanguage) -> Unit = {},
    onSelectTheme: (AppThemeMode) -> Unit,
    onSelectPerformanceProfile: (PerformanceProfile) -> Unit = {},
    onToggleNeonEffects: (Boolean) -> Unit = {},
    onSaveMultiProviderConfig: (MultiProviderApiConfig) -> Unit = {},
    onTestProviderConnection: (OnlineProviderPreset, ProviderEndpointConfig) -> Unit = { _, _ -> },
    onResetProviderQuota: (OnlineProviderPreset) -> Unit = {},
    onClearTranslationHistory: () -> Unit = {},
    onRegenerateSignerKey: () -> Unit,
    linuxEnvState: LinuxEnvUiState = LinuxEnvUiState(),
    onRunPermissionFixer: () -> Unit = {},
    onOpenLinuxDashboard: () -> Unit = {},
    onRequestSafOutputFolder: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Genel & API, 1 = Geçmiş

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

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("settings_lazy_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("settings_general_tab")
                    ) {
                        Text("Genel & API", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("settings_history_tab")
                    ) {
                        Text("Geçmiş (${translationHistory.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (selectedTab == 1) {
                item {
                    UltraGlassCard(modifier = Modifier.fillMaxWidth()) {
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
                                    Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Çeviri Geçmişi (Room)", style = MaterialTheme.typography.titleLarge)
                                }
                                if (translationHistory.isNotEmpty()) {
                                    TextButton(
                                        onClick = onClearTranslationHistory,
                                        modifier = Modifier.testTag("clear_translation_history_button")
                                    ) {
                                        Icon(Icons.Filled.DeleteSweep, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Temizle")
                                    }
                                }
                            }
                            if (translationHistory.isEmpty()) {
                                Text(
                                    text = "Henüz kaydedilmiş bir çeviri geçmişi yok. APK çevirisi tamamlandığında veya hata oluştuğunda kayıtlar burada listelenir.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(translationHistory, key = { it.id }) { entry ->
                    TranslationHistoryCard(entry = entry)
                }

                item { Spacer(Modifier.height(16.dp)) }
                return@LazyColumn
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isGuestMode) {
                            Text(
                                text = stringResource(
                                    R.string.guest_mode_badge,
                                    settings.guestTranslationsUsed,
                                    AppUserSettings.MAX_GUEST_TRIAL_TRANSLATIONS
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Deneme erişiminde toplam 2 APK çevirisi yapılabilir. Bulut senkronizasyonu ve sınırsız çeviri için Google ile giriş yapın.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onUpgradeGuestToGoogleClick,
                                    modifier = Modifier.testTag("guest_upgrade_google_button")
                                ) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.auth_google_sign_in))
                                }
                                OutlinedButton(
                                    onClick = onSignOutClick,
                                    modifier = Modifier.testTag("sign_out_button")
                                ) {
                                    Text(stringResource(R.string.action_exit_guest))
                                }
                            }
                        } else if (userDisplayName.isNotBlank() || !userEmail.isNullOrBlank()) {
                            Text("Google Hesabı & Bulut Senkronizasyonu", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = userDisplayName.ifBlank { "Oturum Açık" },
                                style = MaterialTheme.typography.titleSmall
                            )
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = onSignOutClick,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Text("Hesaptan Çıkış Yap")
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(stringResource(R.string.settings_app_language_title), style = MaterialTheme.typography.titleLarge)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppUiLanguage.entries.forEach { lang ->
                                val rtlNote = if (lang.isRtl) " (RTL)" else ""
                                FilterChip(
                                    selected = settings.appUiLanguage == lang,
                                    onClick = { onSelectAppUiLanguage(lang) },
                                    label = { Text("${lang.code.uppercase()} • ${lang.label}$rtlNote") },
                                    modifier = Modifier.testTag("ui_lang_${lang.code}")
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Görünüm ve Tema", style = MaterialTheme.typography.titleLarge)
                        }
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
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Text("Infinity Ultra Max Performans Profili", style = MaterialTheme.typography.titleLarge)
                        }
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            PerformanceProfile.entries.forEachIndexed { idx, profile ->
                                SegmentedButton(
                                    selected = settings.performanceProfile == profile,
                                    onClick = { onSelectPerformanceProfile(profile) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, PerformanceProfile.entries.size),
                                    modifier = Modifier.testTag("perf_profile_${profile.name.lowercase()}")
                                ) {
                                    Text(profile.labelTr, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        Text(
                            text = settings.performanceProfile.descriptionTr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Neon Cam & Parlama Efektleri", style = MaterialTheme.typography.titleSmall)
                            Switch(
                                checked = settings.enableNeonEffects,
                                onCheckedChange = onToggleNeonEffects,
                                modifier = Modifier.testTag("toggle_neon_effects")
                            )
                        }
                    }
                }
            }

            item {
                ServiceSettingsScreen(
                    uiState = uiState,
                    multiConfig = settings.multiProviderConfig,
                    providerStatuses = providerStatuses,
                    onSaveMultiConfig = onSaveMultiProviderConfig,
                    onTestProvider = onTestProviderConnection,
                    onResetProviderQuota = onResetProviderQuota
                )
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Yerel APK İmzalama Anahtarı (PKCS#12)", style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            text = "Çıktı APK dosyaları cihazınızda üretilen RSA-2048 X.509 sertifikasıyla APK Signature Scheme v1, v2 ve v3 üzerinden imzalanır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Sertifika SHA-256:\n${uiState.signerCertSha256.ifBlank { "Henüz oluşturulmadı" }}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        OutlinedButton(
                            onClick = onRegenerateSignerKey,
                            modifier = Modifier.testTag("regenerate_key_button")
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Terminal, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text("Terminal, Termux, Nix & AndroidIDE Ortamı", style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            text = linuxEnvState.serviceSnapshot.detailMessageTr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onRunPermissionFixer,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("İzinleri Onar (+x)")
                            }
                            OutlinedButton(
                                onClick = onOpenLinuxDashboard,
                                modifier = Modifier
                                    .weight(1f)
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

@Composable
private fun TranslationHistoryCard(entry: TranslationHistoryEntity) {
    val formattedDate = remember(entry.timestamp) {
        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(entry.timestamp))
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.small,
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
                    Icon(
                        imageVector = if (entry.isSuccess) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = if (entry.isSuccess) StatusSuccess else StatusError
                    )
                    Column {
                        Text(entry.originalApkName, style = MaterialTheme.typography.titleSmall)
                        if (entry.packageName.isNotBlank()) {
                            Text(
                                text = entry.packageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                UltraStatusPill(
                    text = if (entry.isSuccess) "Başarılı" else "Hata",
                    color = if (entry.isSuccess) StatusSuccess else StatusError
                )
            }
            Text(
                text = "Dil: ${entry.targetLanguage} • $formattedDate",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            if (entry.details.isNotBlank()) {
                Text(
                    text = entry.details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CezaliCorporateCard() {
    UltraGlassCard(
        accentColor = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("developer_branding_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("CEZALI 1GENÇ [S-G] ꪜ", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Text(
                text = "SeRhAt GüNeR | Geliştirici",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = "Android • iOS • Web | Yapay Zeka | Oyun • Yazılım • Teknoloji",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "FİKİR → KOD → PROJE → GELECEK",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Text(
                text = "İletişim: cezali.1genc@gmail.com\nWeb: https://website-with-animated-background-rzvm.b12sites.com/\n© 2026 CEZALI 1GENÇ [S-G] ꪜ",
                style = MaterialTheme.typography.bodySmall
            )
            HorizontalDivider()
            Text("Açık Kaynak Bağımlılık ve Lisans Bildirimleri", style = MaterialTheme.typography.titleSmall)
            Text(
                text = "• Android apksig (Apache License 2.0) — APK v1/v2/v3 imzalama ve doğrulama\n" +
                    "• Firebase AI Logic (Gemini 3.8 Flash) & Cloud Firestore — Akıllı çeviri, OCR, kod asistanı ve bulut senkronizasyonu\n" +
                    "• Google ML Kit Translate & Language ID (Google APIs Terms) — Cihaz içi çevrimdışı çeviri ve dil algılama\n" +
                    "• Jetpack Compose, Material 3, Room, DataStore, Navigation (Apache 2.0)\n" +
                    "• OkHttp & Moshi (Apache 2.0) — Çoklu çeviri API istemcisi (DeepL, Google, Microsoft, LibreTranslate)\n" +
                    "• Özel Binary ARSC & AXML Çözümleyici — Saf Kotlin uygulaması (CEZALI 1GENÇ [S-G] ꪜ)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
