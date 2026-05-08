package com.maha.zeedonutz.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.maha.zeedonutz.Model.CartModel
import com.maha.zeedonutz.databinding.ItemCartBinding

class CartAdapter(
    private val cartList: List<CartModel>,
    private val onIncreaseClick: (CartModel) -> Unit,
    private val onDecreaseClick: (CartModel) -> Unit
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    inner class CartViewHolder(val binding: ItemCartBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val binding = ItemCartBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CartViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        val item = cartList[position]
        holder.binding.tvCartItemName.text = item.name
        holder.binding.tvCartItemPrice.text = "Rs. ${item.totalPrice}"
        holder.binding.tvQuantity.text = item.quantity.toString()

        // Display variation (Base + Glaze)
        if (item.selectedVariation.isNotEmpty()) {
            holder.binding.tvCartItemVariation.text = item.selectedVariation
            holder.binding.tvCartItemVariation.visibility = View.VISIBLE
        } else {
            holder.binding.tvCartItemVariation.visibility = View.GONE
        }

        // Display add-ons (Toppings)
        if (item.selectedAddOns.isNotEmpty()) {
            val toppingsText = "Toppings: ${item.selectedAddOns.joinToString(", ")}"
            holder.binding.tvCartItemAddOns.text = toppingsText
            holder.binding.tvCartItemAddOns.visibility = View.VISIBLE
        } else {
            holder.binding.tvCartItemAddOns.visibility = View.GONE
        }

        // Load image
        if (item.imageUrl.isNotEmpty()) {
            Glide.with(holder.itemView.context).load(item.imageUrl).into(holder.binding.ivCartItemImage)
        }

        holder.binding.btnPlus.setOnClickListener {
            onIncreaseClick(item)
        }

        holder.binding.btnMinus.setOnClickListener {
            onDecreaseClick(item)
        }
    }

    override fun getItemCount(): Int = cartList.size
}