package com.example.apktranslatorpro.ui.screens

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.text.Html
import android.text.TextUtils
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.apktranslatorpro.data.local.RecentApkEntity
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
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusSuccess
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ToolkitUtilityModuleScreen(
    module: ToolkitModule,
    uiState: MainUiState,
    buildState: BuildProcessUiState,
    recentApks: List<RecentApkEntity>,
    onDecompileApk: () -> Unit,
    onExportWorkspaceZip: (Uri) -> Unit,
    onRebuildAndSignApk: () -> Unit,
    onRegenerateSignerKey: () -> Unit,
    onDeleteRecentApk: (String) -> Unit,
    onClearRecentApks: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    val context = LocalContext.current
    val workspace = buildState.workspace
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var entryQuery by remember { mutableStateOf("") }

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { targetUri ->
        if (targetUri != null) {
            onExportWorkspaceZip(targetUri)
            statusMessage = "Proje ZIP dışa aktarma başlatıldı."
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
                .testTag("toolkit_util_module_${module.id}"),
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
                            .testTag("util_back_button")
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
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            statusMessage?.takeIf { it.isNotBlank() }?.let { msg ->
                item {
                    StudioCalloutBanner(
                        text = msg,
                        tone = if (msg.contains("verilmedi", ignoreCase = true) || msg.contains("gönderilemedi", ignoreCase = true)) {
                            StudioBannerTone.WARNING
                        } else {
                            StudioBannerTone.SUCCESS
                        }
                    )
                }
            }

            when (module) {
                ToolkitModule.DEVELOPER_BROWSER -> {
                    item {
                        UltraGlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                StudioSectionHeader(
                                    icon = Icons.Filled.FolderOpen,
                                    title = "APK Dosya Tarayıcısı",
                                    subtitle = "Çıkarılmış arşiv dizinindeki tüm dosyaları arayın"
                                )
                                if (workspace == null) {
                                    StudioEmptyState(
                                        icon = Icons.Filled.FolderOpen,
                                        title = "Çalışma Alanı Çıkarılmadı",
                                        subtitle = "Arşiv içeriğini taramak için önce APK'yı decompile edin.",
                                        actionLabel = if (uiState.selectedApkUri != null) "APK'yı Decompile Et" else null,
                                        onAction = if (uiState.selectedApkUri != null) onDecompileApk else null
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        StudioMetricTile(
                                            label = "Toplam Öğe",
                                            value = "${workspace.allEntries.size}",
                                            modifier = Modifier.weight(1f)
                                        )
                                        StudioMetricTile(
                                            label = "XML",
                                            value = "${workspace.resXmlFiles.size}",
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
                                    OutlinedTextField(
                                        value = entryQuery,
                                        onValueChange = { entryQuery = it },
                                        label = { Text("Dosya Yolu Ara (örn: res/layout, assets)") },
                                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                        trailingIcon = {
                                            if (entryQuery.isNotEmpty()) {
                                                IconButton(
                                                    onClick = { entryQuery = "" },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(Icons.Filled.Close, contentDescription = "Temizle")
                                                }
                                            }
                                        },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                    if (workspace != null) {
                        val q = entryQuery.trim().lowercase()
                        val filteredEntries = if (q.isEmpty()) {
                            workspace.allEntries.take(150)
                        } else {
                            workspace.allEntries.filter { it.lowercase().contains(q) }.take(150)
                        }
                        items(filteredEntries) { entry ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = entry,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }

                ToolkitModule.APK_SIGNER -> {
                    item {
                        UltraGlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                StudioSectionHeader(
                                    icon = Icons.Filled.Security,
                                    title = "APK Signature Scheme v1/v2/v3",
                                    subtitle = "Yerel PKCS#12 RSA-2048 imzalama motoru",
                                    trailing = {
                                        UltraStatusPill(text = "RSA-2048", color = StatusSuccess, showDot = true)
                                    }
                                )
                                StudioCodeBox(
                                    code = uiState.signerCertSha256.ifBlank { "Hazırlanıyor..." },
                                    languageLabel = "SHA-256",
                                    maxHeightDp = 120
                                )
                                Button(
                                    onClick = onRebuildAndSignApk,
                                    enabled = uiState.apkMetadata != null && !uiState.isRunning,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Mevcut APK'yı Yeniden İmzala")
                                }
                                OutlinedButton(onClick = onRegenerateSignerKey, modifier = Modifier.fillMaxWidth()) {
                                    Text("Yeni RSA-2048 İmza Anahtarı Üret")
                                }
                            }
                        }
                    }
                }

                ToolkitModule.ZIP_MANAGER -> {
                    item {
                        UltraGlassCard(accentColor = MaterialTheme.colorScheme.secondary) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                StudioSectionHeader(
                                    icon = Icons.Filled.FolderZip,
                                    title = "ZIP Arşiv & Proje Dışa Aktarıcı",
                                    subtitle = "Çıkarılmış proje dizinini tam arşiv olarak SAF üzerinden dışa aktarın",
                                    accentColor = MaterialTheme.colorScheme.secondary
                                )
                                if (workspace == null) {
                                    StudioEmptyState(
                                        icon = Icons.Filled.FolderZip,
                                        title = "Decompile Çalışma Alanı Yok",
                                        subtitle = "ZIP olarak dışa aktarmak için önce APK'yı decompile edin.",
                                        actionLabel = if (uiState.selectedApkUri != null) "APK'yı Decompile Et" else null,
                                        onAction = if (uiState.selectedApkUri != null) onDecompileApk else null
                                    )
                                } else {
                                    StudioMetricTile(
                                        label = "Arşivlenmeye Hazır Giriş",
                                        value = "${workspace.allEntries.size} dosya",
                                        accentColor = StatusSuccess,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            val pkg = uiState.apkMetadata?.packageName ?: "apk_workspace"
                                            exportZipLauncher.launch("${pkg}_decompiled.zip")
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("export_workspace_zip_button")
                                    ) {
                                        Icon(Icons.Filled.FolderZip, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Decompile Projesini ZIP Olarak Kaydet")
                                    }
                                }
                            }
                        }
                    }
                }

                ToolkitModule.BACKUP_RESTORE -> {
                    item {
                        val fmt = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
                        UltraGlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                StudioSectionHeader(
                                    icon = Icons.Filled.History,
                                    title = "Room İşlem & SHA-256 Geçmişi (${recentApks.size})",
                                    subtitle = "Cihazda işlenen son APK özetleri",
                                    trailing = {
                                        if (recentApks.isNotEmpty()) {
                                            TextButton(onClick = onClearRecentApks) { Text("Tümünü Sil") }
                                        }
                                    }
                                )
                                if (recentApks.isEmpty()) {
                                    StudioEmptyState(
                                        icon = Icons.Filled.History,
                                        title = "Henüz Geçmiş Kaydı Yok",
                                        subtitle = "APK açıp çevirdiğinizde SHA-256 özetleri burada listelenir."
                                    )
                                } else {
                                    recentApks.forEach { apk ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = "${apk.appLabel} (${apk.fileName})",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = "${apk.packageName} • ${apk.lastAction}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Text(
                                                        text = "SHA-256: ${apk.sha256Hex.take(18)}... • ${fmt.format(Date(apk.modifiedAtMillis))}",
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onDeleteRecentApk(apk.sha256Hex) },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "Kaydı sil", tint = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ToolkitModule.NOTIFICATION_MAKER -> {
                    item {
                        NotificationMakerCard(onStatus = { statusMessage = it })
                    }
                }

                ToolkitModule.TOAST_MAKER -> {
                    item {
                        var message by remember { mutableStateOf("Apk Çeviricisi Plus — Test Toast Mesajı") }
                        UltraGlassCard(accentColor = MaterialTheme.colorScheme.tertiary) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                StudioSectionHeader(
                                    icon = Icons.Filled.NotificationsActive,
                                    title = "Toast Mesajı Üretici",
                                    subtitle = "Android sistem Toast önizlemesini anında tetikleyin",
                                    accentColor = MaterialTheme.colorScheme.tertiary
                                )
                                OutlinedTextField(
                                    value = message,
                                    onValueChange = { message = it },
                                    label = { Text("Toast Mesajı") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                        statusMessage = "Toast mesajı ekranda gösterildi."
                                    },
                                    enabled = message.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Toast Göster")
                                }
                            }
                        }
                    }
                }

                ToolkitModule.BASE64_TOOLS -> {
                    item {
                        var input by remember { mutableStateOf("") }
                        var output by remember { mutableStateOf("") }
                        UltraGlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                StudioSectionHeader(
                                    icon = Icons.Filled.Security,
                                    title = "Base64 Encode / Decode",
                                    subtitle = "UTF-8 metinleri hızlıca kodlayın veya çözün",
                                    trailing = {
                                        if (output.isNotEmpty()) {
                                            IconButton(
                                                onClick = {
                                                    val next = output
                                                    output = input
                                                    input = next
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Filled.SwapVert, contentDescription = "Girdi ve çıktıyı değiştir")
                                            }
                                        }
                                    }
                                )
                                OutlinedTextField(
                                    value = input,
                                    onValueChange = { input = it },
                                    label = { Text("Girdi Metni veya Base64") },
                                    minLines = 3,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("base64_input")
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            output = Base64.encodeToString(input.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("base64_encode_button")
                                    ) { Text("Encode") }
                                    OutlinedButton(
                                        onClick = {
                                            output = runCatching {
                                                String(Base64.decode(input.trim(), Base64.DEFAULT), Charsets.UTF_8)
                                            }.getOrElse { "Geçersiz Base64 verisi" }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("base64_decode_button")
                                    ) { Text("Decode") }
                                }
                                OutlinedTextField(
                                    value = output,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Sonuç") },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { copyToClipboard(context, "Base64", output); statusMessage = "Panoya kopyalandı." },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = "Kopyala")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                ToolkitModule.HTML_ENCODER -> {
                    item {
                        var input by remember { mutableStateOf("") }
                        var output by remember { mutableStateOf("") }
                        UltraGlassCard(accentColor = MaterialTheme.colorScheme.secondary) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                StudioSectionHeader(
                                    icon = Icons.Filled.Security,
                                    title = "HTML Escape / Unescape",
                                    subtitle = "Android XML & HTML metin varlıklarını dönüştürün",
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    trailing = {
                                        if (output.isNotEmpty()) {
                                            IconButton(
                                                onClick = {
                                                    val next = output
                                                    output = input
                                                    input = next
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Filled.SwapVert, contentDescription = "Girdi ve çıktıyı değiştir")
                                            }
                                        }
                                    }
                                )
                                OutlinedTextField(
                                    value = input,
                                    onValueChange = { input = it },
                                    label = { Text("HTML veya Düz Metin") },
                                    minLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { output = TextUtils.htmlEncode(input) },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("HTML Escape") }
                                    OutlinedButton(
                                        onClick = {
                                            output = Html.fromHtml(input, Html.FROM_HTML_MODE_LEGACY).toString()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Unescape") }
                                }
                                OutlinedTextField(
                                    value = output,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Sonuç") },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { copyToClipboard(context, "HTML", output); statusMessage = "Panoya kopyalandı." },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = "Kopyala")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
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
private fun NotificationMakerCard(onStatus: (String) -> Unit) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("Apk Çeviricisi Plus") }
    var body by remember { mutableStateOf("APK araç kutusu test bildirimi başarıyla tetiklendi.") }

    fun sendNotification() {
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: throw IllegalStateException("Bildirim servisi kullanılamıyor.")
            val channelId = "apk_toolkit_notifications"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ch = NotificationChannel(channelId, "Toolkit Bildirimleri", NotificationManager.IMPORTANCE_DEFAULT)
                nm.createNotificationChannel(ch)
            }
            val notif = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_apk_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .build()
            nm.notify(1042, notif)
        }.onSuccess {
            onStatus("Sistem bildirimi gönderildi.")
        }.onFailure { err ->
            onStatus("Bildirim gönderilemedi: ${err.message ?: "Bilinmeyen hata"}")
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) sendNotification() else onStatus("Bildirim izni verilmedi.")
    }

    UltraGlassCard(accentColor = MaterialTheme.colorScheme.primary) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            StudioSectionHeader(
                icon = Icons.Filled.NotificationsActive,
                title = "Bildirim Oluşturucu",
                subtitle = "Bildirim kanalı ve izin akışını cihazda test edin"
            )
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Bildirim Başlığı") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Bildirim İçeriği") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        sendNotification()
                    }
                },
                enabled = title.isNotBlank() && body.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Bildirim Gönder")
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
