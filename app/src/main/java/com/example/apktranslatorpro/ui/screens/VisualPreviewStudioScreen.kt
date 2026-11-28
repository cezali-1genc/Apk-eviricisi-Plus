package com.example.apktranslatorpro.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.apktranslatorpro.core.media.ApkImageAssetEntry
import com.example.apktranslatorpro.core.media.ImageExportFormat
import com.example.apktranslatorpro.domain.model.LanguageOption
import com.example.apktranslatorpro.domain.model.PerformanceProfile
import com.example.apktranslatorpro.ui.components.UltraGlassCard
import com.example.apktranslatorpro.ui.components.UltraStatusPill
import com.example.apktranslatorpro.ui.viewmodel.MainUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import kotlin.math.roundToInt

private enum class ImageFilterBucket(val labelTr: String) {
    ALL("Tümü"),
    RES("res/"),
    ASSETS("assets/"),
    FAVORITES("Favoriler"),
    STAGED("Düzenlenenler"),
    XML_DRAWABLE("XML Drawable")
}

private enum class StudioEditorTab(val labelTr: String) {
    PREVIEW("Önizleme"),
    EDIT("Düzenle"),
    OCR("OCR & Çeviri")
}

@Composable
fun VisualPreviewStudioScreen(
    uiState: MainUiState,
    performanceProfile: PerformanceProfile,
    initialOcrTab: Boolean = false,
    onScanImages: () -> Unit,
    loadThumbnailBitmap: suspend (entryPath: String, maxPx: Int) -> Bitmap?,
    loadFullBitmap: suspend (entryPath: String) -> Bitmap?,
    onToggleFavoriteImage: (String) -> Unit,
    onApplyImageTransform: (
        entry: ApkImageAssetEntry,
        sourceBitmap: Bitmap,
        targetWidth: Int,
        targetHeight: Int,
        rotationDegrees: Float,
        cropInsetRatio: Float,
        exportFormat: ImageExportFormat,
        quality: Int
    ) -> Unit,
    onRestoreOriginalImage: (String) -> Unit,
    onExportImageToUri: (entryPath: String, targetUri: Uri) -> Unit,
    onRunOcrOnImage: (Bitmap, LanguageOption) -> Unit,
    onUpdateOcrRegion: (Int, String) -> Unit,
    onRenderAndStageOcrOverlay: (
        entry: ApkImageAssetEntry,
        sourceBitmap: Bitmap,
        exportFormat: ImageExportFormat,
        quality: Int
    ) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    var searchQuery by remember { mutableStateOf("") }
    var filterBucket by remember { mutableStateOf(ImageFilterBucket.ALL) }
    var gridView by remember { mutableStateOf(true) }
    var selectedAssetPath by remember { mutableStateOf<String?>(null) }
    var editorTab by remember(initialOcrTab) {
        mutableStateOf(if (initialOcrTab) StudioEditorTab.OCR else StudioEditorTab.PREVIEW)
    }

    LaunchedEffect(uiState.apkMetadata?.sha256) {
        if (uiState.apkMetadata != null && uiState.imageAssets.isEmpty() && !uiState.isScanningImages) {
            onScanImages()
        }
    }

    val selectedAsset = remember(selectedAssetPath, uiState.imageAssets) {
        uiState.imageAssets.firstOrNull { it.entryPath == selectedAssetPath }
            ?: uiState.imageAssets.firstOrNull { !it.isXmlDrawable }
    }

    val exportImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/*")
    ) { uri ->
        val path = selectedAsset?.entryPath ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            onExportImageToUri(path, uri)
        }
    }

    val filteredAssets = remember(
        uiState.imageAssets,
        searchQuery,
        filterBucket,
        uiState.favoriteImagePaths,
        uiState.stagedAssetReplacements
    ) {
        val q = searchQuery.trim().lowercase()
        uiState.imageAssets.filter { asset ->
            val bucketMatch = when (filterBucket) {
                ImageFilterBucket.ALL -> true
                ImageFilterBucket.RES -> asset.entryPath.startsWith("res/")
                ImageFilterBucket.ASSETS -> asset.entryPath.startsWith("assets/")
                ImageFilterBucket.FAVORITES -> asset.entryPath in uiState.favoriteImagePaths
                ImageFilterBucket.STAGED -> asset.isStagedReplacement || asset.entryPath in uiState.stagedAssetReplacements
                ImageFilterBucket.XML_DRAWABLE -> asset.isXmlDrawable
            }
            val queryMatch = q.isEmpty() ||
                asset.fileName.lowercase().contains(q) ||
                asset.entryPath.lowercase().contains(q) ||
                asset.densityBucket.lowercase().contains(q)
            bucketMatch && queryMatch
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .testTag("visual_preview_studio_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = onBackClick, modifier = Modifier.testTag("visual_studio_back")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                        }
                        Column {
                            Text(
                                text = if (initialOcrTab) "Görsel OCR & Metin Stüdyosu" else "Görsel Önizleme & Düzenleme Stüdyosu",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Profil: ${performanceProfile.labelTr} (${performanceProfile.thumbnailMaxPx}px lazy önbellek)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(onClick = { gridView = !gridView }) {
                        Icon(
                            imageVector = if (gridView) Icons.AutoMirrored.Filled.ViewList else Icons.Filled.GridView,
                            contentDescription = "Görünümü değiştir"
                        )
                    }
                }
            }

            if (uiState.apkMetadata == null) {
                item {
                    UltraGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("APK Seçilmedi", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "APK içindeki res/ ve assets/ görsellerini taramak, düzenlemek veya OCR uygulamak için Çalışma sekmesinden bir APK seçin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                return@LazyColumn
            }

            item {
                UltraGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Taranan Görseller: ${uiState.imageAssets.size} • Hazırlanan: ${uiState.stagedAssetReplacements.size}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            OutlinedButton(onClick = onScanImages, enabled = !uiState.isScanningImages) {
                                Text(if (uiState.isScanningImages) "Taranıyor..." else "Yeniden Tara")
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            placeholder = { Text("Görsel adı, yol veya yoğunluk (xxhdpi, assets)...") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("visual_studio_search")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ImageFilterBucket.entries.forEach { bucket ->
                                FilterChip(
                                    selected = filterBucket == bucket,
                                    onClick = { filterBucket = bucket },
                                    label = { Text(bucket.labelTr) }
                                )
                            }
                        }
                    }
                }
            }

            if (selectedAsset != null) {
                item {
                    SelectedAssetInspectorCard(
                        asset = selectedAsset,
                        isFavorite = selectedAsset.entryPath in uiState.favoriteImagePaths,
                        editorTab = editorTab,
                        uiState = uiState,
                        loadFullBitmap = loadFullBitmap,
                        onSelectTab = { editorTab = it },
                        onToggleFavorite = { onToggleFavoriteImage(selectedAsset.entryPath) },
                        onApplyTransform = onApplyImageTransform,
                        onRestoreOriginal = { onRestoreOriginalImage(selectedAsset.entryPath) },
                        onExportClick = { exportImageLauncher.launch(selectedAsset.fileName) },
                        onRunOcr = onRunOcrOnImage,
                        onUpdateOcrRegion = onUpdateOcrRegion,
                        onRenderOcrOverlay = onRenderAndStageOcrOverlay
                    )
                }
            }

            if (gridView) {
                val chunked = filteredAssets.take(120).chunked(2)
                items(chunked) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { asset ->
                            ImageAssetTileCard(
                                asset = asset,
                                selected = selectedAsset?.entryPath == asset.entryPath,
                                isFavorite = asset.entryPath in uiState.favoriteImagePaths,
                                maxThumbPx = performanceProfile.thumbnailMaxPx,
                                loadThumbnailBitmap = loadThumbnailBitmap,
                                onClick = { selectedAssetPath = asset.entryPath },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(filteredAssets.take(120), key = { it.entryPath }) { asset ->
                    ImageAssetTileCard(
                        asset = asset,
                        selected = selectedAsset?.entryPath == asset.entryPath,
                        isFavorite = asset.entryPath in uiState.favoriteImagePaths,
                        maxThumbPx = performanceProfile.thumbnailMaxPx,
                        loadThumbnailBitmap = loadThumbnailBitmap,
                        onClick = { selectedAssetPath = asset.entryPath },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ImageAssetTileCard(
    asset: ApkImageAssetEntry,
    selected: Boolean,
    isFavorite: Boolean,
    maxThumbPx: Int,
    loadThumbnailBitmap: suspend (String, Int) -> Bitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var thumbBitmap by remember(asset.entryPath, asset.isStagedReplacement, maxThumbPx) {
        mutableStateOf<Bitmap?>(null)
    }

    LaunchedEffect(asset.entryPath, asset.isStagedReplacement, maxThumbPx) {
        if (!asset.isXmlDrawable) {
            thumbBitmap = loadThumbnailBitmap(asset.entryPath, maxThumbPx)
        }
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val bmp = thumbBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = asset.fileName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(4.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (asset.isXmlDrawable) Icons.Filled.Image else Icons.Filled.BrokenImage,
                        contentDescription = asset.fileName,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                if (asset.isStagedReplacement) {
                    UltraStatusPill(
                        text = "Hazır",
                        color = StatusSuccess,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                    )
                }
                if (isFavorite) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "Favori",
                        tint = StatusWarning,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                            .size(16.dp)
                    )
                }
            }
            Text(
                text = asset.fileName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${asset.formatLabel} • ${asset.widthPx}×${asset.heightPx} • ${asset.densityBucket}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SelectedAssetInspectorCard(
    asset: ApkImageAssetEntry,
    isFavorite: Boolean,
    editorTab: StudioEditorTab,
    uiState: MainUiState,
    loadFullBitmap: suspend (String) -> Bitmap?,
    onSelectTab: (StudioEditorTab) -> Unit,
    onToggleFavorite: () -> Unit,
    onApplyTransform: (ApkImageAssetEntry, Bitmap, Int, Int, Float, Float, ImageExportFormat, Int) -> Unit,
    onRestoreOriginal: () -> Unit,
    onExportClick: () -> Unit,
    onRunOcr: (Bitmap, LanguageOption) -> Unit,
    onUpdateOcrRegion: (Int, String) -> Unit,
    onRenderOcrOverlay: (ApkImageAssetEntry, Bitmap, ImageExportFormat, Int) -> Unit
) {
    var fullBitmap by remember(asset.entryPath, asset.isStagedReplacement) { mutableStateOf<Bitmap?>(null) }
    var zoomScale by remember(asset.entryPath) { mutableFloatStateOf(1f) }
    var rotationDeg by remember(asset.entryPath) { mutableFloatStateOf(0f) }
    var targetWidthText by remember(asset.entryPath, asset.widthPx) {
        mutableStateOf(asset.widthPx.coerceAtLeast(64).toString())
    }
    var targetHeightText by remember(asset.entryPath, asset.heightPx) {
        mutableStateOf(asset.heightPx.coerceAtLeast(64).toString())
    }
    var cropRatio by remember(asset.entryPath) { mutableFloatStateOf(0f) }
    var exportFormat by remember(asset.entryPath) {
        mutableStateOf(
            when {
                asset.formatLabel.contains("WEBP") -> ImageExportFormat.WEBP
                asset.formatLabel.contains("JPG") || asset.formatLabel.contains("JPEG") -> ImageExportFormat.JPEG
                else -> ImageExportFormat.PNG
            }
        )
    }
    var qualityPct by remember(asset.entryPath) { mutableIntStateOf(90) }

    LaunchedEffect(asset.entryPath, asset.isStagedReplacement) {
        if (!asset.isXmlDrawable) {
            fullBitmap = loadFullBitmap(asset.entryPath)
        } else {
            fullBitmap = null
        }
    }

    UltraGlassCard(
        accentColor = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(asset.fileName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = asset.entryPath,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = "Favorilere ekle",
                            tint = if (isFavorite) StatusWarning else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onExportClick) {
                        Icon(Icons.Filled.Download, contentDescription = "Dışa aktar")
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                StudioEditorTab.entries.forEachIndexed { idx, tab ->
                    SegmentedButton(
                        selected = editorTab == tab,
                        onClick = { onSelectTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(idx, StudioEditorTab.entries.size),
                        modifier = Modifier.testTag("visual_tab_${tab.name.lowercase()}")
                    ) {
                        Text(tab.labelTr, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A0F1D)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = fullBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = asset.fileName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .graphicsLayer(
                                scaleX = zoomScale,
                                scaleY = zoomScale,
                                rotationZ = rotationDeg
                            )
                    )
                } else {
                    Text(
                        text = if (asset.isXmlDrawable) "Vektörel XML Drawable (${asset.entryPath})" else "Bitmap yükleniyor...",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            when (editorTab) {
                StudioEditorTab.PREVIEW -> {
                    Text(
                        text = "Yakınlaştır: ${"%.1f".format(zoomScale)}× • Döndürme: ${rotationDeg.roundToInt()}°",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = zoomScale,
                        onValueChange = { zoomScale = it },
                        valueRange = 0.5f..3f
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { rotationDeg = (rotationDeg + 90f) % 360f },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("90° Döndür")
                        }
                        if (asset.isStagedReplacement) {
                            OutlinedButton(
                                onClick = onRestoreOriginal,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Restore, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Orijinale Dön")
                            }
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Çözünürlük: ${asset.widthPx} × ${asset.heightPx} px", style = MaterialTheme.typography.bodySmall)
                            Text("Biçim & Yoğunluk: ${asset.formatLabel} (${asset.densityBucket}) • Şeffaflık (Alpha): ${if (asset.hasAlpha) "Var" else "Yok"}", style = MaterialTheme.typography.bodySmall)
                            Text("Boyut: ${asset.uncompressedBytes} B (Sıkıştırılmış: ${asset.compressedBytes} B) • SHA: ${asset.sha256Short}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                StudioEditorTab.EDIT -> {
                    val bmp = fullBitmap
                    if (bmp == null) {
                        Text("Yalnızca raster görseller (PNG/JPG/WEBP) yeniden boyutlandırılabilir.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = targetWidthText,
                                onValueChange = { targetWidthText = it.filter(Char::isDigit) },
                                label = { Text("Genişlik (px)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = targetHeightText,
                                onValueChange = { targetHeightText = it.filter(Char::isDigit) },
                                label = { Text("Yükseklik (px)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text("Kenar Kırpma Oranı: %${(cropRatio * 100).roundToInt()}", style = MaterialTheme.typography.labelMedium)
                        Slider(value = cropRatio, onValueChange = { cropRatio = it }, valueRange = 0f..0.30f)

                        Text("Çıktı Kalitesi: %$qualityPct", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = qualityPct.toFloat(),
                            onValueChange = { qualityPct = it.roundToInt() },
                            valueRange = 25f..100f
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ImageExportFormat.entries.forEach { fmt ->
                                FilterChip(
                                    selected = exportFormat == fmt,
                                    onClick = { exportFormat = fmt },
                                    label = { Text(fmt.label) }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val w = targetWidthText.toIntOrNull() ?: bmp.width
                                val h = targetHeightText.toIntOrNull() ?: bmp.height
                                onApplyTransform(asset, bmp, w, h, rotationDeg, cropRatio, exportFormat, qualityPct)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("apply_image_edit_button")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Değişikliği Uygula & APK Kuyruğuna Ekle")
                        }
                    }

                    uiState.lastImageDiff?.takeIf { it.entryPath == asset.entryPath }?.let { diff ->
                        val deltaPct = if (diff.beforeBytes > 0) {
                            (((diff.afterBytes - diff.beforeBytes).toDouble() / diff.beforeBytes.toDouble()) * 100.0).roundToInt()
                        } else 0
                        Surface(
                            color = StatusSuccess.copy(alpha = 0.14f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("image_before_after_diff")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Önce / Sonra Karşılaştırması", style = MaterialTheme.typography.titleSmall, color = StatusSuccess)
                                Text("Önce: ${diff.beforeWidth}×${diff.beforeHeight} • ${diff.beforeBytes} B • ${diff.beforeFormat}", style = MaterialTheme.typography.bodySmall)
                                Text("Sonra: ${diff.afterWidth}×${diff.afterHeight} • ${diff.afterBytes} B ($deltaPct%) • ${diff.afterFormat}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                StudioEditorTab.OCR -> {
                    Surface(
                        color = StatusInfo.copy(alpha = 0.14f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Wifi, contentDescription = null, tint = StatusInfo)
                            Text(
                                text = "Görsel OCR & Metin Çevirisi, Firebase AI Logic (gemini-3.8-flash) kullanır ve aktif internet bağlantısı gerektirir.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    val bmp = fullBitmap
                    Button(
                        onClick = { if (bmp != null) onRunOcr(bmp, uiState.targetLanguage) },
                        enabled = bmp != null && !uiState.ocrLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("run_ocr_button")
                    ) {
                        if (uiState.ocrLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text("Gemini Görseli Tarıyor...")
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Görseldeki Metni Tara & ${uiState.targetLanguage.displayNameTr} Çevir")
                        }
                    }

                    if (!uiState.ocrErrorMessage.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = uiState.ocrErrorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (uiState.ocrRegions.isNotEmpty()) {
                        Text(
                            text = "Algılanan Dil: ${uiState.ocrDetectedLang} (${uiState.ocrRegions.size} metin bölgesi)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        uiState.ocrRegions.forEach { region ->
                            OutlinedTextField(
                                value = region.translatedText,
                                onValueChange = { onUpdateOcrRegion(region.id, it) },
                                label = { Text("Orijinal: ${region.originalText}") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (bmp != null) {
                            Button(
                                onClick = { onRenderOcrOverlay(asset, bmp, exportFormat, qualityPct) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("apply_ocr_overlay_button")
                            ) {
                                Text("Çevrilen Metni Görsele İşle & APK'ya Hazırla")
                            }
                        }
                    }
                }
            }
        }
    }
}
