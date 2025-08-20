package com.statussaver

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.statussaver.fragments.ImagesFragment
import com.statussaver.fragments.SavedFragment
import com.statussaver.fragments.VideosFragment
import com.statussaver.utils.Constants
import com.statussaver.utils.PermissionHelper

class MainActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var tabLayout: TabLayout
    private lateinit var fab: FloatingActionButton
    lateinit var permissionHelper: PermissionHelper

    private val fragments = listOf(
        ImagesFragment(),
        VideosFragment(),
        SavedFragment()
    )

    private val tabTitles = listOf("Images", "Videos", "Saved")

    // ---- SAF result launcher (replaces onActivityResult) ---------------------------------------
    private val openTreeLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == RESULT_OK) {
            val uri = res.data?.data
            if (uri != null) {
                permissionHelper.saveStatusesUriFromPicker(uri)
                Toast.makeText(this, "✅ .Statuses access granted!", Toast.LENGTH_LONG).show()
                refreshCurrentFragment()
            } else {
                Toast.makeText(this, "❌ No folder selected", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(this, "❌ Folder access canceled", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main_full)

        initViews()
        setupViewPager()
        setupPermissions()
        setupFAB()
    }

    private fun initViews() {
        viewPager = findViewById(R.id.view_pager)
        tabLayout = findViewById(R.id.tab_layout)
        fab = findViewById(R.id.fab)
        permissionHelper = PermissionHelper(this)

        setSupportActionBar(findViewById(R.id.toolbar))
        supportActionBar?.title = "WhatsApp Status Saver"
    }

    private fun setupViewPager() {
        val adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount(): Int = fragments.size
            override fun createFragment(position: Int): Fragment = fragments[position]
        }
        viewPager.adapter = adapter

        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = tabTitles[position]
        }.attach()

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                if (position == 2) fab.hide() else fab.show()
            }
        })
    }

    private fun setupPermissions() {
        if (!permissionHelper.checkStoragePermission()) {
            showPermissionExplanation()
        } else if (!permissionHelper.hasStatusesFolderAccess()) {
            showFolderAccessExplanation()
        } else {
            Toast.makeText(this, "✅ All permissions granted", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showPermissionExplanation() {
        AlertDialog.Builder(this)
            .setTitle("Media Permissions Required")
            .setMessage(
                """
                This app needs media permissions to:
                • View WhatsApp status files
                • Save them to your gallery
                
                ✅ Play Store compliant - no excessive permissions
                """.trimIndent()
            )
            .setPositiveButton("Grant Permissions") { _, _ ->
                permissionHelper.requestStoragePermission()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
                Toast.makeText(this, "Media permissions are required", Toast.LENGTH_LONG).show()
            }
            .show()
    }

    private fun showFolderAccessExplanation() {
        AlertDialog.Builder(this)
            .setTitle("Grant WhatsApp Status Folder Access")
            .setMessage(
                """
            📂 To view WhatsApp statuses, please grant folder access.

            1. Tap 'Grant Access' below
            2. The picker should open inside WhatsApp's Media folder
            3. Navigate into ➝ WhatsApp ➝ Media ➝ .Statuses
            4. Tap 'Use this folder'

            🔒 Note: On Android 11+, the correct path is usually:
            Android/media/com.whatsapp/WhatsApp/Media/.Statuses
            """.trimIndent()
            )
            .setPositiveButton("Grant Access") { _, _ ->
                try {
                    val intent = permissionHelper.buildOpenStatusesTreeIntent()
                    openTreeLauncher.launch(intent)
                } catch (e: Exception) {
                    e.printStackTrace()
                    android.widget.Toast.makeText(
                        this,
                        "Error opening folder picker. Please try again.",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            }
            .setNegativeButton("Cancel") { dialog, _ -> dialog.dismiss() }
            .show()
    }


    private fun setupFAB() {
        fab.setOnClickListener {
            val currentFragment = fragments[viewPager.currentItem]
            when (currentFragment) {
                is ImagesFragment -> currentFragment.saveSelectedStatuses()
                is VideosFragment -> currentFragment.saveSelectedStatuses()
                else -> Toast.makeText(
                    this,
                    "Switch to Images or Videos tab to save",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_refresh -> { refreshCurrentFragment(); true }
            R.id.action_select_all -> { selectAllInCurrentFragment(); true }
            R.id.action_folder_access -> {
                val intent = permissionHelper.buildOpenStatusesTreeIntent()
                openTreeLauncher.launch(intent)
                true
            }
            R.id.action_settings -> { showAppInfo(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showAppInfo() {
        val androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        val folderAccess =
            if (permissionHelper.hasStatusesFolderAccess()) "✅ Granted" else "❌ Not granted"

        val message = """
            WhatsApp Status Saver
            Version: 1.0
            
            Device Info:
            $androidVersion
            
            Permissions:
            • Media Access: ${if (permissionHelper.checkStoragePermission()) "✅ Granted" else "❌ Denied"}
            • Folder Access: $folderAccess
        """.trimIndent()

        AlertDialog.Builder(this)
            .setTitle("App Information")
            .setMessage(message)
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun refreshCurrentFragment() {
        when (val f = fragments[viewPager.currentItem]) {
            is ImagesFragment -> f.refreshStatuses()
            is VideosFragment -> f.refreshStatuses()
            is SavedFragment -> f.refreshStatuses()
        }
    }

    private fun selectAllInCurrentFragment() {
        when (val f = fragments[viewPager.currentItem]) {
            is ImagesFragment -> f.selectAllStatuses()
            is VideosFragment -> f.selectAllStatuses()
            else -> Toast.makeText(this, "Selection not available on this tab", Toast.LENGTH_SHORT).show()
        }
    }

    // Keep this only for old code paths; new picker uses the launcher above.
    @Deprecated("Replaced by Activity Result API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        // No-op
    }
}
