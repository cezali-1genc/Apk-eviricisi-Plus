package com.example.apktranslatorpro.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apktranslatorpro.ui.components.UltraGlassCard
import com.example.apktranslatorpro.ui.viewmodel.MainUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess

@Composable
fun AiCodingAssistantScreen(
    uiState: MainUiState,
    onRequestSuggestion: (instruction: String, fileName: String, currentCode: String) -> Unit,
    onClearSuggestion: () -> Unit,
    onApplyApprovedCode: (fileName: String, approvedCode: String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    var fileName by remember { mutableStateOf("res/values/strings.xml") }
    var instruction by remember { mutableStateOf("") }
    var currentCode by remember(uiState.apkMetadata?.packageName) {
        mutableStateOf(
            uiState.apkMetadata?.manifestXmlPreview?.takeIf { it.isNotBlank() }?.take(1600)
                ?: """
                <resources>
                    <string name="app_name">OrnekUygulama</string>
                    <string name="welcome_msg">Merhaba %1${'$'}s</string>
                </resources>
                """.trimIndent()
        )
    }

    val presets = listOf(
        "XML sözdizimi ve kaçış karakterlerini doğrula",
        "RTL (supportsRtl) ve Türkçe karakter uyumluluğu ekle",
        "Kod okunabilirliğini ve yer tutucu güvenliğini iyileştir"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .testTag("ai_coding_assistant_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onBackClick, modifier = Modifier.testTag("ai_assistant_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                    Column {
                        Text("AI Kodlama Asistanı", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Firebase AI Logic (gemini-3.8-flash) • Önce/Sonra Diff Onaylı",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                Surface(
                    color = StatusInfo.copy(alpha = 0.14f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Wifi, contentDescription = null, tint = StatusInfo)
                        Text(
                            text = "AI Kodlama Asistanı bulut Gemini modelini kullanır (aktif internet bağlantısı gereklidir). Hiçbir değişiklik siz onaylamadan uygulanmaz.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            item {
                UltraGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = fileName,
                            onValueChange = { fileName = it },
                            label = { Text("Hedef Dosya Yolu") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            presets.forEach { preset ->
                                AssistChip(
                                    onClick = { instruction = preset },
                                    label = { Text(preset) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = instruction,
                            onValueChange = { instruction = it },
                            label = { Text("Ne yapılmasını istiyorsunuz?") },
                            placeholder = { Text("Örn: Eksik XML kaçış karakterlerini düzelt...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_instruction_input")
                        )

                        OutlinedTextField(
                            value = currentCode,
                            onValueChange = { currentCode = it },
                            label = { Text("Mevcut Kod / XML / JSON / Smali") },
                            textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp),
                            minLines = 8,
                            maxLines = 16,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_code_input")
                        )

                        Button(
                            onClick = { onRequestSuggestion(instruction, fileName, currentCode) },
                            enabled = instruction.isNotBlank() && currentCode.isNotBlank() && !uiState.aiCodingLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("request_ai_suggestion_button")
                        ) {
                            if (uiState.aiCodingLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Gemini Öneri Hazırlıyor...")
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Gemini'den Kod Önerisi İste")
                            }
                        }

                        if (!uiState.aiCodingError.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = uiState.aiCodingError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.aiCodingProposedCode.isNotBlank()) {
                item {
                    val diffLines = remember(currentCode, uiState.aiCodingProposedCode) {
                        JsonStudioHelper.buildSimpleDiff(currentCode, uiState.aiCodingProposedCode)
                    }
                    UltraGlassCard(
                        accentColor = StatusSuccess,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_diff_approval_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Önerilen Değişiklik (Onay Bekliyor)", style = MaterialTheme.typography.titleMedium, color = StatusSuccess)
                            if (uiState.aiCodingExplanation.isNotBlank()) {
                                Text(uiState.aiCodingExplanation, style = MaterialTheme.typography.bodySmall)
                            }
                            HorizontalDivider()
                            Text("Önce / Sonra Satır Farkı:", style = MaterialTheme.typography.labelMedium)
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .horizontalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    if (diffLines.isEmpty()) {
                                        Text(uiState.aiCodingProposedCode, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                                    } else {
                                        diffLines.take(50).forEach { line ->
                                            Text(
                                                text = line,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (line.startsWith("+")) StatusSuccess else StatusError
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onClearSuggestion,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reddet")
                                }
                                Button(
                                    onClick = {
                                        currentCode = uiState.aiCodingProposedCode
                                        onApplyApprovedCode(fileName, uiState.aiCodingProposedCode)
                                        onClearSuggestion()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("approve_apply_ai_code_button")
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Onayla & Uygula")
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
