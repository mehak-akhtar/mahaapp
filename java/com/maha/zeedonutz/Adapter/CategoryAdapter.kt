package com.maha.zeedonutz.Adapter



import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.maha.zeedonutz.Model.CategoryModel
import com.maha.zeedonutz.databinding.ItemCategoryBinding
import com.bumptech.glide.Glide


class CategoryAdapter(
    private val categoryList: List<CategoryModel>,
    private val onItemClick: (CategoryModel) -> Unit
) : RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder>() {

    inner class CategoryViewHolder(val binding: ItemCategoryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val binding = ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CategoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        val category = categoryList[position]
        holder.binding.tvCategoryName.text = category.name

        // ✅ Load real image using Glide!
        if (category.imageUrl.isNotEmpty()) {
            Glide.with(holder.itemView.context)
                .load(category.imageUrl)
                .placeholder(android.R.drawable.ic_menu_gallery) // Show default while loading
                .error(android.R.drawable.ic_menu_gallery) // Show default on error
                .centerCrop()
                .into(holder.binding.ivCategoryImage)
        } else {
            // ✅ Fallback for categories without an image (e.g. old ones)
            holder.binding.ivCategoryImage.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        holder.itemView.setOnClickListener {
            onItemClick(category)
        }
    }

    override fun getItemCount(): Int = categoryList.size
}