package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val CAMERA_TAG = "SloyCamera"

@Composable
fun InAppCameraDialog(
    createDirectPhotoFile: () -> File,
    onPhotoCaptured: (File) -> Unit,
    onDismiss: () -> Unit,
    onCameraUnavailable: (Int) -> Unit,
    onPickGallery: () -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val currentCreateFile by rememberUpdatedState(createDirectPhotoFile)
    val currentOnCaptured by rememberUpdatedState(onPhotoCaptured)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnUnavailable by rememberUpdatedState(onCameraUnavailable)
    val currentOnPickGallery by rememberUpdatedState(onPickGallery)

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var canSwitchLens by remember { mutableStateOf(false) }
    var isBinding by remember { mutableStateOf(true) }
    var isCapturing by remember { mutableStateOf(false) }
    var hasImageCaptureBound by remember { mutableStateOf(false) }
    var bindError by remember { mutableStateOf<String?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    LaunchedEffect(lensFacing) {
        isBinding = true
        bindError = null
        hasImageCaptureBound = false
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            previewView.post {
                runCatching {
                    val provider = future.get()
                    cameraProviderRef = provider

                    val hasBack = runCatching {
                        provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
                    }.getOrDefault(false)
                    val hasFront = runCatching {
                        provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
                    }.getOrDefault(false)
                    canSwitchLens = hasBack && hasFront

                    val selectedSelector = when {
                        lensFacing == CameraSelector.LENS_FACING_BACK && hasBack ->
                            CameraSelector.DEFAULT_BACK_CAMERA
                        lensFacing == CameraSelector.LENS_FACING_FRONT && hasFront ->
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        hasBack -> {
                            lensFacing = CameraSelector.LENS_FACING_BACK
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }
                        hasFront -> {
                            lensFacing = CameraSelector.LENS_FACING_FRONT
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        }
                        else -> {
                            val anyInfo = provider.availableCameraInfos.firstOrNull()
                            if (anyInfo != null) {
                                anyInfo.cameraSelector
                            } else {
                                throw IllegalStateException("No camera available")
                            }
                        }
                    }

                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }

                    provider.unbindAll()
                    val boundFull = runCatching {
                        provider.bindToLifecycle(
                            lifecycleOwner,
                            selectedSelector,
                            preview,
                            imageCapture,
                        )
                    }.onFailure { err ->
                        Log.w(CAMERA_TAG, "Preview+ImageCapture bind failed, trying preview only", err)
                    }.isSuccess

                    if (boundFull) {
                        hasImageCaptureBound = true
                    } else {
                        provider.unbindAll()
                        provider.bindToLifecycle(
                            lifecycleOwner,
                            selectedSelector,
                            preview,
                        )
                        hasImageCaptureBound = false
                    }
                    isBinding = false
                }.onFailure { err ->
                    Log.e(CAMERA_TAG, "Camera bind failed", err)
                    isBinding = false
                    bindError = context.getString(R.string.error_camera_unavailable)
                }
            }
        }, mainExecutor)
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { cameraProviderRef?.unbindAll() }
        }
    }

    fun capturePreviewFallback(targetFile: File) {
        val frame = runCatching { previewView.bitmap }.getOrNull()
        if (frame == null) {
            isCapturing = false
            targetFile.delete()
            currentOnUnavailable(R.string.error_photo_save_failed)
            return
        }
        scope.launch {
            val saved = saveBitmapToFile(frame, targetFile)
            frame.recycle()
            isCapturing = false
            if (saved) {
                currentOnCaptured(targetFile)
            } else {
                targetFile.delete()
                currentOnUnavailable(R.string.error_photo_save_failed)
            }
        }
    }

    fun captureInMemoryFallback(targetFile: File) {
        imageCapture.takePicture(
            mainExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val rotation = image.imageInfo.rotationDegrees
                    val rawBitmap = runCatching { image.toBitmap() }.getOrNull()
                    image.close()
                    if (rawBitmap == null) {
                        capturePreviewFallback(targetFile)
                        return
                    }
                    scope.launch {
                        val oriented = rotateIfNeeded(rawBitmap, rotation)
                        val saved = saveBitmapToFile(oriented, targetFile)
                        if (oriented !== rawBitmap) oriented.recycle()
                        rawBitmap.recycle()
                        isCapturing = false
                        if (saved) {
                            currentOnCaptured(targetFile)
                        } else {
                            capturePreviewFallback(targetFile)
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.w(CAMERA_TAG, "In-memory capture failed, trying preview frame", exception)
                    capturePreviewFallback(targetFile)
                }
            },
        )
    }

    Dialog(
        onDismissRequest = { if (!isCapturing) currentOnDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize(),
            )

            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = CircleShape,
                ) {
                    IconButton(
                        onClick = { if (!isCapturing) currentOnDismiss() },
                        modifier = Modifier.testTag("camera_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_sheet),
                            tint = Color.White,
                        )
                    }
                }

                if (canSwitchLens) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = CircleShape,
                    ) {
                        IconButton(
                            onClick = {
                                if (!isCapturing) {
                                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                        CameraSelector.LENS_FACING_FRONT
                                    } else {
                                        CameraSelector.LENS_FACING_BACK
                                    }
                                }
                            },
                            modifier = Modifier.testTag("camera_switch_lens_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cameraswitch,
                                contentDescription = stringResource(R.string.cd_switch_camera),
                                tint = Color.White,
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
            }

            // Loading or error state centered
            if (isBinding) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else if (bindError != null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(48.dp),
                    )
                    Text(
                        text = bindError ?: "",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = {
                                currentOnDismiss()
                                currentOnUnavailable(R.string.error_camera_unavailable)
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.action_cancel),
                                color = Color.White,
                            )
                        }
                        Button(
                            onClick = { currentOnPickGallery() },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_pick_gallery))
                        }
                    }
                }
            }

            // Bottom shutter button
            if (bindError == null && !isBinding) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        onClick = {
                            if (isCapturing) return@Surface
                            isCapturing = true
                            val targetFile = currentCreateFile()
                            if (!hasImageCaptureBound) {
                                capturePreviewFallback(targetFile)
                                return@Surface
                            }
                            val outputOptions = ImageCapture.OutputFileOptions.Builder(targetFile).build()
                            imageCapture.takePicture(
                                outputOptions,
                                mainExecutor,
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        if (targetFile.exists() && targetFile.length() > 0L) {
                                            isCapturing = false
                                            currentOnCaptured(targetFile)
                                        } else {
                                            Log.w(CAMERA_TAG, "Saved file empty, trying in-memory capture")
                                            captureInMemoryFallback(targetFile)
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        Log.w(CAMERA_TAG, "File capture failed, trying in-memory capture", exception)
                                        captureInMemoryFallback(targetFile)
                                    }
                                },
                            )
                        },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = if (isCapturing) 0.5f else 1f),
                        modifier = Modifier
                            .size(76.dp)
                            .border(4.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                            .padding(6.dp)
                            .testTag("camera_shutter_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isCapturing) {
                                CircularProgressIndicator(
                                    color = Color.Black,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun rotateIfNeeded(bitmap: Bitmap, rotationDegrees: Int): Bitmap {
    if (rotationDegrees == 0) return bitmap
    return runCatching {
        val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }.getOrDefault(bitmap)
}

private suspend fun saveBitmapToFile(bitmap: Bitmap, file: File): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        file.parentFile?.mkdirs()
        val ok = FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out).also {
                out.flush()
            }
        }
        ok && file.exists() && file.length() > 0L
    }.onFailure { err ->
        Log.e(CAMERA_TAG, "Failed to write JPEG to ${file.absolutePath}", err)
    }.getOrDefault(false)
}
