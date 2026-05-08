package com.maha.zeedonutz.Adapter

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.maha.zeedonutz.Model.ProductModel
import com.maha.zeedonutz.R
import com.maha.zeedonutz.databinding.ItemRecommendationBinding

class RecommendationAdapter(
    private val productList: List<ProductModel>,
    private val onItemClick: (ProductModel) -> Unit
) : RecyclerView.Adapter<RecommendationAdapter.RecommendationViewHolder>() {

    inner class RecommendationViewHolder(val binding: ItemRecommendationBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecommendationViewHolder {
        val binding = ItemRecommendationBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RecommendationViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RecommendationViewHolder, position: Int) {
        val product = productList[position]

        holder.binding.tvProductName.text = product.name
        holder.binding.tvNewPrice.text = "Rs. ${product.price.toInt()}"

        // Image
        Glide.with(holder.itemView.context)
            .load(product.imageUrl)
            .placeholder(R.color.brand_card_bg)
            .centerCrop()
            .into(holder.binding.ivProductImage)

        // Discount logic
        if (product.originalPrice > product.price) {

            holder.binding.tvOldPrice.visibility = android.view.View.VISIBLE
            holder.binding.tvOldPrice.text = "Rs. ${product.originalPrice.toInt()}"

            holder.binding.tvOldPrice.paintFlags =
                holder.binding.tvOldPrice.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG

            val discountPercent =
                ((product.originalPrice - product.price) / product.originalPrice * 100).toInt()

            holder.binding.tvDiscountBadge.visibility = android.view.View.VISIBLE
            holder.binding.tvDiscountBadge.text = "$discountPercent% OFF"

        } else {
            holder.binding.tvOldPrice.visibility = android.view.View.GONE
            holder.binding.tvDiscountBadge.visibility = android.view.View.GONE
        }

        holder.itemView.setOnClickListener {
            onItemClick(product)
        }
    }

    override fun getItemCount(): Int = productList.size
}