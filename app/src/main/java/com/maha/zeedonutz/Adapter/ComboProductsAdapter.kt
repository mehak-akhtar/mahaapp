package com.maha.zeedonutz.Adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.maha.zeedonutz.Model.ProductModel
import com.maha.zeedonutz.databinding.ItemComboProductBinding

class ComboProductsAdapter(private val products: List<ProductModel>) :
    RecyclerView.Adapter<ComboProductsAdapter.ViewHolder>() {

    inner class ViewHolder(private val binding: ItemComboProductBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(product: ProductModel) {
            binding.tvProductName.text = product.name
            binding.tvProductPrice.text = "₹${product.price}"
            Glide.with(binding.root.context).load(product.imageUrl).into(binding.ivProductImage)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemComboProductBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(products[position])
    }

    override fun getItemCount() = products.size
}