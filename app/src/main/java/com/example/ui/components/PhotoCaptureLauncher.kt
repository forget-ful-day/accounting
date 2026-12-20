package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.R
import java.io.File

@Stable
class PhotoCaptureActions(
    private val onLaunchCamera: () -> Unit,
    private val onLaunchGallery: () -> Unit,
) {
    fun launchCamera() = onLaunchCamera()
    fun launchGallery() = onLaunchGallery()
}

@Composable
fun rememberPhotoCaptureActions(
    createDirectPhotoFile: () -> File,
    onLoadBitmapForCrop: (Uri, (Bitmap?) -> Unit) -> Unit,
    onSaveCroppedBitmap: (Bitmap, (String?) -> Unit) -> Unit,
    onPhotoReady: (String?) -> Unit,
    onCameraError: (Int) -> Unit,
): PhotoCaptureActions {
    val context = LocalContext.current
    var showInAppCamera by remember { mutableStateOf(false) }
    var bitmapToCrop by remember { mutableStateOf<Bitmap?>(null) }
    var tempCameraFileToClean by remember { mutableStateOf<File?>(null) }

    val currentCreateFile by rememberUpdatedState(createDirectPhotoFile)
    val currentLoadBitmap by rememberUpdatedState(onLoadBitmapForCrop)
    val currentSaveBitmap by rememberUpdatedState(onSaveCroppedBitmap)
    val currentPhotoReady by rememberUpdatedState(onPhotoReady)
    val currentCameraError by rememberUpdatedState(onCameraError)

    val finishAndCleanTemp = {
        tempCameraFileToClean?.let { file ->
            if (file.exists()) file.delete()
        }
        tempCameraFileToClean = null
        bitmapToCrop = null
    }

    val openCropperForUri = { uri: Uri, tempFile: File? ->
        tempCameraFileToClean = tempFile
        currentLoadBitmap(uri) { loaded ->
            if (loaded != null) {
                bitmapToCrop = loaded
            } else {
                Log.e("SloyPhoto", "Failed to load bitmap for cropping from $uri")
                tempFile?.delete()
                tempCameraFileToClean = null
                currentCameraError(R.string.error_photo_save_failed)
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            showInAppCamera = true
        } else {
            currentCameraError(R.string.error_camera_permission_denied)
        }
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            openCropperForUri(uri, null)
        }
    }

    val launchGalleryInternal = {
        runCatching {
            galleryPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }.onFailure { err ->
            Log.e("SloyPhoto", "Gallery launch failed", err)
            currentCameraError(R.string.error_gallery_unavailable)
        }
    }

    if (showInAppCamera) {
        InAppCameraDialog(
            createDirectPhotoFile = { currentCreateFile() },
            onPhotoCaptured = { file ->
                showInAppCamera = false
                if (file.exists() && file.length() > 0L) {
                    openCropperForUri(Uri.fromFile(file), file)
                } else {
                    Log.e("SloyPhoto", "Captured file missing or empty: ${file.absolutePath}")
                    file.delete()
                    currentCameraError(R.string.error_photo_save_failed)
                }
            },
            onDismiss = { showInAppCamera = false },
            onCameraUnavailable = { errRes ->
                showInAppCamera = false
                currentCameraError(errRes)
            },
            onPickGallery = {
                showInAppCamera = false
                launchGalleryInternal()
            },
        )
    }

    bitmapToCrop?.let { bmp ->
        PhotoCropDialog(
            sourceBitmap = bmp,
            onCropConfirmed = { cropped ->
                currentSaveBitmap(cropped) { savedPath ->
                    finishAndCleanTemp()
                    currentPhotoReady(savedPath)
                }
            },
            onSkipCrop = { original ->
                currentSaveBitmap(original) { savedPath ->
                    finishAndCleanTemp()
                    currentPhotoReady(savedPath)
                }
            },
            onDismiss = { finishAndCleanTemp() },
        )
    }

    return remember(context, cameraPermissionLauncher, galleryPickerLauncher) {
        PhotoCaptureActions(
            onLaunchCamera = {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA,
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPermission) {
                    showInAppCamera = true
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            onLaunchGallery = { launchGalleryInternal() },
        )
    }
}
