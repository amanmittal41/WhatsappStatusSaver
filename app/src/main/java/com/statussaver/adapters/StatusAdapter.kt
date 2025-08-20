package com.statussaver.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.statussaver.R
import com.statussaver.models.StatusItem
import java.text.SimpleDateFormat
import java.util.*

class StatusAdapter(
    private val context: Context,
    private val statusList: MutableList<StatusItem>,
    private val isSelectionMode: Boolean = false,
    private val onSelectionChanged: ((Int) -> Unit)? = null,
    private val onLongClick: ((Int) -> Unit)? = null
) : RecyclerView.Adapter<StatusAdapter.StatusViewHolder>() {

    private val dateFormat = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())

    class StatusViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageView: ImageView = itemView.findViewById(R.id.iv_status)
        val playIcon: ImageView = itemView.findViewById(R.id.iv_play_icon)
        val checkBox: CheckBox = itemView.findViewById(R.id.cb_select)
        val tvFileName: TextView = itemView.findViewById(R.id.tv_file_name)
        val tvFileSize: TextView = itemView.findViewById(R.id.tv_file_size)
        val tvDate: TextView = itemView.findViewById(R.id.tv_date)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StatusViewHolder {
        val view = LayoutInflater.from(context).inflate(R.layout.item_status, parent, false)
        return StatusViewHolder(view)
    }

    override fun onBindViewHolder(holder: StatusViewHolder, position: Int) {
        val statusItem = statusList[position]

        // For now, show placeholder (we'll add Glide later)
        holder.imageView.setImageResource(R.drawable.ic_image_placeholder)

        // Show play icon for videos
        holder.playIcon.visibility = if (statusItem.isVideo) View.VISIBLE else View.GONE

        // Selection mode
        holder.checkBox.visibility = if (isSelectionMode) View.VISIBLE else View.GONE
        holder.checkBox.isChecked = statusItem.isSelected
        holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
            statusItem.isSelected = isChecked
            onSelectionChanged?.invoke(getSelectedCount())
        }

        // File info
        holder.tvFileName.text = statusItem.fileName
        holder.tvFileSize.text = statusItem.formattedSize
        holder.tvDate.text = dateFormat.format(Date(statusItem.dateModified))

        // Click listeners
        holder.itemView.setOnClickListener {
            if (isSelectionMode) {
                // Toggle selection
                holder.checkBox.isChecked = !holder.checkBox.isChecked
            } else {
                // Open full screen view (will implement later)
                android.widget.Toast.makeText(
                    context,
                    "Opening ${statusItem.fileName}",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }

        holder.itemView.setOnLongClickListener {
            if (!isSelectionMode) {
                onLongClick?.invoke(position)
            }
            true
        }

        // Visual feedback for selection
        holder.itemView.alpha = if (isSelectionMode && statusItem.isSelected) 0.7f else 1.0f
    }

    override fun getItemCount(): Int = statusList.size

    fun getSelectedItems(): List<StatusItem> {
        return statusList.filter { it.isSelected }
    }

    fun getSelectedCount(): Int {
        return statusList.count { it.isSelected }
    }

    fun clearSelection() {
        statusList.forEach { it.isSelected = false }
        notifyDataSetChanged()
    }

    fun selectAll() {
        statusList.forEach { it.isSelected = true }
        notifyDataSetChanged()
        onSelectionChanged?.invoke(getSelectedCount())
    }

    fun updateData(newList: List<StatusItem>) {
        statusList.clear()
        statusList.addAll(newList)
        notifyDataSetChanged()
    }
}