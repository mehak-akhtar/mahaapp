package com.maha.zeedonutz.Adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.maha.zeedonutz.Model.OrderModel
import com.maha.zeedonutz.databinding.ItemAdminOrderBinding
import java.text.SimpleDateFormat
import java.util.Locale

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

        holder.binding.tvOrderId.text = "Order ID: ${order.orderId.take(8).uppercase()}"
        holder.binding.tvOrderTotal.text = "Rs. ${order.totalAmount}"
        holder.binding.tvCustomerName.text = "Customer: ${order.customerName.ifEmpty { "Unknown Customer" }}"
        holder.binding.tvCustomerAddress.text = "Deliver to: ${order.deliveryAddress}"
        holder.binding.tvItemCount.text = "Total Items: ${order.items.size}"

        // ✅ Build item summary with variation for custom donuts
        val itemSummaries = order.items.map { item ->
            if (item.name == "Custom Donut" && item.selectedVariation.isNotEmpty()) {
                // Show only the first few words of variation to keep it brief
                val shortVariation = item.selectedVariation.take(30)
                "${item.quantity}x ${item.name} ($shortVariation)"
            } else {
                "${item.quantity}x ${item.name}"
            }
        }
        holder.binding.tvItemDetails.text = itemSummaries.joinToString(", ")

        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        holder.binding.tvDateTime.text = dateFormat.format(order.timestamp)

        holder.binding.btnUpdateStatus.text = "Status: ${order.status}"
        val statusColor = when (order.status.lowercase()) {
            "pending" -> Color.parseColor("#E65100")
            "preparing", "out for delivery" -> Color.parseColor("#1E88E5")
            "delivered" -> Color.parseColor("#2E7D32")
            "cancelled" -> Color.parseColor("#D32F2F")
            else -> Color.parseColor("#757575")
        }
        holder.binding.btnUpdateStatus.setTextColor(statusColor)

        holder.binding.root.setOnClickListener { onOrderClick(order) }
        holder.binding.btnUpdateStatus.setOnClickListener { onOrderClick(order) }
    }

    override fun getItemCount(): Int = orderList.size
}