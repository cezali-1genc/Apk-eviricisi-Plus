package com.example.apktranslatorpro.core.translation

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val CODING_TAG = "GeminiCodingAssistant"
private const val CODING_MODEL = "gemini-3.8-flash"
private const val CODING_TIMEOUT_MS = 60_000L

data class CodingAssistantSuggestion(
    val explanationTr: String,
    val proposedCode: String
)

class GeminiCodingAssistantEngine {

    private val schema = Schema.obj(
        properties = mapOf(
            "explanationTr" to Schema.string(description = "Short Turkish explanation of what was fixed or improved"),
            "proposedCode" to Schema.string(description = "Complete updated file content ready to review in a Before/After diff")
        )
    )

    private val codingModel by lazy {
        Firebase.ai.generativeModel(
            modelName = CODING_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    suspend fun generateCodeSuggestion(
        userInstruction: String,
        fileName: String,
        currentCode: String
    ): CodingAssistantSuggestion {
        val prompt = buildString {
            appendLine("Sen kıdemli bir Android APK analiz, XML, JSON ve Smali geliştirme asistanısın.")
            appendLine("Kullanıcı isteği: $userInstruction")
            appendLine("Aktif dosya adı: $fileName")
            appendLine("Kurallar:")
            appendLine("1. Açıklamayı (explanationTr) net Türkçe yaz.")
            appendLine("2. proposedCode alanına dosyanın tam güncellenmiş içeriğini koy (kullanıcı Before/After diff ile onaylayacak).")
            appendLine("3. XML veya JSON geçerliliğini asla bozma.")
            appendLine("Mevcut kod:")
            appendLine(currentCode.take(12_000))
        }

        try {
            val response = withTimeout(CODING_TIMEOUT_MS) {
                codingModel.generateContent(prompt)
            }
            val raw = response.text ?: throw IllegalStateException("AI asistan yanıtı boş döndü.")
            val root = JSONObject(raw)
            val explanation = root.optString("explanationTr").ifBlank { "Önerilen kod değişikliği hazırlandı." }
            val proposed = root.optString("proposedCode")
            if (proposed.isBlank()) {
                throw IllegalStateException("AI asistan önerilen kod üretmedi.")
            }
            return CodingAssistantSuggestion(
                explanationTr = explanation,
                proposedCode = proposed
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(CODING_TAG, "Coding assistant timed out", e)
            throw IllegalStateException("AI kodlama asistanı 60 saniye zaman aşımına uğradı.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(CODING_TAG, "Coding assistant failed", e)
            throw IllegalStateException(
                "AI kodlama asistanı hatası: ${e.localizedMessage ?: e.message ?: "Bilinmeyen hata"}",
                e
            )
        }
    }
}
