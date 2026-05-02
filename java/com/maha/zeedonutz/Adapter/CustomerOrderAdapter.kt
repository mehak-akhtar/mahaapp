package com.maha.zeedonutz.Adapter



import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.maha.zeedonutz.Model.OrderModel
import com.maha.zeedonutz.databinding.ItemCustomerOrderBinding


class CustomerOrderAdapter(
    private val orderList: List<OrderModel>,
    private val onFeedbackClick: (OrderModel) -> Unit
) : RecyclerView.Adapter<CustomerOrderAdapter.OrderViewHolder>() {

    inner class OrderViewHolder(val binding: ItemCustomerOrderBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val binding = ItemCustomerOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return OrderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val order = orderList[position]

        holder.binding.tvOrderId.text = "Order ID: ${order.orderId.take(8).uppercase()}"
        holder.binding.tvOrderTotal.text = "Rs. ${order.totalAmount}"
        holder.binding.tvOrderStatus.text = "Status: ${order.status}"

        // If the order is delivered, show the feedback button!
        if (order.status.equals("Delivered", ignoreCase = true)) {
            holder.binding.btnFeedback.visibility = View.VISIBLE
            holder.binding.btnFeedback.setOnClickListener {
                onFeedbackClick(order)
            }
        } else {
            holder.binding.btnFeedback.visibility = View.GONE
        }
    }

    override fun getItemCount(): Int = orderList.size
}