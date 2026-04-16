package com.photobackup.github.ui

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.photobackup.github.R
import com.photobackup.github.databinding.ItemGalleryBinding

class GalleryAdapter(
    private val onItemClick: (GalleryItem) -> Unit,
    private val onSelectionChanged: (Int) -> Unit
) : ListAdapter<GalleryItem, GalleryAdapter.ViewHolder>(DiffCallback()) {

    private var isSelectionMode = false
    private val selectedItems = mutableSetOf<String>()

    fun setSelectionMode(enabled: Boolean) {
        isSelectionMode = enabled
        if (!enabled) selectedItems.clear()
        notifyDataSetChanged()
    }

    fun getSelectedItems(): List<GalleryItem> {
        return currentList.filter { selectedItems.contains(it.path) }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemGalleryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        holder.bind(item, isSelectionMode, selectedItems.contains(item.path))
        
        holder.itemView.setOnClickListener {
            if (isSelectionMode) {
                toggleSelection(item)
            } else {
                if (item.isFolder) {
                    onItemClick(item)
                } else {
                    val intent = Intent(holder.itemView.context, ImageViewerActivity::class.java).apply {
                        putExtra("IMAGE_URL", item.downloadUrl)
                        putExtra("FILE_NAME", item.name)
                    }
                    holder.itemView.context.startActivity(intent)
                }
            }
        }

        holder.itemView.setOnLongClickListener {
            if (!isSelectionMode) {
                setSelectionMode(true)
                toggleSelection(item)
                true
            } else false
        }
    }

    private fun toggleSelection(item: GalleryItem) {
        if (selectedItems.contains(item.path)) {
            selectedItems.remove(item.path)
        } else {
            selectedItems.add(item.path)
        }
        notifyDataSetChanged()
        onSelectionChanged(selectedItems.size)
    }

    class ViewHolder(private val binding: ItemGalleryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: GalleryItem, isSelectionMode: Boolean, isSelected: Boolean) {
            binding.tvName.text = item.name
            binding.tvAlbum.text = if (item.isFolder) "Folder" else "Image"
            
            binding.checkbox.visibility = if (isSelectionMode) View.VISIBLE else View.GONE
            binding.checkbox.isChecked = isSelected
            binding.overlay.visibility = if (isSelected) View.VISIBLE else View.GONE

            if (item.isFolder) {
                binding.ivPhoto.setImageResource(android.R.drawable.ic_menu_agenda)
                binding.ivPhoto.setPadding(32, 32, 32, 32)
            } else {
                binding.ivPhoto.setPadding(0, 0, 0, 0)
                Glide.with(binding.ivPhoto.context)
                    .load(item.downloadUrl)
                    .centerCrop()
                    .transition(DrawableTransitionOptions.withCrossFade())
                    .placeholder(android.R.drawable.progress_indeterminate_horizontal)
                    .into(binding.ivPhoto)
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<GalleryItem>() {
        override fun areItemsTheSame(oldItem: GalleryItem, newItem: GalleryItem) = oldItem.path == newItem.path
        override fun areContentsTheSame(oldItem: GalleryItem, newItem: GalleryItem) = oldItem == newItem
    }
}
