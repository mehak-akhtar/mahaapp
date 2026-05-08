package com.maha.zeedonutz.Adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.maha.zeedonutz.Model.ProductModel
import com.maha.zeedonutz.databinding.ItemAdminInventoryBinding

class AdminInventoryAdapter(
    private var productList: List<ProductModel>,
    private val onStatusChange: (ProductModel, Boolean) -> Unit,
    private val onEditClick: (ProductModel) -> Unit,    // ✅ NEW
    private val onDeleteClick: (ProductModel) -> Unit
) : RecyclerView.Adapter<AdminInventoryAdapter.InventoryViewHolder>() {

    inner class InventoryViewHolder(val binding: ItemAdminInventoryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): InventoryViewHolder {
        val binding = ItemAdminInventoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return InventoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: InventoryViewHolder, position: Int) {
        val product = productList[position]

        holder.binding.tvProductName.text = product.name
        holder.binding.tvProductPrice.text = "Rs. ${product.price}"

        if (product.imageUrl.isNotEmpty()) {
            Glide.with(holder.itemView.context).load(product.imageUrl).into(holder.binding.ivProductImage)
        }

        // Temporarily detach listener to avoid loops
        holder.binding.switchAvailability.setOnCheckedChangeListener(null)
        holder.binding.switchAvailability.isChecked = product.isAvailable
        holder.binding.switchAvailability.text = if (product.isAvailable) "In Stock" else "Out of Stock"

        // Reattach listener
        holder.binding.switchAvailability.setOnCheckedChangeListener { _, isChecked ->
            holder.binding.switchAvailability.text = if (isChecked) "In Stock" else "Out of Stock"
            product.isAvailable = isChecked   // update local model
            onStatusChange(product, isChecked)
        }

        // ✅ Edit button click
        holder.binding.btnEdit.setOnClickListener {
            onEditClick(product)
        }

        holder.binding.btnDelete.setOnClickListener {
            onDeleteClick(product)
        }
    }

    override fun getItemCount(): Int = productList.size

    // Helper to refresh list
    fun updateList(newList: List<ProductModel>) {
        productList = newList
        notifyDataSetChanged()
    }
}