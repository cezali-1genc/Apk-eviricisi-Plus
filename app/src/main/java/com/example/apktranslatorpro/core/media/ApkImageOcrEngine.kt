package com.example.apktranslatorpro.core.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.Log
import com.example.apktranslatorpro.domain.model.LanguageOption
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val OCR_TAG = "ApkImageOcrEngine"
private const val OCR_MODEL = "gemini-3.8-flash"
private const val OCR_TIMEOUT_MS = 60_000L

data class OcrTextRegion(
    val id: Int,
    val originalText: String,
    val translatedText: String,
    val xRatio: Float,
    val yRatio: Float,
    val wRatio: Float,
    val hRatio: Float
)

class ApkImageOcrEngine {

    private val ocrSchema = Schema.obj(
        properties = mapOf(
            "detectedLanguage" to Schema.string(description = "Detected primary language name or code"),
            "regions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "originalText" to Schema.string(description = "Exact text visible in image"),
                        "translatedText" to Schema.string(description = "Translated text in target language"),
                        "xRatio" to Schema.double(description = "Normalized X start coordinate between 0.0 and 0.9"),
                        "yRatio" to Schema.double(description = "Normalized Y start coordinate between 0.0 and 0.9"),
                        "wRatio" to Schema.double(description = "Normalized width between 0.05 and 1.0"),
                        "hRatio" to Schema.double(description = "Normalized height between 0.05 and 0.5")
                    )
                ),
                description = "List of detected text regions inside the APK graphic"
            )
        )
    )

    private val ocrModel by lazy {
        Firebase.ai.generativeModel(
            modelName = OCR_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = ocrSchema
            }
        )
    }

    suspend fun extractAndTranslateText(
        bitmap: Bitmap,
        targetLanguage: LanguageOption
    ): Pair<String, List<OcrTextRegion>> {
        val prompt = buildString {
            appendLine("Inspect this Android APK image asset carefully for visible text/labels.")
            appendLine("Detect every readable text segment, translate it naturally into ${targetLanguage.displayNameTr} (${targetLanguage.code}), and estimate normalized bounding box coordinates (xRatio, yRatio, wRatio, hRatio from 0.0 to 1.0).")
            appendLine("If no text is visible in the image, return an empty regions array and detectedLanguage='none'.")
        }

        try {
            val response = withTimeout(OCR_TIMEOUT_MS) {
                ocrModel.generateContent(
                    content {
                        image(bitmap)
                        text(prompt)
                    }
                )
            }
            val rawJson = response.text
                ?: throw IllegalStateException("Gemini OCR yanıtı boş döndü.")
            val root = JSONObject(rawJson)
            val detectedLang = root.optString("detectedLanguage", "unknown")
            val arr = root.optJSONArray("regions")
            val regions = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val orig = obj.optString("originalText").trim()
                        val tr = obj.optString("translatedText").trim()
                        if (orig.isNotEmpty()) {
                            add(
                                OcrTextRegion(
                                    id = i,
                                    originalText = orig,
                                    translatedText = tr.ifEmpty { orig },
                                    xRatio = obj.optDouble("xRatio", 0.1).toFloat().coerceIn(0.02f, 0.9f),
                                    yRatio = obj.optDouble("yRatio", 0.1 + i * 0.15).toFloat().coerceIn(0.02f, 0.9f),
                                    wRatio = obj.optDouble("wRatio", 0.5).toFloat().coerceIn(0.08f, 0.96f),
                                    hRatio = obj.optDouble("hRatio", 0.12).toFloat().coerceIn(0.05f, 0.5f)
                                )
                            )
                        }
                    }
                }
            }
            return detectedLang to regions
        } catch (e: TimeoutCancellationException) {
            Log.e(OCR_TAG, "OCR timed out", e)
            throw IllegalStateException("Görsel OCR isteği 60 saniye zaman aşımına uğradı.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(OCR_TAG, "OCR failed", e)
            throw IllegalStateException(
                "Gemini AI OCR başarısız oldu: ${e.localizedMessage ?: e.message ?: "Bilinmeyen hata"}",
                e
            )
        }
    }

    fun renderTextOverlayOnBitmap(
        source: Bitmap,
        regions: List<OcrTextRegion>
    ): Bitmap {
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 10, 16, 32)
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(34, 211, 238)
            style = Paint.Style.STROKE
            strokeWidth = (out.width / 220f).coerceIn(1.5f, 4f)
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
        }

        val w = out.width.toFloat()
        val h = out.height.toFloat()

        regions.forEach { region ->
            if (region.translatedText.isBlank()) return@forEach
            val left = (region.xRatio * w).coerceIn(0f, w - 16f)
            val top = (region.yRatio * h).coerceIn(0f, h - 16f)
            val right = (left + region.wRatio * w).coerceIn(left + 16f, w)
            val bottom = (top + region.hRatio * h).coerceIn(top + 14f, h)
            val rect = RectF(left, top, right, bottom)
            val radius = (rect.height() * 0.18f).coerceIn(4f, 16f)

            canvas.drawRoundRect(rect, radius, radius, bgPaint)
            canvas.drawRoundRect(rect, radius, radius, borderPaint)

            var textSize = (rect.height() * 0.56f).coerceIn(11f, 46f)
            textPaint.textSize = textSize
            val maxTextWidth = (rect.width() - 10f).coerceAtLeast(8f)
            while (textSize > 9f && textPaint.measureText(region.translatedText) > maxTextWidth) {
                textSize -= 1.5f
                textPaint.textSize = textSize
            }
            val fm = textPaint.fontMetrics
            val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText(region.translatedText, rect.centerX(), baseline, textPaint)
        }
        return out
    }
}
