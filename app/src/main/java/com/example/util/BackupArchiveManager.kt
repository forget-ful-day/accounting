package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.PhotoStorageManager
import com.example.data.PrintRecordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object BackupArchiveManager {

    const val REPORT_ENTRY_NAME = "report.csv"
    private const val PHOTOS_ENTRY_PREFIX = "photos/"
    private const val STAGE_ROOT_DIR = "sloy_import_stage"
    private const val MAX_ENTRIES = 5_000
    private const val MAX_SINGLE_FILE_BYTES = 25L * 1024L * 1024L
    private const val MAX_TOTAL_BYTES = 500L * 1024L * 1024L

    suspend fun writeBackupZip(
        outputStream: OutputStream,
        csvContent: String,
        records: List<PrintRecordEntity>,
        photoStorageManager: PhotoStorageManager,
    ) = withContext(Dispatchers.IO) {
        val addedPhotoNames = mutableSetOf<String>()
        ZipOutputStream(outputStream).use { zip ->
            zip.putNextEntry(ZipEntry(REPORT_ENTRY_NAME))
            zip.write(csvContent.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            records.forEach { record ->
                val photoFile = photoStorageManager.getExistingPhotoFile(record.photoPath) ?: return@forEach
                val fileName = photoFile.name
                if (!addedPhotoNames.add(fileName)) return@forEach

                zip.putNextEntry(ZipEntry("$PHOTOS_ENTRY_PREFIX$fileName"))
                photoFile.inputStream().use { input ->
                    input.copyTo(zip)
                }
                zip.closeEntry()
            }
            zip.flush()
        }
    }

    suspend fun parseUriForImport(
        context: Context,
        uri: Uri,
        defaultSpoolTare: Double,
        defaultWasteBinTare: Double,
    ): ImportPreview? = withContext(Dispatchers.IO) {
        val isZip = isZipMagicHeader(context, uri)
        if (!isZip) {
            val content = context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            } ?: return@withContext null
            return@withContext ReportImporter.parseCsv(
                rawContent = content,
                defaultSpoolTare = defaultSpoolTare,
                defaultWasteBinTare = defaultWasteBinTare,
            )
        }

        val stageDir = File(context.cacheDir, "$STAGE_ROOT_DIR/${UUID.randomUUID()}")
        val stagedPhotosDir = File(stageDir, "photos").apply { mkdirs() }
        var csvText: String? = null
        var preferredCsvFound = false
        var entryCount = 0
        var totalBytes = 0L

        try {
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
            input.use { stream ->
                ZipInputStream(stream).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        entryCount++
                        if (entryCount > MAX_ENTRIES) break
                        if (entry.isDirectory) {
                            zip.closeEntry()
                            continue
                        }

                        val rawName = entry.name.replace('\\', '/')
                        val baseName = rawName.substringAfterLast('/').trim()
                        if (baseName.isEmpty()) {
                            zip.closeEntry()
                            continue
                        }

                        if (baseName.endsWith(".csv", ignoreCase = true) && !rawName.startsWith(PHOTOS_ENTRY_PREFIX)) {
                            val bytes = readEntryBounded(zip, MAX_SINGLE_FILE_BYTES) ?: run {
                                zip.closeEntry()
                                continue
                            }
                            totalBytes += bytes.size
                            if (totalBytes > MAX_TOTAL_BYTES) break
                            val isReport = baseName.equals(REPORT_ENTRY_NAME, ignoreCase = true)
                            if (csvText == null || (isReport && !preferredCsvFound)) {
                                csvText = bytes.toString(Charsets.UTF_8)
                                if (isReport) preferredCsvFound = true
                            }
                        } else if (isImageFileName(baseName)) {
                            val targetFile = safeChildFile(stagedPhotosDir, baseName)
                            if (targetFile != null) {
                                val written = copyEntryBounded(zip, targetFile, MAX_SINGLE_FILE_BYTES)
                                if (written >= 0L) {
                                    totalBytes += written
                                    if (totalBytes > MAX_TOTAL_BYTES) {
                                        targetFile.delete()
                                        break
                                    }
                                } else {
                                    targetFile.delete()
                                }
                            }
                        }
                        zip.closeEntry()
                    }
                }
            }

            val parsedCsv = csvText ?: run {
                cleanupStage(stageDir.absolutePath)
                return@withContext null
            }

            val basePreview = ReportImporter.parseCsv(
                rawContent = parsedCsv,
                defaultSpoolTare = defaultSpoolTare,
                defaultWasteBinTare = defaultWasteBinTare,
            )

            val stagedPhotoFiles = stagedPhotosDir.listFiles()?.count { it.isFile && it.length() > 0L } ?: 0
            if (basePreview.isEmpty && stagedPhotoFiles == 0) {
                cleanupStage(stageDir.absolutePath)
                return@withContext basePreview
            }

            basePreview.copy(
                stagedPhotosCount = stagedPhotoFiles,
                isZipArchive = true,
                stageDirPath = stageDir.absolutePath,
            )
        } catch (_: Throwable) {
            cleanupStage(stageDir.absolutePath)
            null
        }
    }

    suspend fun commitStagedPhotos(
        preview: ImportPreview,
        photoStorageManager: PhotoStorageManager,
        replaceExisting: Boolean,
        neededFileNames: Set<String>? = null,
    ): Map<String, String> = withContext(Dispatchers.IO) {
        val stagePath = preview.stageDirPath ?: return@withContext emptyMap()
        val stagedPhotosDir = File(stagePath, "photos")
        if (!stagedPhotosDir.exists() || !stagedPhotosDir.isDirectory) {
            return@withContext emptyMap()
        }

        val stagedFiles = stagedPhotosDir.listFiles()
            ?.filter { file ->
                file.isFile &&
                    file.length() > 0L &&
                    (neededFileNames == null || file.name in neededFileNames)
            }
            .orEmpty()
        if (replaceExisting) {
            photoStorageManager.clearAllPhotos()
        }

        val mapping = mutableMapOf<String, String>()
        stagedFiles.forEach { file ->
            val savedPath = photoStorageManager.importPhotoFile(file, file.name)
            if (savedPath != null) {
                mapping[file.name] = savedPath
            }
        }
        mapping
    }

    fun cleanupStage(stageDirPath: String?) {
        if (stageDirPath.isNullOrBlank()) return
        runCatching {
            File(stageDirPath).deleteRecursively()
        }
    }

    private fun isZipMagicHeader(context: Context, uri: Uri): Boolean {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val header = ByteArray(4)
                val read = input.read(header)
                read >= 4 &&
                    header[0] == 0x50.toByte() &&
                    header[1] == 0x4B.toByte() &&
                    (header[2] == 0x03.toByte() || header[2] == 0x05.toByte() || header[2] == 0x07.toByte())
            } ?: false
        }.getOrDefault(false)
    }

    private fun isImageFileName(name: String): Boolean {
        val lower = name.lowercase()
        return lower.endsWith(".jpg") ||
            lower.endsWith(".jpeg") ||
            lower.endsWith(".png") ||
            lower.endsWith(".webp")
    }

    private fun safeChildFile(parentDir: File, fileName: String): File? {
        val sanitized = fileName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .trim()
        if (sanitized.isEmpty() || sanitized == "." || sanitized == "..") return null
        val candidate = File(parentDir, sanitized)
        return if (candidate.canonicalPath.startsWith(parentDir.canonicalPath + File.separator)) {
            candidate
        } else {
            null
        }
    }

    private fun readEntryBounded(zip: ZipInputStream, maxBytes: Long): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0L
        while (true) {
            val read = zip.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun copyEntryBounded(zip: ZipInputStream, destination: File, maxBytes: Long): Long {
        val buffer = ByteArray(8192)
        var total = 0L
        FileOutputStream(destination).use { output ->
            while (true) {
                val read = zip.read(buffer)
                if (read <= 0) break
                total += read
                if (total > maxBytes) return -1L
                output.write(buffer, 0, read)
            }
            output.flush()
        }
        return total
    }
}
