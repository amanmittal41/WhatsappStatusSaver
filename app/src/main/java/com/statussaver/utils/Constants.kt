package com.statussaver.utils

import android.os.Build

object Constants {
    // Common supported image extensions
    val IMAGE_EXTENSIONS = listOf(
        ".jpg", ".jpeg", ".png", ".gif", ".bmp", ".webp", ".heic", ".heif"
    )

    // Common supported video extensions
    val VIDEO_EXTENSIONS = listOf(
        ".mp4", ".mkv", ".avi", ".mov", ".flv", ".wmv", ".webm", ".3gp"
    )

    // Direct FS path (only works pre-SAF and on a few OEMs — keep for fallback/dev)
    val WHATSAPP_STATUS_PATH = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        "/storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media/.Statuses/"
    } else {
        "/storage/emulated/0/WhatsApp/Media/.Statuses/"
    }

    const val SAVED_STATUS_PATH = "/storage/emulated/0/Pictures/StatusSaver/"

    // Request codes
    const val REQUEST_PERMISSION_CODE = 1001
    const val REQUEST_SAF_ACCESS = 1003

    // For logging and Intent building
    const val DOCS_AUTHORITY = "com.android.externalstorage.documents"
    const val PRIMARY_ID = "primary:Android/media/com.whatsapp/WhatsApp/Media/.Statuses"

    // For comparison/debug
    // content://com.android.externalstorage.documents/root/primary
    const val ROOT_PRIMARY = "content://com.android.externalstorage.documents/root/primary"
}
