package com.maha.zeedonutz.Adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.maha.zeedonutz.Model.CategoryModel
import com.maha.zeedonutz.databinding.ItemAdminCategoryBinding

class AdminCategoryAdapter(
    private var categoryList: List<CategoryModel>,
    private val onEditClick: (CategoryModel) -> Unit,   // NEW
    private val onDeleteClick: (CategoryModel) -> Unit
) : RecyclerView.Adapter<AdminCategoryAdapter.CategoryViewHolder>() {

    inner class CategoryViewHolder(val binding: ItemAdminCategoryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val binding = ItemAdminCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CategoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        val category = categoryList[position]
        holder.binding.tvCategoryName.text = category.name

        // Load image using Glide
        if (category.imageUrl.isNotEmpty()) {
            Glide.with(holder.itemView.context)
                .load(category.imageUrl)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_gallery)
                .centerCrop()
                .into(holder.binding.ivAdminCategoryImage)
        } else {
            holder.binding.ivAdminCategoryImage.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        holder.binding.btnEdit.setOnClickListener { onEditClick(category) }
        holder.binding.btnDelete.setOnClickListener { onDeleteClick(category) }
    }

    override fun getItemCount() = categoryList.size

    // Helper to update list dynamically
    fun updateList(newList: List<CategoryModel>) {
        categoryList = newList
        notifyDataSetChanged()
    }
}