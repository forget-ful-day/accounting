package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.Build
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import kotlin.math.max
import kotlin.math.roundToInt

enum class CropAspectRatio(val ratio: Float, val labelRes: Int) {
    SQUARE(1f, R.string.crop_ratio_square),
    LANDSCAPE(4f / 3f, R.string.crop_ratio_landscape),
    PORTRAIT(3f / 4f, R.string.crop_ratio_portrait),
}

@Composable
fun PhotoCropDialog(
    sourceBitmap: Bitmap,
    onCropConfirmed: (Bitmap) -> Unit,
    onSkipCrop: (Bitmap) -> Unit,
    onDismiss: () -> Unit,
) {
    var rotationDegrees by remember(sourceBitmap) { mutableIntStateOf(0) }
    var selectedAspect by remember { mutableStateOf(CropAspectRatio.SQUARE) }
    var zoom by remember(rotationDegrees, selectedAspect) { mutableFloatStateOf(1f) }
    var offsetX by remember(rotationDegrees, selectedAspect) { mutableFloatStateOf(0f) }
    var offsetY by remember(rotationDegrees, selectedAspect) { mutableFloatStateOf(0f) }
    var isProcessing by remember { mutableStateOf(false) }

    var cropWidthPx by remember { mutableFloatStateOf(1f) }
    var cropHeightPx by remember { mutableFloatStateOf(1f) }
    var canvasWidthPx by remember { mutableFloatStateOf(1f) }
    var canvasHeightPx by remember { mutableFloatStateOf(1f) }

    val safeSource = remember(sourceBitmap) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && sourceBitmap.config == Bitmap.Config.HARDWARE) {
            runCatching { sourceBitmap.copy(Bitmap.Config.ARGB_8888, false) }.getOrDefault(sourceBitmap)
        } else {
            sourceBitmap
        }
    }

    val rotatedBitmap = remember(safeSource, rotationDegrees) {
        if (rotationDegrees == 0) {
            safeSource
        } else {
            runCatching {
                val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
                Bitmap.createBitmap(
                    safeSource,
                    0,
                    0,
                    safeSource.width,
                    safeSource.height,
                    matrix,
                    true,
                )
            }.onFailure { err ->
                Log.e("SloyCrop", "Rotation failed", err)
            }.getOrDefault(safeSource)
        }
    }
    val imageBitmap = remember(rotatedBitmap) { rotatedBitmap.asImageBitmap() }

    Dialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0E1013)),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { if (!isProcessing) onDismiss() },
                    modifier = Modifier.testTag("crop_cancel_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = Color.White,
                    )
                }
                Text(
                    text = stringResource(R.string.crop_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
                IconButton(
                    onClick = {
                        if (!isProcessing) {
                            rotationDegrees = (rotationDegrees + 90) % 360
                        }
                    },
                    modifier = Modifier.testTag("crop_rotate_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RotateRight,
                        contentDescription = stringResource(R.string.cd_rotate_photo),
                        tint = Color.White,
                    )
                }
            }

            // Interactive crop canvas — occupies ONLY visible area above the bottom controls
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds(),
                contentAlignment = Alignment.Center,
            ) {
                val density = LocalDensity.current
                val containerWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                val containerHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                val padPx = with(density) { 24.dp.toPx() }

                val availW = (containerWidthPx - padPx * 2f).coerceAtLeast(80f)
                val availH = (containerHeightPx - padPx * 2f).coerceAtLeast(80f)

                val cropW: Float
                val cropH: Float
                if (availW / availH > selectedAspect.ratio) {
                    cropH = availH
                    cropW = cropH * selectedAspect.ratio
                } else {
                    cropW = availW
                    cropH = cropW / selectedAspect.ratio
                }
                val cropLeft = (containerWidthPx - cropW) / 2f
                val cropTop = (containerHeightPx - cropH) / 2f

                canvasWidthPx = containerWidthPx
                canvasHeightPx = containerHeightPx
                cropWidthPx = cropW
                cropHeightPx = cropH

                val bmpW = rotatedBitmap.width.toFloat().coerceAtLeast(1f)
                val bmpH = rotatedBitmap.height.toFloat().coerceAtLeast(1f)
                val baseScale = max(cropW / bmpW, cropH / bmpH)
                val effectiveScale = baseScale * zoom
                val drawnW = bmpW * effectiveScale
                val drawnH = bmpH * effectiveScale

                val maxOffsetX = ((drawnW - cropW) / 2f).coerceAtLeast(0f)
                val maxOffsetY = ((drawnH - cropH) / 2f).coerceAtLeast(0f)
                val clampedX = offsetX.coerceIn(-maxOffsetX, maxOffsetX)
                val clampedY = offsetY.coerceIn(-maxOffsetY, maxOffsetY)

                val currentBaseScale by rememberUpdatedState(baseScale)
                val currentCropW by rememberUpdatedState(cropW)
                val currentCropH by rememberUpdatedState(cropH)
                val currentBmpW by rememberUpdatedState(bmpW)
                val currentBmpH by rememberUpdatedState(bmpH)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(rotationDegrees, selectedAspect) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                val nextZoom = (zoom * gestureZoom).coerceIn(1f, 5f)
                                val nextScale = currentBaseScale * nextZoom
                                val nextMaxX = ((currentBmpW * nextScale - currentCropW) / 2f).coerceAtLeast(0f)
                                val nextMaxY = ((currentBmpH * nextScale - currentCropH) / 2f).coerceAtLeast(0f)
                                zoom = nextZoom
                                offsetX = (offsetX + pan.x).coerceIn(-nextMaxX, nextMaxX)
                                offsetY = (offsetY + pan.y).coerceIn(-nextMaxY, nextMaxY)
                            }
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val imgLeft = (size.width - drawnW) / 2f + clampedX
                        val imgTop = (size.height - drawnH) / 2f + clampedY

                        drawImage(
                            image = imageBitmap,
                            dstOffset = IntOffset(imgLeft.roundToInt(), imgTop.roundToInt()),
                            dstSize = IntSize(drawnW.roundToInt().coerceAtLeast(1), drawnH.roundToInt().coerceAtLeast(1)),
                        )

                        // Dark mask outside crop frame using EvenOdd path
                        val maskPath = Path().apply {
                            fillType = PathFillType.EvenOdd
                            addRect(Rect(offset = Offset.Zero, size = size))
                            addRect(
                                Rect(
                                    left = cropLeft,
                                    top = cropTop,
                                    right = cropLeft + cropW,
                                    bottom = cropTop + cropH,
                                )
                            )
                        }
                        drawPath(maskPath, color = Color.Black.copy(alpha = 0.62f))

                        // Crop border
                        drawRect(
                            color = Color.White,
                            topLeft = Offset(cropLeft, cropTop),
                            size = Size(cropW, cropH),
                            style = Stroke(width = 2.dp.toPx()),
                        )

                        // Rule-of-thirds grid
                        val thirdW = cropW / 3f
                        val thirdH = cropH / 3f
                        val gridColor = Color.White.copy(alpha = 0.35f)
                        val gridStroke = 1.dp.toPx()
                        for (i in 1..2) {
                            drawLine(
                                color = gridColor,
                                start = Offset(cropLeft + thirdW * i, cropTop),
                                end = Offset(cropLeft + thirdW * i, cropTop + cropH),
                                strokeWidth = gridStroke,
                            )
                            drawLine(
                                color = gridColor,
                                start = Offset(cropLeft, cropTop + thirdH * i),
                                end = Offset(cropLeft + cropW, cropTop + thirdH * i),
                                strokeWidth = gridStroke,
                            )
                        }
                    }

                    if (isProcessing) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }
            }

            // Bottom controls OUTSIDE BoxWithConstraints so they never cover the crop box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF14181D))
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.crop_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CropAspectRatio.entries.forEach { aspect ->
                        FilterChip(
                            selected = selectedAspect == aspect,
                            onClick = { if (!isProcessing) selectedAspect = aspect },
                            label = { Text(stringResource(aspect.labelRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                labelColor = Color.White.copy(alpha = 0.85f),
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            if (!isProcessing) {
                                isProcessing = true
                                onSkipCrop(rotatedBitmap)
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("crop_skip_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.crop_skip),
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }

                    Button(
                        onClick = {
                            if (isProcessing) return@Button
                            isProcessing = true
                            val bmpW = rotatedBitmap.width.toFloat().coerceAtLeast(1f)
                            val bmpH = rotatedBitmap.height.toFloat().coerceAtLeast(1f)
                            val cropW = cropWidthPx
                            val cropH = cropHeightPx
                            val baseScale = max(cropW / bmpW, cropH / bmpH)
                            val effectiveScale = (baseScale * zoom).coerceAtLeast(0.001f)
                            val drawnW = bmpW * effectiveScale
                            val drawnH = bmpH * effectiveScale
                            val maxOffsetX = ((drawnW - cropW) / 2f).coerceAtLeast(0f)
                            val maxOffsetY = ((drawnH - cropH) / 2f).coerceAtLeast(0f)
                            val clampedX = offsetX.coerceIn(-maxOffsetX, maxOffsetX)
                            val clampedY = offsetY.coerceIn(-maxOffsetY, maxOffsetY)
                            val cropLeft = (canvasWidthPx - cropW) / 2f
                            val cropTop = (canvasHeightPx - cropH) / 2f
                            val imgLeft = (canvasWidthPx - drawnW) / 2f + clampedX
                            val imgTop = (canvasHeightPx - drawnH) / 2f + clampedY

                            val cropped = runCatching {
                                val srcLeft = ((cropLeft - imgLeft) / effectiveScale)
                                    .roundToInt()
                                    .coerceIn(0, (rotatedBitmap.width - 1).coerceAtLeast(0))
                                val srcTop = ((cropTop - imgTop) / effectiveScale)
                                    .roundToInt()
                                    .coerceIn(0, (rotatedBitmap.height - 1).coerceAtLeast(0))
                                val srcW = (cropW / effectiveScale)
                                    .roundToInt()
                                    .coerceIn(1, (rotatedBitmap.width - srcLeft).coerceAtLeast(1))
                                val srcH = (cropH / effectiveScale)
                                    .roundToInt()
                                    .coerceIn(1, (rotatedBitmap.height - srcTop).coerceAtLeast(1))
                                Bitmap.createBitmap(rotatedBitmap, srcLeft, srcTop, srcW, srcH)
                            }.onFailure { err ->
                                Log.e("SloyCrop", "Crop failed, using uncropped bitmap", err)
                            }.getOrDefault(rotatedBitmap)

                            onCropConfirmed(cropped)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("crop_apply_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.crop_apply))
                    }
                }
            }
        }
    }
}
