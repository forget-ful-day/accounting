package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

data class StorageStats(
    val photoCount: Int,
    val totalBytes: Long,
)

class PhotoStorageManager(private val context: Context) {

    private val photosDir: File
        get() = File(context.filesDir, PHOTOS_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun createDirectPhotoFile(): File {
        val dir = photosDir
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "print_${UUID.randomUUID()}.jpg")
    }

    suspend fun loadBitmapForCropping(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = false
                    val srcMax = max(info.size.width, info.size.height)
                    if (srcMax > MAX_CROP_SOURCE_DIMENSION) {
                        val scale = MAX_CROP_SOURCE_DIMENSION.toFloat() / srcMax.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * scale).toInt().coerceAtLeast(1),
                            (info.size.height * scale).toInt().coerceAtLeast(1),
                        )
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "ImageDecoder failed for $uri, falling back to BitmapFactory", err)
            }.getOrNull()
            if (decoded != null) return@withContext ensureSoftwareBitmap(decoded)
        }

        runCatching {
            val bitmap = decodeScaledBitmapFromUri(uri, MAX_CROP_SOURCE_DIMENSION)
                ?: return@withContext null
            val rotated = rotateBitmapIfNeeded(uri, bitmap)
            if (rotated !== bitmap) bitmap.recycle()
            ensureSoftwareBitmap(rotated)
        }.onFailure { err ->
            Log.e(TAG, "BitmapFactory failed for $uri", err)
        }.getOrNull()
    }

    suspend fun saveBitmapToPrivateFile(bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        runCatching {
            val safeBitmap = ensureSoftwareBitmap(bitmap)
            val maxDim = max(safeBitmap.width, safeBitmap.height)
            val finalBitmap = if (maxDim > MAX_IMAGE_DIMENSION) {
                val scale = MAX_IMAGE_DIMENSION.toFloat() / maxDim.toFloat()
                Bitmap.createScaledBitmap(
                    safeBitmap,
                    (safeBitmap.width * scale).toInt().coerceAtLeast(1),
                    (safeBitmap.height * scale).toInt().coerceAtLeast(1),
                    true,
                )
            } else {
                safeBitmap
            }
            val destination = File(photosDir, "print_${UUID.randomUUID()}.jpg")
            val compressed = FileOutputStream(destination).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out).also {
                    out.flush()
                }
            }
            if (finalBitmap !== safeBitmap && finalBitmap !== bitmap) {
                finalBitmap.recycle()
            }
            if (safeBitmap !== bitmap) {
                safeBitmap.recycle()
            }
            if (!compressed || !destination.exists() || destination.length() == 0L) {
                destination.delete()
                Log.e(TAG, "JPEG compress failed or file empty: ${destination.absolutePath}")
                return@withContext null
            }
            destination.absolutePath
        }.onFailure { err ->
            Log.e(TAG, "saveBitmapToPrivateFile failed", err)
        }.getOrNull()
    }

    private fun ensureSoftwareBitmap(bitmap: Bitmap): Bitmap {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            bitmap
        }
    }

    suspend fun normalizeCapturedPhoto(file: File): String? = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() == 0L) return@withContext null
        runCatching {
            val uri = Uri.fromFile(file)
            val bitmap = decodeScaledBitmapFromUri(uri, MAX_IMAGE_DIMENSION) ?: return@withContext file.absolutePath
            val rotated = rotateBitmapIfNeeded(uri, bitmap)
            FileOutputStream(file).use { out ->
                rotated.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            if (rotated !== bitmap) bitmap.recycle()
            rotated.recycle()
            file.absolutePath
        }.getOrElse {
            file.absolutePath.takeIf { file.exists() && file.length() > 0L }
        }
    }

    suspend fun savePhotoFromUri(sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeScaledBitmapFromUri(sourceUri, MAX_IMAGE_DIMENSION) ?: return@withContext null
            val rotated = rotateBitmapIfNeeded(sourceUri, bitmap)
            val path = saveBitmapToPrivateFile(rotated)
            if (rotated !== bitmap) {
                bitmap.recycle()
            }
            rotated.recycle()
            path
        }.getOrNull()
    }

    suspend fun deletePhoto(photoPath: String?) = withContext(Dispatchers.IO) {
        if (photoPath.isNullOrBlank()) return@withContext
        runCatching {
            val file = File(photoPath)
            if (file.exists() && isInsidePhotosDir(file)) {
                file.delete()
            }
        }
    }

    fun getExistingPhotoFile(photoPath: String?): File? {
        if (photoPath.isNullOrBlank()) return null
        val file = File(photoPath)
        return if (file.exists() && file.isFile && file.length() > 0L) file else null
    }

    suspend fun importPhotoFile(sourceFile: File, originalFileName: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            if (!sourceFile.exists() || !sourceFile.isFile || sourceFile.length() == 0L) {
                return@withContext null
            }
            val safeName = sanitizePhotoFileName(originalFileName)
            val ext = safeName.substringAfterLast('.', "jpg").lowercase()
            val validExt = if (ext in setOf("jpg", "jpeg", "png", "webp")) ext else "jpg"
            val destination = File(photosDir, "print_${UUID.randomUUID()}.$validExt")
            sourceFile.inputStream().use { input ->
                FileOutputStream(destination).use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            }
            if (destination.exists() && destination.length() > 0L) {
                destination.absolutePath
            } else {
                destination.delete()
                null
            }
        }.onFailure { err ->
            Log.e(TAG, "importPhotoFile failed for $originalFileName", err)
        }.getOrNull()
    }

    suspend fun clearAllPhotos() = withContext(Dispatchers.IO) {
        runCatching {
            photosDir.listFiles()?.forEach { file ->
                if (file.isFile && isInsidePhotosDir(file)) {
                    file.delete()
                }
            }
        }
    }

    private fun sanitizePhotoFileName(raw: String): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\').trim()
        return base.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "photo.jpg" }
    }

    suspend fun getStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        val files = photosDir.listFiles()?.filter { it.isFile } ?: emptyList()
        StorageStats(
            photoCount = files.size,
            totalBytes = files.sumOf { it.length() },
        )
    }

    private fun isInsidePhotosDir(file: File): Boolean {
        val dirCanonical = photosDir.canonicalPath
        val fileCanonical = file.canonicalPath
        return fileCanonical.startsWith(dirCanonical)
    }

    private fun decodeScaledBitmapFromUri(uri: Uri, targetMaxDimension: Int): Bitmap? {
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        } ?: return null

        val srcWidth = boundsOptions.outWidth
        val srcHeight = boundsOptions.outHeight
        if (srcWidth <= 0 || srcHeight <= 0) return null

        var sampleSize = 1
        val maxDim = max(srcWidth, srcHeight)
        while (maxDim / sampleSize > targetMaxDimension * 2) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        val currentMax = max(decoded.width, decoded.height)
        if (currentMax <= targetMaxDimension) return decoded

        val scale = targetMaxDimension.toFloat() / currentMax.toFloat()
        val newWidth = (decoded.width * scale).toInt().coerceAtLeast(1)
        val newHeight = (decoded.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, newWidth, newHeight, true)
        if (scaled !== decoded) {
            decoded.recycle()
        }
        return scaled
    }

    private fun rotateBitmapIfNeeded(uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }

        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    companion object {
        private const val TAG = "SloyPhoto"
        private const val PHOTOS_DIR_NAME = "print_photos"
        private const val MAX_IMAGE_DIMENSION = 1440
        private const val MAX_CROP_SOURCE_DIMENSION = 1800
        private const val JPEG_QUALITY = 88
    }
}
