package com.example.apktranslatorpro.core.infinity

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.StatFs
import com.example.apktranslatorpro.core.translation.OnlineTranslationEngine
import com.example.apktranslatorpro.domain.model.PerformanceProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

enum class InfinityModuleState(val labelTr: String) {
    AVAILABLE("Hazır"),
    INSTALLED("Kurulu"),
    ACTIVE("Aktif"),
    DISABLED("Devre Dışı"),
    PREPARING("Hazırlanıyor"),
    ERROR("Hata")
}

data class InfinityModuleDescriptor(
    val id: String,
    val titleTr: String,
    val categoryTr: String,
    val requiresNetwork: Boolean,
    val state: InfinityModuleState = InfinityModuleState.AVAILABLE,
    val detailTr: String = ""
)

data class DeviceRuntimeTelemetry(
    val usedHeapMb: Int = 0,
    val maxHeapMb: Int = 0,
    val freeStorageMb: Long = 0L,
    val totalStorageMb: Long = 0L,
    val batteryPercent: Int = -1,
    val isCharging: Boolean = false,
    val isNetworkConnected: Boolean = false,
    val tempCacheKb: Long = 0L,
    val profile: PerformanceProfile = PerformanceProfile.BALANCED
) {
    val heapPercent: Int
        get() = if (maxHeapMb > 0) ((usedHeapMb * 100) / maxHeapMb).coerceIn(0, 100) else 0
}

class SmartInfinityEngine(
    private val context: Context,
    private val onlineEngine: OnlineTranslationEngine
) {
    private val _modules = MutableStateFlow(defaultModules())
    val modules: StateFlow<List<InfinityModuleDescriptor>> = _modules.asStateFlow()

    private val _telemetry = MutableStateFlow(DeviceRuntimeTelemetry())
    val telemetry: StateFlow<DeviceRuntimeTelemetry> = _telemetry.asStateFlow()

    fun refreshTelemetry(profile: PerformanceProfile) {
        val runtime = Runtime.getRuntime()
        val usedBytes = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
        val maxBytes = runtime.maxMemory().coerceAtLeast(1L)

        var freeStorageMb = 0L
        var totalStorageMb = 0L
        runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            freeStorageMb = stat.availableBytes / (1024L * 1024L)
            totalStorageMb = stat.totalBytes / (1024L * 1024L)
        }

        var batteryPct = -1
        var charging = false
        runCatching {
            val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (batteryIntent != null) {
                val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                if (level >= 0 && scale > 0) {
                    batteryPct = (level * 100) / scale
                }
                val status = batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            }
        }

        val cacheBytes = calculateDirSize(context.cacheDir)

        _telemetry.value = DeviceRuntimeTelemetry(
            usedHeapMb = (usedBytes / (1024L * 1024L)).toInt(),
            maxHeapMb = (maxBytes / (1024L * 1024L)).toInt(),
            freeStorageMb = freeStorageMb,
            totalStorageMb = totalStorageMb,
            batteryPercent = batteryPct,
            isCharging = charging,
            isNetworkConnected = onlineEngine.isNetworkConnected(),
            tempCacheKb = cacheBytes / 1024L,
            profile = profile
        )
    }

    fun markModuleState(moduleId: String, newState: InfinityModuleState, detailTr: String = "") {
        _modules.update { list ->
            list.map { item ->
                if (item.id == moduleId) {
                    item.copy(state = newState, detailTr = detailTr.ifBlank { item.detailTr })
                } else {
                    item
                }
            }
        }
    }

    fun toggleModuleEnabled(moduleId: String) {
        _modules.update { list ->
            list.map { item ->
                if (item.id == moduleId) {
                    val next = if (item.state == InfinityModuleState.DISABLED) {
                        InfinityModuleState.AVAILABLE
                    } else {
                        InfinityModuleState.DISABLED
                    }
                    item.copy(state = next)
                } else {
                    item
                }
            }
        }
    }

    fun trimTemporaryCaches(profile: PerformanceProfile): Long {
        val targets = listOf("apk_compare_temp", "image_studio_temp")
        var reclaimed = 0L
        targets.forEach { name ->
            val dir = File(context.cacheDir, name)
            if (dir.exists()) {
                reclaimed += calculateDirSize(dir)
                dir.deleteRecursively()
            }
        }
        refreshTelemetry(profile)
        return reclaimed
    }

    private fun calculateDirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        var sum = 0L
        dir.listFiles()?.forEach { child ->
            sum += calculateDirSize(child)
        }
        return sum
    }

    companion object {
        private fun defaultModules(): List<InfinityModuleDescriptor> = listOf(
            InfinityModuleDescriptor(
                id = "arsc_core",
                titleTr = "ARSC & AXML İkili Çekirdek",
                categoryTr = "Çevrimdışı Çekirdek",
                requiresNetwork = false,
                state = InfinityModuleState.ACTIVE,
                detailTr = "resources.arsc ve AndroidManifest.xml ikili çözümleme aktif"
            ),
            InfinityModuleDescriptor(
                id = "apksig_v3",
                titleTr = "APK İmzalama (v1/v2/v3)",
                categoryTr = "Güvenlik",
                requiresNetwork = false,
                state = InfinityModuleState.ACTIVE,
                detailTr = "PKCS#12 RSA-2048 ve apksig doğrulama"
            ),
            InfinityModuleDescriptor(
                id = "visual_studio",
                titleTr = "Görsel Önizleme & Düzenleme",
                categoryTr = "Medya",
                requiresNetwork = false,
                state = InfinityModuleState.INSTALLED,
                detailTr = "Lazy BitmapFactory LruCache (res/ & assets/)"
            ),
            InfinityModuleDescriptor(
                id = "ocr_studio",
                titleTr = "Görsel OCR & Metin Değiştirme",
                categoryTr = "Yapay Zeka (Bulut)",
                requiresNetwork = true,
                state = InfinityModuleState.AVAILABLE,
                detailTr = "Firebase AI Logic multimodal OCR (internet gerekir)"
            ),
            InfinityModuleDescriptor(
                id = "json_studio",
                titleTr = "JSON Studio & Diff",
                categoryTr = "Kod Araçları",
                requiresNetwork = false,
                state = InfinityModuleState.INSTALLED,
                detailTr = "Biçimlendirme, küçültme, satır hatalı doğrulama"
            ),
            InfinityModuleDescriptor(
                id = "ai_assistant",
                titleTr = "AI Kodlama Asistanı",
                categoryTr = "Yapay Zeka (Bulut)",
                requiresNetwork = true,
                state = InfinityModuleState.AVAILABLE,
                detailTr = "Önce/Sonra diff onaylı Gemini 3.8 Flash (internet gerekir)"
            ),
            InfinityModuleDescriptor(
                id = "api_failover_v2",
                titleTr = "Çoklu API & HTTP 456 Failover",
                categoryTr = "Ağ & Çeviri",
                requiresNetwork = true,
                state = InfinityModuleState.ACTIVE,
                detailTr = "DeepL, Google v2, Microsoft, LibreTranslate, Özel REST"
            ),
            InfinityModuleDescriptor(
                id = "mlkit_offline",
                titleTr = "ML Kit Çevrimdışı Çeviri",
                categoryTr = "Dil Modelleri",
                requiresNetwork = false,
                state = InfinityModuleState.INSTALLED,
                detailTr = "Cihaz içi dil algılama & model önbelleği"
            )
        )
    }
}
