package com.maha.zeedonutz.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.maha.zeedonutz.Model.OrderModel
import com.maha.zeedonutz.databinding.ItemCustomerOrderBinding
import java.text.SimpleDateFormat
import java.util.Locale

class CustomerOrderAdapter(
    private val orderList: List<OrderModel>,
    private val onFeedbackClick: (OrderModel) -> Unit
) : RecyclerView.Adapter<CustomerOrderAdapter.OrderViewHolder>() {

    inner class OrderViewHolder(val binding: ItemCustomerOrderBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val binding = ItemCustomerOrderBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return OrderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val order = orderList[position]

        holder.binding.tvOrderId.text =
            "Order ID: ${order.orderId.take(8).uppercase()}"
        holder.binding.tvOrderTotal.text =
            "Rs. ${order.totalAmount}"
        holder.binding.tvOrderStatus.text =
            "Status: ${order.status}"

        val itemsText = if (order.items.isNotEmpty()) {
            order.items.joinToString("\n") {
                "${it.name} x${it.quantity} - Rs.${it.price}"
            }
        } else {
            "No items found"
        }

        holder.binding.tvOrderItems.text = itemsText
        holder.binding.tvAddress.text = "📍 ${order.deliveryAddress}"

        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        val dateTimeString = dateFormat.format(order.timestamp)
        holder.binding.tvDateTime.text = dateTimeString

        // 🔴 100% PROFESSIONAL LOGIC: Check status AND review state
        if (order.status.equals("Delivered", true) && order.isReviewed != true) {
            holder.binding.btnFeedback.visibility = View.VISIBLE
            holder.binding.btnFeedback.text = "⭐ Rate Order"
            holder.binding.btnFeedback.isEnabled = true

            holder.binding.btnFeedback.setOnClickListener {
                onFeedbackClick(order)
            }
        } else if (order.status.equals("Delivered", true)) {
            holder.binding.btnFeedback.visibility = View.VISIBLE
            holder.binding.btnFeedback.text = "Reviewed ⭐"
            holder.binding.btnFeedback.isEnabled = false
            holder.binding.btnFeedback.setOnClickListener(null)
        } else {
            holder.binding.btnFeedback.visibility = View.GONE
        }
    }

    override fun getItemCount(): Int = orderList.size
}