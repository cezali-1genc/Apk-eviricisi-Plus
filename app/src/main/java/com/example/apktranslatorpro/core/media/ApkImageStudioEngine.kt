package com.example.apktranslatorpro.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.util.LruCache
import com.example.apktranslatorpro.core.security.SecurityGuards
import com.example.apktranslatorpro.domain.model.PerformanceProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile

enum class ImageExportFormat(val extension: String, val label: String) {
    PNG("png", "PNG (Kayıpsız)"),
    JPEG("jpg", "JPG (Sıkıştırılmış)"),
    WEBP("webp", "WEBP (Modern)")
}

data class ApkImageAssetEntry(
    val entryPath: String,
    val fileName: String,
    val folderBucket: String,
    val densityBucket: String,
    val formatLabel: String,
    val isNinePatch: Boolean,
    val isXmlDrawable: Boolean,
    val compressedBytes: Long,
    val uncompressedBytes: Long,
    val widthPx: Int,
    val heightPx: Int,
    val hasAlpha: Boolean,
    val sha256Short: String,
    val isStagedReplacement: Boolean = false
)

data class ImageComparisonDiff(
    val entryPath: String,
    val beforeWidth: Int,
    val beforeHeight: Int,
    val beforeBytes: Long,
    val beforeFormat: String,
    val beforeAlpha: Boolean,
    val afterWidth: Int,
    val afterHeight: Int,
    val afterBytes: Long,
    val afterFormat: String,
    val afterAlpha: Boolean,
    val stagedFile: File
)

class ApkImageStudioEngine(private val context: Context) {

    private var currentCacheKb: Int = PerformanceProfile.BALANCED.bitmapCacheKb
    private var thumbnailCache = createLruCache(currentCacheKb)

    private fun createLruCache(maxKb: Int): LruCache<String, Bitmap> {
        val safeKb = maxKb.coerceIn(1024, 24 * 1024)
        return object : LruCache<String, Bitmap>(safeKb) {
            override fun sizeOf(key: String, value: Bitmap): Int =
                (value.byteCount / 1024).coerceAtLeast(1)
        }
    }

    fun configureForProfile(profile: PerformanceProfile) {
        if (currentCacheKb != profile.bitmapCacheKb) {
            currentCacheKb = profile.bitmapCacheKb
            thumbnailCache.evictAll()
            thumbnailCache = createLruCache(profile.bitmapCacheKb)
        }
    }

    fun clearThumbnailCache() {
        thumbnailCache.evictAll()
    }

