package com.statussaver.utils

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile

class PermissionHelper(private val activity: Activity) {

    private val prefs: SharedPreferences =
        activity.getSharedPreferences("status_saver_prefs", Context.MODE_PRIVATE)

    // ---- runtime media permissions -------------------------------------------------------------

    fun checkStoragePermission(): Boolean {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                ContextCompat.checkSelfPermission(activity, Manifest.permission.READ_MEDIA_IMAGES) ==
                        PackageManager.PERMISSION_GRANTED &&
                        ContextCompat.checkSelfPermission(activity, Manifest.permission.READ_MEDIA_VIDEO) ==
                        PackageManager.PERMISSION_GRANTED
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
                ContextCompat.checkSelfPermission(
                    activity, Manifest.permission.READ_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED
            }
            else -> true
        }
    }

    fun requestStoragePermission() {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                ActivityCompat.requestPermissions(
                    activity,
                    arrayOf(
                        Manifest.permission.READ_MEDIA_IMAGES,
                        Manifest.permission.READ_MEDIA_VIDEO
                    ),
                    Constants.REQUEST_PERMISSION_CODE
                )
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
                ActivityCompat.requestPermissions(
                    activity,
                    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                    Constants.REQUEST_PERMISSION_CODE
                )
            }
        }
    }

    // ---- SAF: open picker already pointing to .Statuses (root + document "mix") ----------------

    /**
     * Build an ACTION_OPEN_DOCUMENT_TREE intent that:
     * 1) sets data to ROOT/primary, and
     * 2) sets EXTRA_INITIAL_URI to the DOCUMENT for .Statuses
     *
     * This produces the same "Mixed INITIAL_URI scheme" + "Mixed uri: .../document/primary%3A..."
     * log you showed from the Play-Store app, and on ASUS/Google DocumentsUI tends to jump
     * straight into the .Statuses folder (or one tap away).
     */
    fun buildOpenStatusesTreeIntent(): Intent {
        val root = Uri.parse(Constants.ROOT_PRIMARY)

        // content://com.android.externalstorage.documents/document/primary:Android/media/...
        val documentUri = DocumentsContract.buildDocumentUri(
            Constants.DOCS_AUTHORITY,
            Constants.PRIMARY_ID
        )

        // Also build a "tree" uri for when users pick and we persist
        val treeForPersist = DocumentsContract.buildTreeDocumentUri(
            Constants.DOCS_AUTHORITY,
            Constants.PRIMARY_ID
        )

        // Stash for debug/compare if you want to log later
        prefs.edit().putString("expected_tree_uri", treeForPersist.toString()).apply()

        return Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                        Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
            )

            // Show hidden folders button if OEM honors it
            putExtra("android.content.extra.SHOW_ADVANCED", true)

            // This line makes the "Mixed INITIAL_URI scheme: .../root/primary"
            data = root

            // This line makes the "Mixed uri: .../document/primary%3AAndroid%2Fmedia%2F..."
            putExtra(DocumentsContract.EXTRA_INITIAL_URI, documentUri)
        }
    }

    // ---- Persist + read the picked tree --------------------------------------------------------

    fun saveStatusesUriFromPicker(treeUri: Uri) {
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            activity.contentResolver.takePersistableUriPermission(treeUri, flags)
            prefs.edit().putString("statuses_tree_uri", treeUri.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getStatusesFolder(): DocumentFile? {
        val raw = prefs.getString("statuses_tree_uri", null) ?: return null
        return try {
            DocumentFile.fromTreeUri(activity, Uri.parse(raw))
        } catch (e: Exception) {
            prefs.edit().remove("statuses_tree_uri").apply()
            null
        }
    }

    fun hasStatusesFolderAccess(): Boolean = getStatusesFolder() != null

    fun clearSavedAccess() {
        prefs.edit().remove("statuses_tree_uri").apply()
    }
}
