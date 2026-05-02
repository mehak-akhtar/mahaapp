package com.maha.zeedonutz.Adapter

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.maha.zeedonutz.Model.OrderModel
import com.maha.zeedonutz.databinding.ItemAdminOrderBinding

class AdminOrderAdapter(
    private val orderList: List<OrderModel>,
    private val onOrderClick: (OrderModel) -> Unit
) : RecyclerView.Adapter<AdminOrderAdapter.OrderViewHolder>() {

    inner class OrderViewHolder(val binding: ItemAdminOrderBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val binding = ItemAdminOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return OrderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val order = orderList[position]

        // Truncate Order ID for cleaner UI
        holder.binding.tvOrderId.text = "Order ID: ${order.orderId.take(8).uppercase()}"
        holder.binding.tvOrderTotal.text = "Rs. ${order.totalAmount}"
        holder.binding.tvCustomerAddress.text = "Deliver to: ${order.deliveryAddress}"
        holder.binding.tvItemCount.text = "Total Items: ${order.items.size}"

        holder.binding.btnUpdateStatus.text = "Status: ${order.status}"

        // ✅ Professional Color-Coding for the Status!
        val statusColor = when (order.status.lowercase()) {
            "pending" -> Color.parseColor("#E65100") // Orange
            "preparing", "out for delivery" -> Color.parseColor("#1E88E5") // Blue
            "delivered" -> Color.parseColor("#2E7D32") // Green
            "cancelled" -> Color.parseColor("#D32F2F") // Red
            else -> Color.parseColor("#757575") // Grey
        }

        // Change the text color of the status button
        holder.binding.btnUpdateStatus.setTextColor(statusColor)

        // Make the whole card clickable so it opens the Details Screen!
        holder.binding.root.setOnClickListener {
            onOrderClick(order)
        }

        // Also keep the button clickable just in case they tap that specifically
        holder.binding.btnUpdateStatus.setOnClickListener {
            onOrderClick(order)
        }
    }

    override fun getItemCount(): Int = orderList.size
}