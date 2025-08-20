package com.statussaver.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.statussaver.MainActivity
import com.statussaver.R
import com.statussaver.adapters.StatusAdapter
import com.statussaver.models.StatusItem
import com.statussaver.utils.FileUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ImagesFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var tvEmpty: TextView
    private lateinit var statusAdapter: StatusAdapter

    private val imageList = mutableListOf<StatusItem>()
    private var isSelectionMode = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_images, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        setupRecyclerView()
        loadStatuses()
    }

    private fun initViews(view: View) {
        recyclerView = view.findViewById(R.id.rv_images)
        swipeRefresh = view.findViewById(R.id.swipe_refresh)
        tvEmpty = view.findViewById(R.id.tv_empty)

        swipeRefresh.setOnRefreshListener {
            refreshStatuses()
        }
    }

    private fun setupRecyclerView() {
        statusAdapter = StatusAdapter(
            context = requireContext(),
            statusList = imageList,
            isSelectionMode = isSelectionMode,
            onSelectionChanged = { count ->
                activity?.title = if (count > 0) "$count selected" else "WhatsApp Status Saver"
            },
            onLongClick = { position ->
                toggleSelectionMode()
            }
        )

        recyclerView.apply {
            layoutManager = GridLayoutManager(context, 2)
            adapter = statusAdapter
        }
    }

    private fun loadStatuses() {
        swipeRefresh.isRefreshing = true

        lifecycleScope.launch {
            try {
                val statuses = withContext(Dispatchers.IO) {
                    val mainActivity = activity as? MainActivity
                    val permissionHelper = mainActivity?.permissionHelper

                    if (permissionHelper?.hasStatusesFolderAccess() == true) {
                        FileUtils.getWhatsAppStatusFilesViaSAF(requireContext(), permissionHelper)
                            .filter { it.isImage }
                    } else {
                        emptyList<StatusItem>()
                    }


                }

                imageList.clear()
                imageList.addAll(statuses)
                statusAdapter.updateData(imageList)

                updateEmptyState(statuses.size)
            } catch (e: Exception) {
                e.printStackTrace()
                updateEmptyState(0)
            } finally {
                swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun updateEmptyState(totalFound: Int) {
        if (imageList.isEmpty()) {
            recyclerView.visibility = View.GONE
            tvEmpty.visibility = View.VISIBLE

            val mainActivity = activity as? MainActivity
            val hasFileAccess = mainActivity?.permissionHelper?.hasStatusesFolderAccess() ?: false

            tvEmpty.text = if (!hasFileAccess) {
                "🔒 Folder access required\n\nTap the menu (⋮) and select 'Grant Folder Access' to view WhatsApp statuses."
            } else {
                "📱 No image statuses found\n\nMake sure you have:\n• Viewed some image statuses in WhatsApp\n• Statuses are less than 24 hours old\n\nPull down to refresh"
            }
        } else {
            recyclerView.visibility = View.VISIBLE
            tvEmpty.visibility = View.GONE
        }
    }

    private fun toggleSelectionMode() {
        isSelectionMode = !isSelectionMode
        setupRecyclerView()
        statusAdapter.clearSelection()

        activity?.title = if (isSelectionMode) "Select items" else "WhatsApp Status Saver"
    }

    fun refreshStatuses() {
        loadStatuses()
    }

    fun saveSelectedStatuses() {
        if (!isSelectionMode) {
            android.widget.Toast.makeText(
                context,
                "Long press on items to select them for saving",
                android.widget.Toast.LENGTH_LONG
            ).show()
            return
        }

        val selectedItems = statusAdapter.getSelectedItems()
        if (selectedItems.isEmpty()) {
            android.widget.Toast.makeText(
                context,
                "Please select some statuses to save",
                android.widget.Toast.LENGTH_SHORT
            ).show()
            return
        }

        lifecycleScope.launch {
            val successCount = FileUtils.saveBatchStatuses(requireContext(), selectedItems)

            if (successCount > 0) {
                toggleSelectionMode() // Exit selection mode
            }
        }
    }

    fun selectAllStatuses() {
        if (isSelectionMode) {
            statusAdapter.selectAll()
        } else {
            toggleSelectionMode()
            statusAdapter.selectAll()
        }
    }
}