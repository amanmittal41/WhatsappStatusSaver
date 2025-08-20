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
import com.statussaver.R
import com.statussaver.adapters.StatusAdapter
import com.statussaver.models.StatusItem
import com.statussaver.utils.FileUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SavedFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var tvEmpty: TextView
    private lateinit var statusAdapter: StatusAdapter

    private val savedList = mutableListOf<StatusItem>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_saved, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        setupRecyclerView()
        loadSavedStatuses()
    }

    private fun initViews(view: View) {
        recyclerView = view.findViewById(R.id.rv_saved)
        swipeRefresh = view.findViewById(R.id.swipe_refresh)
        tvEmpty = view.findViewById(R.id.tv_empty)

        swipeRefresh.setOnRefreshListener {
            refreshStatuses()
        }
    }

    private fun setupRecyclerView() {
        statusAdapter = StatusAdapter(
            context = requireContext(),
            statusList = savedList,
            isSelectionMode = false
        )

        recyclerView.apply {
            layoutManager = GridLayoutManager(context, 2)
            adapter = statusAdapter
        }
    }

    private fun loadSavedStatuses() {
        swipeRefresh.isRefreshing = true

        lifecycleScope.launch {
            try {
                val statuses = withContext(Dispatchers.IO) {
                    FileUtils.getSavedStatusFiles()
                }

                savedList.clear()
                savedList.addAll(statuses)
                statusAdapter.updateData(savedList)

                updateEmptyState()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun updateEmptyState() {
        if (savedList.isEmpty()) {
            recyclerView.visibility = View.GONE
            tvEmpty.visibility = View.VISIBLE
            tvEmpty.text = "💾 No saved statuses\n\nSave some statuses from the Images or Videos tab to see them here.\n\nSaved files will appear in your gallery under 'StatusSaver' folder."
        } else {
            recyclerView.visibility = View.VISIBLE
            tvEmpty.visibility = View.GONE
        }
    }

    fun refreshStatuses() {
        loadSavedStatuses()
    }
}