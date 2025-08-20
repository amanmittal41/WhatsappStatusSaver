package com.statussaver.models

import android.os.Build
import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import java.io.File
import java.util.*

@Parcelize
data class StatusItem(
    val file: File,
    val uri: android.net.Uri? = null,   // ✅ Add this
    val fileName: String,
    val filePath: String,
    val fileSize: Long,
    val dateModified: Long,
    val isVideo: Boolean,
    val isImage: Boolean,
    var isSelected: Boolean = false
) : Parcelable {

    val extension: String
        get() = file.extension.lowercase(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                Locale.getDefault()
            } else {
                Locale.ENGLISH
            }
        )

    val formattedSize: String
        get() = formatFileSize(fileSize)

    private fun formatFileSize(bytes: Long): String {
        val kb = 1024
        val mb = kb * 1024

        return when {
            bytes >= mb -> String.format(Locale.getDefault(), "%.1f MB", bytes.toDouble() / mb)
            bytes >= kb -> String.format(Locale.getDefault(), "%.1f KB", bytes.toDouble() / kb)
            else -> "$bytes B"
        }
    }
}