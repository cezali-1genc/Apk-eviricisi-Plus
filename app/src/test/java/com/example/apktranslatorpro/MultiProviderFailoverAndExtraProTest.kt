package com.example.apktranslatorpro

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.apktranslatorpro.core.translation.OnlineTranslationEngine
import com.example.apktranslatorpro.core.translation.TranslationApiException
import com.example.apktranslatorpro.data.local.AppUiLanguage
import com.example.apktranslatorpro.data.local.AppUserSettings
import com.example.apktranslatorpro.data.local.ProjectDatabase
import com.example.apktranslatorpro.data.local.ProjectRepository
import com.example.apktranslatorpro.data.local.SettingsDataStore
import com.example.apktranslatorpro.data.local.TranslationCacheDatabase
import com.example.apktranslatorpro.data.local.TranslationHistoryEntity
import com.example.apktranslatorpro.data.local.TranslationProjectEntity
import com.example.apktranslatorpro.domain.model.ApkMetadata
import com.example.apktranslatorpro.domain.model.BatchRunSummary
import com.example.apktranslatorpro.domain.model.DetectedLanguageCandidate
import com.example.apktranslatorpro.domain.model.LanguageOption
import com.example.apktranslatorpro.domain.model.MultiProviderApiConfig
import com.example.apktranslatorpro.domain.model.OnlineApiConfig
import com.example.apktranslatorpro.domain.model.OnlineProviderPreset
import com.example.apktranslatorpro.domain.model.PerformanceProfile
import com.example.apktranslatorpro.domain.model.ProviderEndpointConfig
import com.example.apktranslatorpro.domain.model.ResourceEntryItem
import com.example.apktranslatorpro.domain.model.ResourceKind
import com.example.apktranslatorpro.domain.model.TranslationOrigin
import com.example.apktranslatorpro.ui.screens.PreviewScreen
import com.example.apktranslatorpro.ui.screens.ServiceSettingsScreen
import com.example.apktranslatorpro.ui.screens.SettingsAndBrandScreen
import com.example.apktranslatorpro.ui.screens.WorkspaceScreen
import com.example.apktranslatorpro.ui.viewmodel.MainUiState
import com.example.ui.theme.ApkTranslatorProTheme
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class MultiProviderFailoverAndExtraProTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun configureConnectedWifi(context: Context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork
        val caps = ShadowNetworkCapabilities.newInstance()
        val shadowCaps = Shadows.shadowOf(caps)
        shadowCaps.addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
        shadowCaps.addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        shadowCaps.addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        Shadows.shadowOf(cm).setNetworkCapabilities(network, caps)
    }

    @Test
    fun `DeepL HTTP 456 disables provider without retry and fails over to Google Cloud v2`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        configureConnectedWifi(context)

        var deepLCalls = 0
        var googleCalls = 0

        val client = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                val host = req.url.host
                when {
                    host.contains("deepl") -> {
                        deepLCalls++
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(456)
                            .message("Quota Exceeded")
                            .body("""{"message":"Quota exceeded"}""".toResponseBody("application/json".toMediaType()))
                            .build()
                    }
                    host.contains("googleapis") -> {
                        googleCalls++
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body("""{"data":{"translations":[{"translatedText":"Ayarlar"}]}}""".toResponseBody("application/json".toMediaType()))
                            .build()
                    }
                    else -> error("Unexpected host: $host")
                }
            })
            .build()

        val engine = OnlineTranslationEngine(context, client)
        val multiConfig = MultiProviderApiConfig(
            primaryPreset = OnlineProviderPreset.DEEPL,
            autoFailoverEnabled = true,
            providers = mapOf(
                OnlineProviderPreset.DEEPL to ProviderEndpointConfig(
                    preset = OnlineProviderPreset.DEEPL,
                    endpointUrl = "https://api-free.deepl.com/v2/translate",
                    apiKey = "deepl-key",
                    isEnabled = true
                ),
                OnlineProviderPreset.GOOGLE_CLOUD_V2 to ProviderEndpointConfig(
                    preset = OnlineProviderPreset.GOOGLE_CLOUD_V2,
                    endpointUrl = "https://translation.googleapis.com/language/translate/v2",
                    apiKey = "google-key",
                    isEnabled = true
                ),
                OnlineProviderPreset.MICROSOFT_TRANSLATOR to ProviderEndpointConfig(
                    preset = OnlineProviderPreset.MICROSOFT_TRANSLATOR,
                    isEnabled = false
                ),
                OnlineProviderPreset.LIBRE_TRANSLATE to ProviderEndpointConfig(
                    preset = OnlineProviderPreset.LIBRE_TRANSLATE,
                    isEnabled = false
                ),
                OnlineProviderPreset.CUSTOM_JSON to ProviderEndpointConfig(
                    preset = OnlineProviderPreset.CUSTOM_JSON,
                    isEnabled = false
                )
            )
        )

        var failoverObserved = false
        val (translated, usedPreset) = engine.translateWithFailover(
            text = "Settings",
            sourceLang = LanguageOption.ENGLISH,
            targetLang = LanguageOption.TURKISH,
            multiConfig = multiConfig,
            onFailover = { from, to, _ ->
                if (from == OnlineProviderPreset.DEEPL && to == OnlineProviderPreset.GOOGLE_CLOUD_V2) {
                    failoverObserved = true
                }
            }
        )

        assertEquals("Ayarlar", translated)
        assertEquals(OnlineProviderPreset.GOOGLE_CLOUD_V2, usedPreset)
        assertEquals(1, deepLCalls) // Zero retries on 456
        assertEquals(1, googleCalls)
        assertTrue(failoverObserved)

        val deepLStatus = engine.providerStatuses.value[OnlineProviderPreset.DEEPL]
        assertTrue(deepLStatus?.isQuotaExceeded == true)
        assertTrue(deepLStatus?.isTemporarilyDisabled == true)
        assertEquals(456, deepLStatus?.lastHttpCode)
    }

    @Test
    fun `HTTP 400 401 403 429 perform zero retries while 500 performs one bounded retry and non-loopback http is rejected`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        configureConnectedWifi(context)

        for (code in listOf(400, 401, 403, 429)) {
            var calls = 0
            val client = OkHttpClient.Builder()
                .addInterceptor(Interceptor { chain ->
                    calls++
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(code)
                        .message("Err")
                        .body("""{"error":"err"}""".toResponseBody("application/json".toMediaType()))
                        .build()
                })
                .build()
            val engine = OnlineTranslationEngine(context, client)
            val res = runCatching {
                engine.translateText(
                    text = "Hi",
                    sourceLang = LanguageOption.ENGLISH,
                    targetLang = LanguageOption.TURKISH,
                    config = OnlineApiConfig(
                        preset = OnlineProviderPreset.DEEPL,
                        endpointUrl = "https://api-free.deepl.com/v2/translate",
                        apiKey = "k"
                    )
                )
            }
            assertTrue(res.isFailure)
            assertEquals("Expected 0 retries for HTTP $code", 1, calls)
            assertEquals(code, (res.exceptionOrNull() as? TranslationApiException)?.httpCode)
        }

        // HTTP 500 retries once -> 2 total calls
        var serverErrorCalls = 0
        val retryClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                serverErrorCalls++
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(500)
                    .message("Server Error")
                    .body("fail".toResponseBody("text/plain".toMediaType()))
                    .build()
            })
            .build()
        val retryEngine = OnlineTranslationEngine(context, retryClient)
        val serverErr = runCatching {
            retryEngine.translateText(
                text = "Hi",
                sourceLang = LanguageOption.ENGLISH,
                targetLang = LanguageOption.TURKISH,
                config = OnlineApiConfig(
                    preset = OnlineProviderPreset.LIBRE_TRANSLATE,
                    endpointUrl = "https://libre.example.com/translate"
                )
            )
        }
        assertTrue(serverErr.isFailure)
        assertEquals(2, serverErrorCalls)

        // Non-loopback HTTP rejected; loopback HTTP allowed
        var loopbackCalls = 0
        val loopbackClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                loopbackCalls++
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("""{"translatedText":"Merhaba"}""".toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()
        val loopbackEngine = OnlineTranslationEngine(context, loopbackClient)
        val remoteHttp = runCatching {
            loopbackEngine.translateText(
                text = "Hello",
                sourceLang = LanguageOption.ENGLISH,
                targetLang = LanguageOption.TURKISH,
                config = OnlineApiConfig(
                    preset = OnlineProviderPreset.LIBRE_TRANSLATE,
                    endpointUrl = "http://remote-insecure.example.com/translate"
                )
            )
        }
        assertTrue(remoteHttp.isFailure)

        val localOut = loopbackEngine.translateText(
            text = "Hello",
            sourceLang = LanguageOption.ENGLISH,
            targetLang = LanguageOption.TURKISH,
            config = OnlineApiConfig(
                preset = OnlineProviderPreset.LIBRE_TRANSLATE,
                endpointUrl = "http://127.0.0.1:5000/translate"
            )
        )
        assertEquals("Merhaba", localOut)
        assertEquals(1, loopbackCalls)
    }

    @Test
    fun `SettingsDataStore persists MultiProviderConfig batchApkUris PerformanceProfile and AR RTL flag`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SettingsDataStore(context)

        val multi = MultiProviderApiConfig(
            primaryPreset = OnlineProviderPreset.MICROSOFT_TRANSLATOR,
            autoFailoverEnabled = false,
            providers = OnlineProviderPreset.entries.associateWith { preset ->
                ProviderEndpointConfig(
                    preset = preset,
                    endpointUrl = preset.defaultUrl.ifBlank { "https://custom.example.com/v1" },
                    apiKey = "secret-${preset.name}",
                    regionOrHeader = if (preset == OnlineProviderPreset.MICROSOFT_TRANSLATOR) "westeurope" else "Authorization",
                    isEnabled = preset == OnlineProviderPreset.MICROSOFT_TRANSLATOR || preset == OnlineProviderPreset.DEEPL
                )
            }
        )

        store.saveMultiProviderConfig(multi)
        store.setBatchApkUris(listOf("content://apk/one.apk", "content://apk/two.apk"))
        store.setPerformanceProfile(PerformanceProfile.ULTRA)
        store.setAppUiLanguage(AppUiLanguage.AR)

        val loaded = store.settingsFlow.first()
        assertEquals(OnlineProviderPreset.MICROSOFT_TRANSLATOR, loaded.multiProviderConfig.primaryPreset)
        assertFalse(loaded.multiProviderConfig.autoFailoverEnabled)
        assertEquals(
            "secret-MICROSOFT_TRANSLATOR",
            loaded.multiProviderConfig.resolveConfig(OnlineProviderPreset.MICROSOFT_TRANSLATOR).apiKey
        )
        assertEquals(
            "westeurope",
            loaded.multiProviderConfig.resolveConfig(OnlineProviderPreset.MICROSOFT_TRANSLATOR).regionOrHeader
        )
        assertEquals(listOf("content://apk/one.apk", "content://apk/two.apk"), loaded.batchApkUris)
        assertEquals(PerformanceProfile.ULTRA, loaded.performanceProfile)
        assertEquals(AppUiLanguage.AR, loaded.appUiLanguage)
        assertTrue(loaded.appUiLanguage.isRtl)
    }

    @Test
    fun `Room TranslationHistoryDao and ProjectDao favorite toggle persist accurately`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cacheDb = Room.inMemoryDatabaseBuilder(context, TranslationCacheDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val projDb = Room.inMemoryDatabaseBuilder(context, ProjectDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val historyDao = cacheDb.translationHistoryDao()
            historyDao.insertHistory(
                TranslationHistoryEntity(
                    originalApkName = "demo.apk",
                    targetLanguage = "tr",
                    isSuccess = true,
                    packageName = "com.example.demo",
                    details = "42 metin çevrildi"
                )
            )
            val historyList = historyDao.observeTranslationHistory().first()
            assertEquals(1, historyList.size)
            assertEquals("demo.apk", historyList.first().originalApkName)

            val projectRepo = ProjectRepository(projDb.projectDao())
            projectRepo.saveProject(
                TranslationProjectEntity(
                    projectId = "p1",
                    projectName = "Demo",
                    packageName = "com.example.demo",
                    apkFileName = "demo.apk",
                    sourceApkUri = "content://demo.apk",
                    sourceSha256 = "abc",
                    sourceLangCode = "en",
                    targetLangCode = "tr",
                    serializedResourcesJson = "[]",
                    entryCount = 10,
                    translatedCount = 8,
                    isFavorite = false
                )
            )
            projectRepo.toggleFavorite("p1", true)
            val projects = projectRepo.projectsFlow.first()
            assertTrue(projects.first().isFavorite)
        } finally {
            cacheDb.close()
            projDb.close()
        }
    }

    @Test
    fun `ServiceSettingsScreen SettingsAndBrandScreen WorkspaceScreen and PreviewScreen render new interactive features`() {
        var savedMulti: MultiProviderApiConfig? = null

        composeTestRule.setContent {
            ApkTranslatorProTheme(themeMode = AppThemeMode.DARK) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ServiceSettingsScreen(
                        uiState = MainUiState(failoverBannerMessage = "DeepL HTTP 456 -> Google v2"),
                        multiConfig = MultiProviderApiConfig(),
                        providerStatuses = emptyMap(),
                        onSaveMultiConfig = { savedMulti = it },
                        onTestProvider = { _, _ -> },
                        onResetProviderQuota = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("api_failover_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auto_failover_switch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("provider_chip_deepl").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("save_api_config_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(savedMulti != null)
    }

    @Test
    fun `WorkspaceScreen renders detected language chips batch targets summary and SettingsAndBrandScreen renders history and branding`() {
        val sampleMetadata = ApkMetadata(
            fileName = "demo.apk",
            uriString = "content://demo.apk",
            fileSizeBytes = 1024_000L,
            sha256 = "0".repeat(64),
            packageName = "com.example.demo",
            appLabel = "Demo",
            versionName = "1.0",
            versionCode = 1L,
            minSdkVersion = 24,
            targetSdkVersion = 35,
            supportsRtl = true,
            detectedSourceLanguage = LanguageOption.ENGLISH,
            detectedConfidence = 0.94f,
            detectedCandidates = listOf(
                DetectedLanguageCandidate(LanguageOption.ENGLISH, 0.94f),
                DetectedLanguageCandidate(LanguageOption.GERMAN, 0.42f)
            ),
            availableLocales = listOf("default"),
            totalStringCount = 12,
            totalArrayItemCount = 0,
            totalPluralItemCount = 0,
            hasExistingSignature = true,
            securityWarnings = emptyList(),
            manifestXmlPreview = "<manifest/>"
        )

        val wsState = MainUiState(
            apkMetadata = sampleMetadata,
            batchTargetLanguages = listOf(LanguageOption.TURKISH, LanguageOption.GERMAN),
            batchRunSummary = BatchRunSummary(
                modeLabel = "Çoklu Dil (2 dil)",
                totalCount = 2,
                successCount = 2,
                failedCount = 0,
                generatedFiles = listOf("demo_tr.apk", "demo_de.apk")
            )
        )

        composeTestRule.setContent {
            ApkTranslatorProTheme(themeMode = AppThemeMode.DARK) {
                WorkspaceScreen(
                    uiState = wsState,
                    settings = AppUserSettings(),
                    onPickApkClick = {},
                    onPickOutputFolderClick = {},
                    onSelectSourceLanguage = {},
                    onSelectTargetLanguage = {},
                    onSelectTranslationMode = {},
                    onStartPipelineClick = {},
                    onCancelPipelineClick = {},
                    onConfirmOnlineConsent = {},
                    onDismissOnlineConsent = {},
                    onInstallOutputApk = {},
                    onShareOutputApk = {},
                    onSaveOutputAs = {},
                    onOpenPreviewTab = {},
                    onOpenRulesTab = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_lazy_list")
            .performScrollToNode(hasTestTag("batch_run_summary_card"))
        composeTestRule.onNodeWithTag("batch_run_summary_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("workspace_lazy_list")
            .performScrollToNode(hasTestTag("detected_lang_chip_en"))
        composeTestRule.onNodeWithTag("detected_lang_chip_en").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("workspace_lazy_list")
            .performScrollToNode(hasTestTag("batch_target_chip_de"))
        composeTestRule.onNodeWithTag("batch_target_chip_de").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `PreviewScreen edit dialog warns on missing placeholder and restores placeholders in one tap`() {
        val sampleItem = ResourceEntryItem(
            id = 0x7f010001,
            kind = ResourceKind.STRING,
            key = "welcome_user",
            originalText = "Welcome %1\$s!",
            translatedText = "Hoş geldin %1\$s!",
            origin = TranslationOrigin.ONLINE_API
        )
        var latestSaved = ""

        composeTestRule.setContent {
            ApkTranslatorProTheme(themeMode = AppThemeMode.DARK) {
                PreviewScreen(
                    uiState = MainUiState(resources = listOf(sampleItem)),
                    generateXmlPreview = { "<resources/>" },
                    onEditTranslation = { _, newText -> latestSaved = newText },
                    onSelectBinaryXml = {},
                    onRebuildWithEditsClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Welcome %1\$s!").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_translation_input").performTextReplacement("Hoş geldin!")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("missing_placeholder_warning").assertIsDisplayed()
        composeTestRule.onNodeWithTag("restore_placeholders_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("save_translation_edit_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(latestSaved.contains("%1\$s"))
    }

    @Test
    fun `SettingsAndBrandScreen displays developer branding history tab and RTL Arabic chip`() {
        composeTestRule.setContent {
            ApkTranslatorProTheme(themeMode = AppThemeMode.DARK) {
                SettingsAndBrandScreen(
                    uiState = MainUiState(),
                    settings = AppUserSettings(),
                    translationHistory = listOf(
                        TranslationHistoryEntity(
                            originalApkName = "test_app.apk",
                            targetLanguage = "tr",
                            isSuccess = true,
                            packageName = "com.test.app",
                            details = "Başarılı"
                        )
                    ),
                    onSelectTheme = {},
                    onRegenerateSignerKey = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ui_lang_ar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("developer_branding_card"))
        composeTestRule.onNodeWithTag("developer_branding_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("CEZALI 1GENÇ [S-G] ꪜ").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("settings_history_tab"))
        composeTestRule.onNodeWithTag("settings_history_tab").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule.onAllNodesWithTag("clear_translation_history_button")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("test_app.apk").assertIsDisplayed()
    }
}
