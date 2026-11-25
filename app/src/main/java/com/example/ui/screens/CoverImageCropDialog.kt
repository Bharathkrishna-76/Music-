package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.remote.CompressedImageResult
import com.example.data.remote.ImageCompressionUtil
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.RoseFavourite
import com.example.ui.theme.VioletPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Interactive 1:1 cover-art cropper dialog that reads the picked image immediately in a single pass,
 * lets the admin pinch-zoom, pan, and rotate 90°, then crops & compresses directly to JPEG bytes
 * before Google Drive upload (eliminating Android Photo Picker URI expiration errors).
 */
@Composable
fun CoverImageCropDialog(
    imageUri: Uri,
    isCircularGuide: Boolean = false,
    onDismiss: () -> Unit,
    onCropped: (CompressedImageResult) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var originalBytes by remember { mutableLongStateOf(0L) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isCropping by remember { mutableStateOf(false) }

    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(imageUri) {
        isLoading = true
        loadError = null
        zoom = 1f
        panOffset = Offset.Zero
        runCatching {
            ImageCompressionUtil.loadOrientedBitmap(context, imageUri, maxEdgePx = 2048)
        }.onSuccess { (bmp, origBytes) ->
            sourceBitmap?.recycle()
            sourceBitmap = bmp
            originalBytes = origBytes
            isLoading = false
        }.onFailure { err ->
            loadError = err.localizedMessage ?: "Unable to read selected image."
            isLoading = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            sourceBitmap?.recycle()
            sourceBitmap = null
        }
    }

    fun clampOffset(offset: Offset, currentZoom: Float, bmp: Bitmap, box: IntSize): Offset {
        if (box.width <= 0 || box.height <= 0 || bmp.width <= 0 || bmp.height <= 0) return Offset.Zero
        val boxW = box.width.toFloat()
        val boxH = box.height.toFloat()
        val baseScale = max(boxW / bmp.width.toFloat(), boxH / bmp.height.toFloat())
        val displayedW = bmp.width * baseScale * currentZoom
        val displayedH = bmp.height * baseScale * currentZoom
        val maxPanX = ((displayedW - boxW) / 2f).coerceAtLeast(0f)
        val maxPanY = ((displayedH - boxH) / 2f).coerceAtLeast(0f)
        return Offset(
            x = offset.x.coerceIn(-maxPanX, maxPanX),
            y = offset.y.coerceIn(-maxPanY, maxPanY)
        )
    }

    Dialog(
        onDismissRequest = { if (!isCropping) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp)
                .testTag("cover_image_crop_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VioletPrimary.copy(alpha = 0.16f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Crop,
                            contentDescription = null,
                            tint = VioletPrimary,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isCircularGuide) "Crop Artist Photo" else "Crop Cover Artwork",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Drag & pinch to frame • Auto-compressed to Drive",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 1:1 Interactive Crop Viewport
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF0E0E16))
                        .onSizeChanged { viewportSize = it }
                ) {
                    when {
                        isLoading -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = CyanAccent)
                                Text(
                                    text = "Loading image...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }

                        loadError != null -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = RoseFavourite,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = loadError.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        sourceBitmap != null -> {
                            val bmp = sourceBitmap!!
                            val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clipToBounds()
                                    .pointerInput(bmp, viewportSize) {
                                        detectTransformGestures { _, pan, gestureZoom, _ ->
                                            val newZoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                                            val nextOffset = clampOffset(
                                                offset = panOffset + pan,
                                                currentZoom = newZoom,
                                                bmp = bmp,
                                                box = viewportSize
                                            )
                                            zoom = newZoom
                                            panOffset = nextOffset
                                        }
                                    }
                            ) {
                                Image(
                                    bitmap = imageBitmap,
                                    contentDescription = "Crop preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer(
                                            scaleX = zoom,
                                            scaleY = zoom,
                                            translationX = panOffset.x,
                                            translationY = panOffset.y
                                        )
                                )

                                // Rule-of-thirds grid + corner brackets / circular guide
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val w = size.width
                                    val h = size.height

                                    if (isCircularGuide) {
                                        val circlePath = Path().apply {
                                            addOval(Rect(Offset.Zero, Size(w, h)))
                                        }
                                        clipPath(circlePath, clipOp = ClipOp.Difference) {
                                            drawRect(Color.Black.copy(alpha = 0.55f))
                                        }
                                        drawCircle(
                                            color = CyanAccent.copy(alpha = 0.85f),
                                            radius = minOf(w, h) / 2f - 2f,
                                            style = Stroke(width = 3f)
                                        )
                                    }

                                    // Subtle 3x3 rule-of-thirds lines
                                    val gridColor = Color.White.copy(alpha = 0.32f)
                                    for (i in 1..2) {
                                        val x = w * i / 3f
                                        val y = h * i / 3f
                                        drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.5f)
                                        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.5f)
                                    }

                                    // Corner framing brackets
                                    val cornerLen = 28f
                                    val stroke = 5f
                                    val accent = CyanAccent
                                    // Top-left
                                    drawLine(accent, Offset(4f, 4f), Offset(4f + cornerLen, 4f), stroke)
                                    drawLine(accent, Offset(4f, 4f), Offset(4f, 4f + cornerLen), stroke)
                                    // Top-right
                                    drawLine(accent, Offset(w - 4f, 4f), Offset(w - 4f - cornerLen, 4f), stroke)
                                    drawLine(accent, Offset(w - 4f, 4f), Offset(w - 4f, 4f + cornerLen), stroke)
                                    // Bottom-left
                                    drawLine(accent, Offset(4f, h - 4f), Offset(4f + cornerLen, h - 4f), stroke)
                                    drawLine(accent, Offset(4f, h - 4f), Offset(4f, h - 4f - cornerLen), stroke)
                                    // Bottom-right
                                    drawLine(accent, Offset(w - 4f, h - 4f), Offset(w - 4f - cornerLen, h - 4f), stroke)
                                    drawLine(accent, Offset(w - 4f, h - 4f), Offset(w - 4f, h - 4f - cornerLen), stroke)
                                }
                            }
                        }
                    }
                }

                // Zoom Slider + Rotate / Reset Controls
                if (sourceBitmap != null && !isLoading && loadError == null) {
                    val bmp = sourceBitmap!!
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ZoomOut,
                            contentDescription = "Zoom out",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Slider(
                            value = zoom,
                            onValueChange = { newZ ->
                                zoom = newZ
                                panOffset = clampOffset(panOffset, newZ, bmp, viewportSize)
                            },
                            valueRange = 1f..4f,
                            colors = SliderDefaults.colors(
                                thumbColor = VioletPrimary,
                                activeTrackColor = VioletPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Filled.ZoomIn,
                            contentDescription = "Zoom in",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            enabled = !isCropping,
                            onClick = {
                                val old = sourceBitmap ?: return@TextButton
                                val rotated = ImageCompressionUtil.rotateBitmap90(old)
                                if (rotated !== old) old.recycle()
                                sourceBitmap = rotated
                                zoom = 1f
                                panOffset = Offset.Zero
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Rotate 90°")
                        }

                        TextButton(
                            enabled = !isCropping && (zoom != 1f || panOffset != Offset.Zero),
                            onClick = {
                                zoom = 1f
                                panOffset = Offset.Zero
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset")
                        }
                    }
                }

                // Bottom Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        enabled = !isCropping,
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        enabled = sourceBitmap != null && !isLoading && !isCropping && loadError == null,
                        onClick = {
                            val bmp = sourceBitmap ?: return@Button
                            isCropping = true
                            scope.launch {
                                val result = runCatching {
                                    val croppedBitmap = withContext(Dispatchers.Default) {
                                        extractCroppedSquareBitmap(
                                            bitmap = bmp,
                                            viewportSize = viewportSize,
                                            zoom = zoom,
                                            panOffset = panOffset
                                        )
                                    }
                                    try {
                                        ImageCompressionUtil.compressBitmapToJpeg(
                                            bitmap = croppedBitmap,
                                            originalBytes = originalBytes
                                        )
                                    } finally {
                                        if (croppedBitmap !== bmp) croppedBitmap.recycle()
                                    }
                                }
                                isCropping = false
                                result.onSuccess { compressed ->
                                    onCropped(compressed)
                                }.onFailure { err ->
                                    loadError = err.localizedMessage ?: "Failed to crop image."
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("cover_crop_confirm_button")
                    ) {
                        if (isCropping) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Cropping...")
                        } else {
                            Icon(Icons.Filled.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Crop & Upload", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

private fun extractCroppedSquareBitmap(
    bitmap: Bitmap,
    viewportSize: IntSize,
    zoom: Float,
    panOffset: Offset
): Bitmap {
    val bmpW = bitmap.width.toFloat()
    val bmpH = bitmap.height.toFloat()
    if (bmpW <= 0f || bmpH <= 0f) return bitmap

    val boxW = viewportSize.width.coerceAtLeast(1).toFloat()
    val boxH = viewportSize.height.coerceAtLeast(1).toFloat()
    val baseScale = max(boxW / bmpW, boxH / bmpH)
    val totalScale = (baseScale * zoom).coerceAtLeast(0.001f)

    // Visible center in bitmap pixel coordinates
    val visibleCenterX = (bmpW / 2f) - (panOffset.x / totalScale)
    val visibleCenterY = (bmpH / 2f) - (panOffset.y / totalScale)

    val cropW = (boxW / totalScale).coerceIn(1f, bmpW)
    val cropH = (boxH / totalScale).coerceIn(1f, bmpH)

    val left = (visibleCenterX - cropW / 2f).roundToInt().coerceIn(0, (bitmap.width - 1).coerceAtLeast(0))
    val top = (visibleCenterY - cropH / 2f).roundToInt().coerceIn(0, (bitmap.height - 1).coerceAtLeast(0))
    val width = cropW.roundToInt().coerceIn(1, (bitmap.width - left).coerceAtLeast(1))
    val height = cropH.roundToInt().coerceIn(1, (bitmap.height - top).coerceAtLeast(1))

    return Bitmap.createBitmap(bitmap, left, top, width, height)
}
