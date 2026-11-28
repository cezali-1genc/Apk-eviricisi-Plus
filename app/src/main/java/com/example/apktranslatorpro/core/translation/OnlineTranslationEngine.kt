package com.example.apktranslatorpro.core.translation

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.apktranslatorpro.domain.model.LanguageOption
import com.example.apktranslatorpro.domain.model.MultiProviderApiConfig
import com.example.apktranslatorpro.domain.model.OnlineApiConfig
import com.example.apktranslatorpro.domain.model.OnlineProviderPreset
import com.example.apktranslatorpro.domain.model.ProviderEndpointConfig
import com.example.apktranslatorpro.domain.model.ProviderRuntimeStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

class TranslationApiException(
    val httpCode: Int?,
    val preset: OnlineProviderPreset,
    val isQuotaOrRateLimit: Boolean,
    val userMessageTr: String,
    cause: Throwable? = null
) : IOException(userMessageTr, cause)

class OnlineTranslationEngine(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val _providerStatuses = MutableStateFlow(
        OnlineProviderPreset.entries.associateWith { ProviderRuntimeStatus(preset = it) }
    )
    val providerStatuses: StateFlow<Map<OnlineProviderPreset, ProviderRuntimeStatus>> =
        _providerStatuses.asStateFlow()

    fun resetProviderStatus(preset: OnlineProviderPreset) {
        _providerStatuses.update { map ->
            map + (preset to ProviderRuntimeStatus(preset = preset))
        }
    }

    fun resetAllProviderStatuses() {
        _providerStatuses.value = OnlineProviderPreset.entries.associateWith {
            ProviderRuntimeStatus(preset = it)
        }
    }

    fun isNetworkConnected(): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return@runCatching false
        val network = cm.activeNetwork ?: return@runCatching false
        val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val hasTransport = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        hasInternet && (hasTransport || caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
    }.getOrDefault(false)

    suspend fun testConnection(config: OnlineApiConfig): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val start = System.currentTimeMillis()
            val out = translateText(
                text = "Settings",
                sourceLang = LanguageOption.ENGLISH,
                targetLang = LanguageOption.TURKISH,
                config = config
            )
            val elapsed = System.currentTimeMillis() - start
            "Bağlantı başarılı (${elapsed}ms • ${config.preset.displayName}): 'Settings' -> '$out'"
        }
    }

    suspend fun testEndpointConnection(endpointConfig: ProviderEndpointConfig): Result<String> =
        testConnection(endpointConfig.toOnlineApiConfig())

    suspend fun translateWithFailover(
        text: String,
        sourceLang: LanguageOption,
        targetLang: LanguageOption,
        multiConfig: MultiProviderApiConfig,
        onFailover: ((from: OnlineProviderPreset, to: OnlineProviderPreset, reason: String) -> Unit)? = null
    ): Pair<String, OnlineProviderPreset> = withContext(Dispatchers.IO) {
        val candidates = multiConfig.orderedFailoverCandidates()
        if (candidates.isEmpty()) {
            throw TranslationApiException(
                httpCode = null,
                preset = multiConfig.primaryPreset,
                isQuotaOrRateLimit = false,
                userMessageTr = "Aktif ve yapılandırılmış çevrimiçi çeviri sağlayıcısı bulunamadı. Ayarlar > API Sağlayıcıları bölümünü kontrol edin."
            )
        }

        val now = System.currentTimeMillis()
        val eligible = candidates.filter { candidate ->
            val st = _providerStatuses.value[candidate.preset]
            st == null || !st.isTemporarilyDisabled || now >= st.disabledUntilMillis
        }
        val attemptList = if (eligible.isNotEmpty()) eligible else candidates

        val failureSummaries = mutableListOf<String>()
        var lastException: Throwable? = null

        for (idx in attemptList.indices) {
            val candidate = attemptList[idx]
            try {
                val translated = translateText(
                    text = text,
                    sourceLang = sourceLang,
                    targetLang = targetLang,
                    config = candidate.toOnlineApiConfig()
                )
                return@withContext translated to candidate.preset
            } catch (ce: CancellationException) {
                throw ce
            } catch (ex: Exception) {
                lastException = ex
                val msg = (ex as? TranslationApiException)?.userMessageTr
                    ?: ex.message
                    ?: "Bilinmeyen bağlantı hatası"
                failureSummaries.add("${candidate.preset.displayName}: $msg")
                val next = attemptList.getOrNull(idx + 1)
                if (next != null) {
                    onFailover?.invoke(candidate.preset, next.preset, msg)
                }
            }
        }

        val lastApiEx = lastException as? TranslationApiException
        throw TranslationApiException(
            httpCode = lastApiEx?.httpCode,
            preset = lastApiEx?.preset ?: multiConfig.primaryPreset,
            isQuotaOrRateLimit = lastApiEx?.isQuotaOrRateLimit ?: false,
            userMessageTr = "Tüm aktif çeviri sağlayıcıları başarısız oldu:\n• " +
                failureSummaries.joinToString("\n• "),
            cause = lastException
        )
    }

    suspend fun translateText(
        text: String,
        sourceLang: LanguageOption,
        targetLang: LanguageOption,
        config: OnlineApiConfig
    ): String = withContext(Dispatchers.IO) {
        val endpoint = config.endpointUrl.trim().ifBlank { config.preset.defaultUrl }
        val parsedUrl = endpoint.toHttpUrlOrNull()
            ?: throw TranslationApiException(
                httpCode = null,
                preset = config.preset,
                isQuotaOrRateLimit = false,
                userMessageTr = "${config.preset.displayName}: Geçerli bir çeviri API adresi (URL) yapılandırılmadı."
            )

        val isLoopback = isLoopbackHost(parsedUrl.host)
        if (!parsedUrl.isHttps && !isLoopback) {
            throw TranslationApiException(
                httpCode = null,
                preset = config.preset,
                isQuotaOrRateLimit = false,
                userMessageTr = "${config.preset.displayName}: Güvenlik gereği uzak çeviri API adresi HTTPS olmalıdır."
            )
        }
        if (!isLoopback && !isNetworkConnected()) {
            throw TranslationApiException(
                httpCode = null,
                preset = config.preset,
                isQuotaOrRateLimit = false,
                userMessageTr = "Aktif internet bağlantısı yok."
            )
        }

        val maxAttempts = 2 // 1 initial attempt + max 1 bounded transient retry (500..599 / timeout only)
        var attempt = 0
        while (true) {
            attempt++
            try {
                val output = when (config.preset) {
                    OnlineProviderPreset.LIBRE_TRANSLATE ->
                        callLibreTranslate(normalizeEndpointUrl(parsedUrl, "translate"), text, sourceLang, targetLang, config.apiKey)
                    OnlineProviderPreset.GOOGLE_CLOUD_V2 ->
                        callGoogleCloudV2(parsedUrl, text, sourceLang, targetLang, config.apiKey)
                    OnlineProviderPreset.MICROSOFT_TRANSLATOR ->
                        callMicrosoftTranslator(
                            endpointUrl = parsedUrl,
                            text = text,
                            sourceLang = sourceLang,
                            targetLang = targetLang,
                            apiKey = config.apiKey,
                            region = config.customHeaderName
                        )
                    OnlineProviderPreset.DEEPL ->
                        callDeepL(normalizeEndpointUrl(parsedUrl, "v2/translate"), text, sourceLang, targetLang, config.apiKey)
                    OnlineProviderPreset.CUSTOM_JSON ->
                        callCustomJson(parsedUrl, text, sourceLang, targetLang, config)
                }
                recordSuccess(config.preset)
                return@withContext output
            } catch (ce: CancellationException) {
                throw ce
            } catch (apiEx: TranslationApiException) {
                val shouldRetryTransient = attempt < maxAttempts &&
                    !apiEx.isQuotaOrRateLimit &&
                    apiEx.httpCode != null &&
                    apiEx.httpCode in 500..599
                if (shouldRetryTransient) {
                    delay(300L)
                    continue
                }
                recordFailure(apiEx)
                throw apiEx
            } catch (timeoutEx: SocketTimeoutException) {
                if (attempt < maxAttempts) {
                    delay(300L)
                    continue
                }
                val wrapped = TranslationApiException(
                    httpCode = null,
                    preset = config.preset,
                    isQuotaOrRateLimit = false,
                    userMessageTr = "${config.preset.displayName}: Bağlantı zaman aşımına uğradı.",
                    cause = timeoutEx
                )
                recordFailure(wrapped)
                throw wrapped
            } catch (ioEx: IOException) {
                val wrapped = TranslationApiException(
                    httpCode = null,
                    preset = config.preset,
                    isQuotaOrRateLimit = false,
                    userMessageTr = "${config.preset.displayName}: Ağ hatası (${ioEx.message ?: "Bilinmeyen"}).",
                    cause = ioEx
                )
                recordFailure(wrapped)
                throw wrapped
            }
        }
        @Suppress("UNREACHABLE_CODE")
        throw IllegalStateException("Beklenmeyen çeviri akışı")
    }

    private fun recordSuccess(preset: OnlineProviderPreset) {
        _providerStatuses.update { map ->
            map + (
                preset to ProviderRuntimeStatus(
                    preset = preset,
                    isQuotaExceeded = false,
                    isTemporarilyDisabled = false,
                    lastHttpCode = 200,
                    lastErrorMessageTr = "",
                    lastSuccessMillis = System.currentTimeMillis(),
                    disabledUntilMillis = 0L
                )
                )
        }
    }

    private fun recordFailure(ex: TranslationApiException) {
        val now = System.currentTimeMillis()
        val disableDurationMs = if (ex.httpCode == 456 || ex.httpCode == 429) {
            15 * 60_000L
        } else {
            0L
        }
        _providerStatuses.update { map ->
            val prev = map[ex.preset]
            map + (
                ex.preset to ProviderRuntimeStatus(
                    preset = ex.preset,
                    isQuotaExceeded = ex.httpCode == 456 || ex.isQuotaOrRateLimit,
                    isTemporarilyDisabled = disableDurationMs > 0L,
                    lastHttpCode = ex.httpCode,
                    lastErrorMessageTr = ex.userMessageTr,
                    lastSuccessMillis = prev?.lastSuccessMillis,
                    disabledUntilMillis = if (disableDurationMs > 0L) now + disableDurationMs else 0L
                )
                )
        }
    }

    private fun callLibreTranslate(
        url: HttpUrl,
        text: String,
        sourceLang: LanguageOption,
        targetLang: LanguageOption,
        apiKey: String
    ): String {
        val payload = JSONObject().apply {
            put("q", text)
            put("source", if (sourceLang == LanguageOption.AUTO) "auto" else sourceLang.code)
            put("target", targetLang.code)
            put("format", "text")
            if (apiKey.isNotBlank()) put("api_key", apiKey.trim())
        }
        val req = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        val bodyStr = executeRequest(req, OnlineProviderPreset.LIBRE_TRANSLATE)
        val json = parseJsonObject(bodyStr, OnlineProviderPreset.LIBRE_TRANSLATE)
        val errorMsg = json.optString("error")
        if (errorMsg.isNotBlank()) {
            throw TranslationApiException(null, OnlineProviderPreset.LIBRE_TRANSLATE, false, "LibreTranslate hatası: $errorMsg")
        }
        return json.optString("translatedText").takeIf { it.isNotEmpty() }
            ?: throw TranslationApiException(null, OnlineProviderPreset.LIBRE_TRANSLATE, false, "LibreTranslate yanıtında 'translatedText' bulunamadı.")
    }

    private fun callGoogleCloudV2(
        endpointUrl: HttpUrl,
        text: String,
        sourceLang: LanguageOption,
        targetLang: LanguageOption,
        apiKey: String
    ): String {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isBlank()) {
            throw TranslationApiException(
                httpCode = 401,
                preset = OnlineProviderPreset.GOOGLE_CLOUD_V2,
                isQuotaOrRateLimit = false,
                userMessageTr = "Google Cloud Translate v2 için API anahtarı gerekli."
            )
        }
        val url = endpointUrl.newBuilder()
            .setQueryParameter("key", trimmedKey)
            .build()

        val payload = JSONObject().apply {
            put("q", JSONArray().put(text))
            if (sourceLang != LanguageOption.AUTO) put("source", sourceLang.code)
            put("target", targetLang.code)
            put("format", "text")
        }
        val req = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        val bodyStr = executeRequest(req, OnlineProviderPreset.GOOGLE_CLOUD_V2)
        val json = parseJsonObject(bodyStr, OnlineProviderPreset.GOOGLE_CLOUD_V2)
        val errorObj = json.optJSONObject("error")
        if (errorObj != null) {
            val code = errorObj.optInt("code", 0).takeIf { it > 0 }
            val message = errorObj.optString("message").ifBlank { errorObj.toString() }
            throw TranslationApiException(
                httpCode = code,
                preset = OnlineProviderPreset.GOOGLE_CLOUD_V2,
                isQuotaOrRateLimit = code == 429,
                userMessageTr = "Google Cloud Translate hatası: $message"
            )
        }
        val translations = json.optJSONObject("data")?.optJSONArray("translations")
        val translated = translations?.optJSONObject(0)?.optString("translatedText").orEmpty()
        if (translated.isEmpty()) {
            throw TranslationApiException(null, OnlineProviderPreset.GOOGLE_CLOUD_V2, false, "Google Cloud Translate yanıtında çeviri verisi bulunamadı.")
        }
        return translated
    }

    private fun callMicrosoftTranslator(
        endpointUrl: HttpUrl,
        text: String,
        sourceLang: LanguageOption,
        targetLang: LanguageOption,
        apiKey: String,
        region: String
    ): String {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isBlank()) {
            throw TranslationApiException(
                httpCode = 401,
                preset = OnlineProviderPreset.MICROSOFT_TRANSLATOR,
                isQuotaOrRateLimit = false,
                userMessageTr = "Microsoft Translator API için abonelik anahtarı gerekli."
            )
        }
        val urlBuilder = endpointUrl.newBuilder()
        if (endpointUrl.queryParameter("api-version") == null) {
            urlBuilder.setQueryParameter("api-version", "3.0")
        }
        urlBuilder.setQueryParameter("to", mapMicrosoftCode(targetLang))
        if (sourceLang != LanguageOption.AUTO) {
            urlBuilder.setQueryParameter("from", mapMicrosoftCode(sourceLang))
        }

        val payload = JSONArray().put(JSONObject().put("Text", text))
        val reqBuilder = Request.Builder()
            .url(urlBuilder.build())
            .addHeader("Ocp-Apim-Subscription-Key", trimmedKey)
            .post(payload.toString().toRequestBody(jsonMediaType))
        val cleanRegion = region.trim()
        if (cleanRegion.isNotBlank() && !cleanRegion.equals("Authorization", ignoreCase = true)) {
            reqBuilder.addHeader("Ocp-Apim-Subscription-Region", cleanRegion)
        }

        val bodyStr = executeRequest(reqBuilder.build(), OnlineProviderPreset.MICROSOFT_TRANSLATOR)
        val arr = try {
            JSONArray(bodyStr.trim())
        } catch (ex: JSONException) {
            throw TranslationApiException(
                httpCode = null,
                preset = OnlineProviderPreset.MICROSOFT_TRANSLATOR,
                isQuotaOrRateLimit = false,
                userMessageTr = "Microsoft Translator geçersiz JSON yanıtı döndürdü.",
                cause = ex
            )
        }
        val translated = arr.optJSONObject(0)
            ?.optJSONArray("translations")
            ?.optJSONObject(0)
            ?.optString("text")
            .orEmpty()
        if (translated.isEmpty()) {
            throw TranslationApiException(
                httpCode = null,
                preset = OnlineProviderPreset.MICROSOFT_TRANSLATOR,
                isQuotaOrRateLimit = false,
                userMessageTr = "Microsoft Translator yanıtında çeviri metni bulunamadı."
            )
        }
        return translated
    }

    private fun callDeepL(
        url: HttpUrl,
        text: String,
        sourceLang: LanguageOption,
        targetLang: LanguageOption,
        apiKey: String
    ): String {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isBlank()) {
            throw TranslationApiException(
                httpCode = 401,
                preset = OnlineProviderPreset.DEEPL,
                isQuotaOrRateLimit = false,
                userMessageTr = "DeepL API için yetkilendirme anahtarı gerekli."
            )
        }
        val payload = JSONObject().apply {
            put("text", JSONArray().put(text))
            if (sourceLang != LanguageOption.AUTO) {
                put("source_lang", mapDeepLSourceCode(sourceLang))
            }
            put("target_lang", mapDeepLTargetCode(targetLang))
        }
        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "DeepL-Auth-Key $trimmedKey")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        val bodyStr = executeRequest(req, OnlineProviderPreset.DEEPL)
        val json = parseJsonObject(bodyStr, OnlineProviderPreset.DEEPL)
        val message = json.optString("message")
        val translations = json.optJSONArray("translations")
        if (translations == null || translations.length() == 0) {
            val detail = message.ifBlank { "Boş translations dizisi" }
            throw TranslationApiException(null, OnlineProviderPreset.DEEPL, false, "DeepL yanıt hatası: $detail")
        }
        val translated = translations.optJSONObject(0)?.optString("text").orEmpty()
        if (translated.isEmpty()) {
            throw TranslationApiException(null, OnlineProviderPreset.DEEPL, false, "DeepL çeviri metni boş döndü.")
        }
        return translated
    }

    private fun callCustomJson(
        url: HttpUrl,
        text: String,
        sourceLang: LanguageOption,
        targetLang: LanguageOption,
        config: OnlineApiConfig
    ): String {
        val payload = JSONObject().apply {
            put("text", text)
            put("q", text)
            put("source", if (sourceLang == LanguageOption.AUTO) "auto" else sourceLang.code)
            put("target", targetLang.code)
        }
        val reqBuilder = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMediaType))

        val trimmedKey = config.apiKey.trim()
        if (trimmedKey.isNotBlank()) {
            val headerName = config.customHeaderName.trim().ifBlank { "Authorization" }
            val headerVal = if (headerName.equals("Authorization", true) && !trimmedKey.startsWith("Bearer ", true)) {
                "Bearer $trimmedKey"
            } else {
                trimmedKey
            }
            reqBuilder.addHeader(headerName, headerVal)
        }

        val bodyStr = executeRequest(reqBuilder.build(), OnlineProviderPreset.CUSTOM_JSON)
        val json = parseJsonObject(bodyStr, OnlineProviderPreset.CUSTOM_JSON)
        val errMsg = json.optString("error")
        if (errMsg.isNotBlank()) {
            throw TranslationApiException(null, OnlineProviderPreset.CUSTOM_JSON, false, "Özel API hatası: $errMsg")
        }
        return json.optString("translatedText")
            .ifEmpty { json.optString("translation") }
            .ifEmpty { json.optString("text") }
            .ifEmpty { json.optString("result") }
            .ifEmpty {
                throw TranslationApiException(null, OnlineProviderPreset.CUSTOM_JSON, false, "Özel API yanıtında çeviri alanı bulunamadı.")
            }
    }

    private fun parseJsonObject(bodyStr: String, preset: OnlineProviderPreset): JSONObject {
        val trimmed = bodyStr.trim()
        if (trimmed.isEmpty()) {
            throw TranslationApiException(null, preset, false, "${preset.displayName} sunucusundan boş yanıt geldi.")
        }
        return try {
            JSONObject(trimmed)
        } catch (ex: JSONException) {
            throw TranslationApiException(
                httpCode = null,
                preset = preset,
                isQuotaOrRateLimit = false,
                userMessageTr = "${preset.displayName} geçersiz JSON yanıtı döndürdü: ${trimmed.take(120)}",
                cause = ex
            )
        }
    }

    private fun executeRequest(request: Request, preset: OnlineProviderPreset): String {
        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val parsedError = runCatching {
                    val obj = JSONObject(bodyStr)
                    obj.optString("message")
                        .ifBlank { obj.optString("error") }
                        .ifBlank { obj.optJSONObject("error")?.optString("message").orEmpty() }
                }.getOrDefault("")
                val detail = parsedError.ifBlank { bodyStr.take(220) }
                throw mapHttpError(response.code, preset, detail)
            }
            return bodyStr
        }
    }

    companion object {
        internal fun isLoopbackHost(host: String): Boolean {
            val lower = host.lowercase()
            return lower == "127.0.0.1" || lower == "localhost" || lower == "::1"
        }

        internal fun mapHttpError(
            code: Int,
            preset: OnlineProviderPreset,
            detail: String
        ): TranslationApiException {
            val suffix = if (detail.isNotBlank()) " ($detail)" else ""
            val name = preset.displayName
            val isQuota = code == 456 || code == 429
            val message = when (code) {
                400 -> "HTTP 400 – Geçersiz istek ($name)$suffix"
                401 -> "HTTP 401 – Yetkisiz erişim: API anahtarını kontrol edin ($name)$suffix"
                403 -> "HTTP 403 – Erişim reddedildi ($name)$suffix"
                429 -> "HTTP 429 – İstek sınırı aşıldı ($name)$suffix"
                456 -> "HTTP 456 – DeepL kota sınırı aşıldı (Quota Exceeded). Sağlayıcı geçici olarak devre dışı bırakıldı.$suffix"
                500 -> "HTTP 500 – Sunucu iç hatası ($name)$suffix"
                502, 503, 504 -> "HTTP $code – Sunucu geçici olarak kullanılamıyor ($name)$suffix"
                else -> "HTTP $code – İstek başarısız ($name)$suffix"
            }
            return TranslationApiException(
                httpCode = code,
                preset = preset,
                isQuotaOrRateLimit = isQuota,
                userMessageTr = message
            )
        }

        internal fun normalizeEndpointUrl(url: HttpUrl, defaultPath: String): HttpUrl {
            val cleanSegs = url.pathSegments.filter { it.isNotBlank() }
            if (cleanSegs.isNotEmpty()) return url
            return url.newBuilder()
                .encodedPath("/${defaultPath.trimStart('/')}")
                .build()
        }

        internal fun mapMicrosoftCode(lang: LanguageOption): String = when (lang) {
            LanguageOption.CHINESE_SIMPLIFIED -> "zh-Hans"
            LanguageOption.CHINESE_TRADITIONAL -> "zh-Hant"
            LanguageOption.NORWEGIAN -> "nb"
            LanguageOption.BRAZILIAN_PT -> "pt"
            LanguageOption.PORTUGUESE -> "pt-pt"
            LanguageOption.LATIN_AMERICA_ES -> "es"
            else -> lang.code
        }

        internal fun mapDeepLSourceCode(lang: LanguageOption): String = when (lang) {
            LanguageOption.CHINESE_SIMPLIFIED, LanguageOption.CHINESE_TRADITIONAL -> "ZH"
            LanguageOption.NORWEGIAN -> "NB"
            LanguageOption.BRAZILIAN_PT -> "PT"
            LanguageOption.LATIN_AMERICA_ES -> "ES"
            LanguageOption.MALAY_BRUNEI -> "MS"
            else -> lang.code.substringBefore('-').uppercase()
        }

        internal fun mapDeepLTargetCode(lang: LanguageOption): String = when (lang) {
            LanguageOption.CHINESE_SIMPLIFIED -> "ZH-HANS"
            LanguageOption.CHINESE_TRADITIONAL -> "ZH-HANT"
            LanguageOption.NORWEGIAN -> "NB"
            LanguageOption.BRAZILIAN_PT -> "PT-BR"
            LanguageOption.PORTUGUESE -> "PT-PT"
            LanguageOption.LATIN_AMERICA_ES -> "ES"
            LanguageOption.MALAY_BRUNEI -> "MS"
            else -> lang.code.uppercase()
        }
    }
}