    suspend fun scanApkImages(apkFile: File): List<ApkImageAssetEntry> = withContext(Dispatchers.IO) {
        if (!apkFile.exists()) return@withContext emptyList()
        val stagedDir = File(context.filesDir, "studio_staged").apply { mkdirs() }
        val result = mutableListOf<ApkImageAssetEntry>()

        ZipFile(apkFile).use { zip ->
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory) continue
                val path = runCatching { SecurityGuards.validateZipEntryPath(entry.name) }.getOrNull() ?: continue
                if (!path.startsWith("res/") && !path.startsWith("assets/")) continue

                val lower = path.lowercase()
                val isRaster = lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
                    lower.endsWith(".webp") || lower.endsWith(".gif") || lower.endsWith(".bmp")
                val isXmlDrawable = path.startsWith("res/drawable") && lower.endsWith(".xml")
                if (!isRaster && !isXmlDrawable) continue

                val fileName = path.substringAfterLast('/')
                val folderBucket = path.substringBeforeLast('/')
                val densityBucket = extractDensityBucket(folderBucket)
                val isNinePatch = lower.endsWith(".9.png")
                val formatLabel = when {
                    isNinePatch -> "9-PATCH PNG"
                    lower.endsWith(".png") -> "PNG"
                    lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "JPEG"
                    lower.endsWith(".webp") -> "WEBP"
                    lower.endsWith(".gif") -> "GIF"
                    lower.endsWith(".bmp") -> "BMP"
                    isXmlDrawable -> "XML DRAWABLE"
                    else -> "IMAGE"
                }

                var width = 0
                var height = 0
                var hasAlpha = lower.endsWith(".png") || lower.endsWith(".webp") || lower.endsWith(".gif")
                var shaShort = ""

                if (isRaster && entry.size in 1L..(8L * 1024L * 1024L)) {
                    runCatching {
                        zip.getInputStream(entry).use { input ->
                            val bytes = input.readBytes()
                            shaShort = SecurityGuards.computeSha256(bytes).take(12)
                            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                            width = opts.outWidth.coerceAtLeast(0)
                            height = opts.outHeight.coerceAtLeast(0)
                        }
                    }
                } else {
                    shaShort = "${entry.crc.toString(16)}"
                }

                val stagedFile = File(stagedDir, safeStagedFilename(path))
                result.add(
                    ApkImageAssetEntry(
                        entryPath = path,
                        fileName = fileName,
                        folderBucket = folderBucket,
                        densityBucket = densityBucket,
                        formatLabel = formatLabel,
                        isNinePatch = isNinePatch,
                        isXmlDrawable = isXmlDrawable,
                        compressedBytes = entry.compressedSize.coerceAtLeast(0L),
                        uncompressedBytes = entry.size.coerceAtLeast(0L),
                        widthPx = width,
                        heightPx = height,
                        hasAlpha = hasAlpha,
                        sha256Short = shaShort,
                        isStagedReplacement = stagedFile.exists()
                    )
                )
            }
        }
        result.sortedWith(compareBy<ApkImageAssetEntry> { it.isXmlDrawable }.thenBy { it.entryPath })
    }

    suspend fun loadPreviewBitmap(
        apkFile: File,
        entryPath: String,
        maxDimensionPx: Int,
        stagedFile: File? = null
    ): Bitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "${apkFile.lastModified()}|$entryPath|$maxDimensionPx|${stagedFile?.lastModified() ?: 0L}"
        thumbnailCache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return@withContext it }

        val rawBytes: ByteArray = when {
            stagedFile != null && stagedFile.exists() -> stagedFile.readBytes()
            apkFile.exists() -> {
                ZipFile(apkFile).use { zip ->
                    val ze = zip.getEntry(entryPath) ?: return@withContext null
                    if (ze.size > SecurityGuards.MAX_SINGLE_ENTRY_BYTES) return@withContext null
                    zip.getInputStream(ze).use { it.readBytes() }
                }
            }
            else -> return@withContext null
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimensionPx, maxDimensionPx)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
        if (decoded != null) {
            thumbnailCache.put(cacheKey, decoded)
        }
        decoded
    }

    suspend fun loadFullBitmapForEdit(
        apkFile: File,
        entryPath: String,
        stagedFile: File? = null
    ): Bitmap? = loadPreviewBitmap(
        apkFile = apkFile,
        entryPath = entryPath,
        maxDimensionPx = 2048,
        stagedFile = stagedFile
    )

    suspend fun applyTransformAndStage(
        apkFile: File,
        entry: ApkImageAssetEntry,
        sourceBitmap: Bitmap,
        targetWidth: Int,
        targetHeight: Int,
        rotationDegrees: Float,
        cropInsetRatio: Float,
        exportFormat: ImageExportFormat,
        quality: Int
    ): ImageComparisonDiff = withContext(Dispatchers.IO) {
        ensureOriginalBackup(apkFile, entry.entryPath)

        var working = sourceBitmap
        val clampedCrop = cropInsetRatio.coerceIn(0f, 0.35f)
        if (clampedCrop > 0.005f && working.width > 16 && working.height > 16) {
            val dx = (working.width * clampedCrop).toInt().coerceAtLeast(0)
            val dy = (working.height * clampedCrop).toInt().coerceAtLeast(0)
            val cw = (working.width - dx * 2).coerceAtLeast(4)
            val ch = (working.height - dy * 2).coerceAtLeast(4)
            working = Bitmap.createBitmap(working, dx, dy, cw, ch)
        }

        val normalizedRot = ((rotationDegrees % 360f) + 360f) % 360f
        if (normalizedRot != 0f) {
            val matrix = Matrix().apply { postRotate(normalizedRot) }
            working = Bitmap.createBitmap(working, 0, 0, working.width, working.height, matrix, true)
        }

        val safeW = targetWidth.coerceIn(8, 4096)
        val safeH = targetHeight.coerceIn(8, 4096)
        if (safeW != working.width || safeH != working.height) {
            working = Bitmap.createScaledBitmap(working, safeW, safeH, true)
        }

        val finalBitmap = if (exportFormat == ImageExportFormat.JPEG && working.hasAlpha()) {
            val opaque = Bitmap.createBitmap(working.width, working.height, Bitmap.Config.RGB_565)
            val canvas = Canvas(opaque)
            canvas.drawColor(android.graphics.Color.BLACK)
            canvas.drawBitmap(working, 0f, 0f, null)
            opaque
        } else {
            working
        }

        val stagedFile = stageEditedBitmap(entry.entryPath, finalBitmap, exportFormat, quality)
        ImageComparisonDiff(
            entryPath = entry.entryPath,
            beforeWidth = entry.widthPx,
            beforeHeight = entry.heightPx,
            beforeBytes = entry.uncompressedBytes,
            beforeFormat = entry.formatLabel,
            beforeAlpha = entry.hasAlpha,
            afterWidth = finalBitmap.width,
            afterHeight = finalBitmap.height,
            afterBytes = stagedFile.length(),
            afterFormat = exportFormat.label,
            afterAlpha = finalBitmap.hasAlpha(),
            stagedFile = stagedFile
        )
    }

    suspend fun stageEditedBitmap(
        entryPath: String,
        bitmap: Bitmap,
        exportFormat: ImageExportFormat,
        quality: Int
    ): File = withContext(Dispatchers.IO) {
        val stagedDir = File(context.filesDir, "studio_staged").apply { mkdirs() }
        val stagedFile = File(stagedDir, safeStagedFilename(entryPath))
        val baos = ByteArrayOutputStream()
        val safeQ = quality.coerceIn(10, 100)

        @Suppress("DEPRECATION")
        val compressFormat = when (exportFormat) {
            ImageExportFormat.PNG -> Bitmap.CompressFormat.PNG
            ImageExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
            ImageExportFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                Bitmap.CompressFormat.WEBP
            }
        }
        bitmap.compress(compressFormat, safeQ, baos)
        FileOutputStream(stagedFile).use { it.write(baos.toByteArray()) }
        stagedFile
    }

    suspend fun ensureOriginalBackup(apkFile: File, entryPath: String): File? = withContext(Dispatchers.IO) {
        val backupDir = File(context.filesDir, "studio_backups").apply { mkdirs() }
        val backupFile = File(backupDir, safeStagedFilename(entryPath))
        if (backupFile.exists()) return@withContext backupFile
        ZipFile(apkFile).use { zip ->
            val ze = zip.getEntry(entryPath) ?: return@withContext null
            zip.getInputStream(ze).use { inp ->
                FileOutputStream(backupFile).use { out -> inp.copyTo(out) }
            }
        }
        backupFile
    }

    suspend fun restoreOriginalEntry(entryPath: String): Boolean = withContext(Dispatchers.IO) {
        val stagedFile = File(File(context.filesDir, "studio_staged"), safeStagedFilename(entryPath))
        if (stagedFile.exists()) stagedFile.delete() else true
    }

    suspend fun exportImageToUri(
        apkFile: File,
        entryPath: String,
        stagedFile: File?,
        targetUri: Uri
    ) = withContext(Dispatchers.IO) {
        val bytes = when {
            stagedFile != null && stagedFile.exists() -> stagedFile.readBytes()
            else -> ZipFile(apkFile).use { zip ->
                val ze = zip.getEntry(entryPath)
                    ?: throw IllegalArgumentException("APK içinde '$entryPath' bulunamadı.")
                zip.getInputStream(ze).use { it.readBytes() }
            }
        }
        val out = context.contentResolver.openOutputStream(targetUri)
            ?: throw IllegalStateException("Hedef URI yazılabilir değil.")
        out.use { it.write(bytes) }
    }

    private fun safeStagedFilename(entryPath: String): String =
        SecurityGuards.computeSha256(entryPath.toByteArray(Charsets.UTF_8)).take(20) +
            "_" + entryPath.substringAfterLast('/')

    private fun extractDensityBucket(folderBucket: String): String = when {
        folderBucket.contains("xxxhdpi") -> "xxxhdpi"
        folderBucket.contains("xxhdpi") -> "xxhdpi"
        folderBucket.contains("xhdpi") -> "xhdpi"
        folderBucket.contains("hdpi") -> "hdpi"
        folderBucket.contains("mdpi") -> "mdpi"
        folderBucket.contains("ldpi") -> "ldpi"
        folderBucket.contains("nodpi") -> "nodpi"
        folderBucket.contains("anydpi") -> "anydpi"
        folderBucket.startsWith("assets") -> "assets"
        else -> "default"
    }

    companion object {
        internal fun calculateInSampleSize(
            rawWidth: Int,
            rawHeight: Int,
            reqWidth: Int,
            reqHeight: Int
        ): Int {
            var inSampleSize = 1
            while ((rawHeight / inSampleSize) > reqHeight || (rawWidth / inSampleSize) > reqWidth) {
                if ((rawHeight / (inSampleSize * 2)) < 1 || (rawWidth / (inSampleSize * 2)) < 1) break
                inSampleSize *= 2
            }
            return inSampleSize.coerceAtLeast(1)
        }
    }
}
