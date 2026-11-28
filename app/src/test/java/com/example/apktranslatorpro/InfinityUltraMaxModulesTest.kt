package com.example.apktranslatorpro

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.apktranslatorpro.core.apk.ApkPackager
import com.example.apktranslatorpro.core.infinity.InfinityModuleState
import com.example.apktranslatorpro.core.infinity.SmartInfinityEngine
import com.example.apktranslatorpro.core.media.ApkImageStudioEngine
import com.example.apktranslatorpro.core.media.ImageExportFormat
import com.example.apktranslatorpro.core.translation.OnlineTranslationEngine
import com.example.apktranslatorpro.domain.model.PerformanceProfile
import com.example.apktranslatorpro.ui.screens.JsonStudioHelper
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InfinityUltraMaxModulesTest {

    @Test
    fun `SmartInfinityEngine refreshes real telemetry toggles modules and trims temp caches`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = SmartInfinityEngine(context, OnlineTranslationEngine(context))

        val tempDir = File(context.cacheDir, "image_studio_temp").apply { mkdirs() }
        File(tempDir, "dummy.tmp").writeBytes(ByteArray(2048))

        engine.refreshTelemetry(PerformanceProfile.BALANCED)
        val telemetry = engine.telemetry.value
        assertTrue(telemetry.maxHeapMb > 0)
        assertTrue(telemetry.usedHeapMb >= 0)
        assertEquals(PerformanceProfile.BALANCED, telemetry.profile)

        engine.markModuleState("ocr_studio", InfinityModuleState.ACTIVE, "Hazır")
        assertEquals(
            InfinityModuleState.ACTIVE,
            engine.modules.value.first { it.id == "ocr_studio" }.state
        )

        engine.toggleModuleEnabled("json_studio")
        assertEquals(
            InfinityModuleState.DISABLED,
            engine.modules.value.first { it.id == "json_studio" }.state
        )

        val reclaimed = engine.trimTemporaryCaches(PerformanceProfile.ECONOMY)
        assertTrue(reclaimed >= 2048L)
        assertFalse(File(tempDir, "dummy.tmp").exists())
    }

    @Test
    fun `ApkImageStudioEngine scans PNG in synthetic APK transforms stages diffs restores and repackages`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val studio = ApkImageStudioEngine(context)
        val tempDir = File(context.cacheDir, "studio_unit_test").apply {
            deleteRecursively()
            mkdirs()
        }

        try {
            val bmp = Bitmap.createBitmap(128, 64, Bitmap.Config.ARGB_8888).apply {
                eraseColor(Color.CYAN)
            }
            val pngBytes = ByteArrayOutputStream().use { baos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
                baos.toByteArray()
            }
            bmp.recycle()

            val syntheticApk = File(tempDir, "synthetic.apk")
            ZipOutputStream(syntheticApk.outputStream()).use { zos ->
                zos.putNextEntry(ZipEntry("AndroidManifest.xml"))
                zos.write(byteArrayOf(0x03, 0x00, 0x08, 0x00))
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("resources.arsc"))
                zos.write(ByteArray(16))
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("res/drawable-xhdpi/hero_banner.png"))
                zos.write(pngBytes)
                zos.closeEntry()
            }

            val scanned = studio.scanApkImages(syntheticApk)
            assertEquals(1, scanned.size)
            val entry = scanned.first()
            assertEquals("res/drawable-xhdpi/hero_banner.png", entry.entryPath)
            assertEquals(128, entry.widthPx)
            assertEquals(64, entry.heightPx)

            val preview = studio.loadPreviewBitmap(syntheticApk, entry.entryPath, maxDimensionPx = 64)
            assertNotNull(preview)
            assertTrue((preview?.width ?: Int.MAX_VALUE) <= 64)

            val full = studio.loadFullBitmapForEdit(syntheticApk, entry.entryPath)
            assertNotNull(full)

            val diff = studio.applyTransformAndStage(
                apkFile = syntheticApk,
                entry = entry,
                sourceBitmap = full!!,
                targetWidth = 96,
                targetHeight = 48,
                rotationDegrees = 90f,
                cropInsetRatio = 0.05f,
                exportFormat = ImageExportFormat.WEBP,
                quality = 80
            )
            assertEquals(96, diff.afterWidth)
            assertEquals(48, diff.afterHeight)
            assertTrue(diff.stagedFile.exists())
            assertTrue(diff.afterBytes > 0)

            // Repackage synthetic APK using ApkPackager stagedReplacements
            val outApk = File(tempDir, "repackaged.apk")
            ApkPackager().repackageApkWithUpdatedArsc(
                sourceApk = syntheticApk,
                unsignedOutputApk = outApk,
                updatedArscBytes = ByteArray(16),
                stagedReplacements = mapOf(entry.entryPath to diff.stagedFile)
            )
            assertTrue(outApk.exists())
            ZipFile(outApk).use { zip ->
                val replacedEntry = zip.getEntry(entry.entryPath)
                assertNotNull(replacedEntry)
                val outBytes = zip.getInputStream(replacedEntry).use { it.readBytes() }
                assertEquals(diff.stagedFile.length().toInt(), outBytes.size)
            }

            // Restore removes staged file
            assertTrue(studio.restoreOriginalEntry(entry.entryPath))
            assertFalse(diff.stagedFile.exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `JsonStudioHelper validates formats minifies searches and diffs JSON accurately`() {
        val validRaw = """{"app":"APK Çevirici Plus","version":3,"features":["ai","ocr"]}"""
        val invalidRaw = """{"app":"broken",}"""

        val validReport = JsonStudioHelper.validate(validRaw)
        assertTrue(validReport.isValid)

        val invalidReport = JsonStudioHelper.validate(invalidRaw)
        assertFalse(invalidReport.isValid)

        val formatted = JsonStudioHelper.formatPretty(validRaw).getOrThrow()
        assertTrue(formatted.contains("\n"))
        assertTrue(formatted.contains("\"features\""))

        val minified = JsonStudioHelper.minify(formatted).getOrThrow()
        assertFalse(minified.contains("\n"))

        val matches = JsonStudioHelper.searchMatchingLines(formatted, "ocr")
        assertTrue(matches.isNotEmpty())

        val diff = JsonStudioHelper.buildSimpleDiff(validRaw, formatted)
        assertTrue(diff.any { it.startsWith("- 1:") })
        assertTrue(diff.any { it.startsWith("+ 1:") })
    }
}
