package com.statussaver.utils

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.documentfile.provider.DocumentFile
import com.statussaver.models.StatusItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.*
import java.io.InputStream
import java.io.OutputStream   // ✅ import added
import android.content.ContentResolver
import android.os.Environment
import java.io.FileOutputStream


class FileUtils {
    companion object {

        // Image extensions
        val IMAGE_EXTENSIONS = listOf("jpg", "jpeg", "png", "gif", "webp")
        // Video extensions
        val VIDEO_EXTENSIONS = listOf("mp4", "avi", "mov", "mkv")

        /**
         * Save a single status (image/video) to MediaStore
         */

        fun saveStatus(context: Context, item: StatusItem): Boolean {
            return try {
                val resolver: ContentResolver = context.contentResolver

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    // Scoped storage
                    val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, item.fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, if (item.isVideo) "video/mp4" else "image/jpeg")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/StatusSaver")
                    }

                    val destinationUri: Uri = resolver.insert(collection, values) ?: return false

                    val input: InputStream? = resolver.openInputStream(Uri.fromFile(item.file))
                    input ?: return false

                    input.use { inputStream ->
                        resolver.openOutputStream(destinationUri)?.use { outputStream ->
                            inputStream.copyTo(outputStream)
                        }
                    }
                } else {
                    // Legacy storage
                    val directory = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "StatusSaver"
                    )
                    if (!directory.exists()) directory.mkdirs()

                    val destinationFile = File(directory, item.fileName)

                    val input: InputStream? = item.file.inputStream()
                    input ?: return false

                    input.use { inputStream ->
                        FileOutputStream(destinationFile).use { outputStream: OutputStream ->
                            inputStream.copyTo(outputStream)
                        }
                    }
                }

                true
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }


        /**
         * Save multiple statuses in batch
         */
        fun saveBatchStatuses(context: Context, items: List<StatusItem>): Int {
            var successCount = 0
            for (item in items) {
                if (saveStatus(context, item)) {
                    successCount++
                }
            }
            return successCount
        }
        fun getWhatsAppStatusFilesViaSAF(context: Context, permissionHelper: PermissionHelper): List<StatusItem> {
            val result = mutableListOf<StatusItem>()
            val folder: DocumentFile = permissionHelper.getStatusesFolder() ?: return emptyList()

            try {
                folder.listFiles().forEach { doc ->
                    if (!doc.isFile) return@forEach
                    val name = doc.name ?: return@forEach
                    if (name.startsWith(".")) return@forEach
                    if (doc.length() <= 1000) return@forEach

                    val ext = name.substringAfterLast('.', "").lowercase(Locale.getDefault())
                    val isImage = Constants.IMAGE_EXTENSIONS.contains(ext)
                    val isVideo = Constants.VIDEO_EXTENSIONS.contains(ext)
                    if (!isImage && !isVideo) return@forEach

                    result.add(
                        StatusItem(
                            // NOTE: When using SAF, treat file as a Uri path.
                            file = File(name), // placeholder (avoid nulls if your model expects File)
                            fileName = name,
                            filePath = doc.uri.toString(),
                            fileSize = doc.length(),
                            dateModified = doc.lastModified(),
                            isVideo = isVideo,
                            isImage = isImage
                        )
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            return result.sortedByDescending { it.dateModified }
        }

        // Fallback for dev devices where direct access still works
        fun getWhatsAppStatusFilesFallback(): List<StatusItem> {
            val out = mutableListOf<StatusItem>()
            try {
                val directory = File(Constants.WHATSAPP_STATUS_PATH)
                if (directory.exists() && directory.isDirectory) {
                    directory.listFiles()?.forEach { file ->
                        if (!file.isFile || file.name.startsWith(".") || file.length() <= 1000) return@forEach
                        val ext = file.extension.lowercase(Locale.getDefault())
                        val isImage = Constants.IMAGE_EXTENSIONS.contains(ext)
                        val isVideo = Constants.VIDEO_EXTENSIONS.contains(ext)
                        if (!isImage && !isVideo) return@forEach

                        out.add(
                            StatusItem(
                                file = file,
                                fileName = file.name,
                                filePath = file.absolutePath,
                                fileSize = file.length(),
                                dateModified = file.lastModified(),
                                isVideo = isVideo,
                                isImage = isImage
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            return out.sortedByDescending { it.dateModified }
        }

        // Save to gallery via MediaStore (works for SAF or files)
        suspend fun saveStatusToGalleryViaMediaStore(
            context: Context,
            statusItem: StatusItem
        ): Boolean = withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val collection = if (statusItem.isVideo) {
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                } else {
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                }

                val displayName = statusItem.fileName
                val mime = getMimeType(displayName.substringAfterLast('.', ""))

                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mime)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/StatusSaver/")
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                }

                val dstUri = resolver.insert(collection, values) ?: return@withContext false

                resolver.openOutputStream(dstUri)?.use { out ->
                    if (statusItem.filePath.startsWith("content://")) {
                        resolver.openInputStream(Uri.parse(statusItem.filePath))?.use { it.copyTo(out) }
                    } else {
                        FileInputStream(statusItem.file).use { it.copyTo(out) }
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(dstUri, values, null, null)
                }

                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "✅ Saved to gallery", Toast.LENGTH_SHORT).show()
                }
                true
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "❌ Failed to save: ${e.message}", Toast.LENGTH_SHORT).show()
                }
                false
            }
        }

        fun getSavedStatusFiles(): List<StatusItem> = emptyList()

        private fun getMimeType(ext: String): String = when (ext.lowercase(Locale.getDefault())) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "mp4" -> "video/mp4"
            "3gp" -> "video/3gp"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "avi" -> "video/avi"
            else -> "application/octet-stream"
        }
    }
}
