package com.maha.zeedonutz.util

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.maha.zeedonutz.Model.NotificationModel
import com.maha.zeedonutz.Model.OrderModel
import com.maha.zeedonutz.databinding.ActivityAdminOrderDetailsBinding
import com.maha.zeedonutz.repository.OrderRepository
import com.maha.zeedonutz.repository.UserRepository

class AdminOrderDetailsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdminOrderDetailsBinding
    private val orderRepo = OrderRepository()
    private val userRepo = UserRepository()
    private val db = FirebaseFirestore.getInstance()

    private var customerPhone = ""
    private var customerEmail = ""
    private var currentOrderUserId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminOrderDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val orderId = intent.getStringExtra("ORDER_ID") ?: return

        setupDropdown()
        fetchOrderDetails(orderId)

        binding.btnBack.setOnClickListener { finish() }

        binding.btnCallCustomer.setOnClickListener {
            if (customerPhone.isNotEmpty()) {
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$customerPhone"))
                startActivity(intent)
            } else {
                Toast.makeText(this, "No phone number found", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnEmailCustomer.setOnClickListener {
            if (customerEmail.isNotEmpty()) {
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$customerEmail"))
                startActivity(intent)
            } else {
                Toast.makeText(this, "No email found", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnUpdateStatus.setOnClickListener {
            val newStatus = binding.dropdownStatus.text.toString()
            orderRepo.updateOrderStatus(orderId, newStatus) { isSuccess, _ ->
                if (isSuccess) {
                    Toast.makeText(this, "Status updated to $newStatus!", Toast.LENGTH_SHORT).show()
                    binding.tvCurrentStatus.text = "Status: $newStatus"

                    if (currentOrderUserId.isNotEmpty()) {
                        val notifId = db.collection("Notifications").document().id
                        val notif = NotificationModel(
                            notificationId = notifId,
                            userId = currentOrderUserId,
                            title = "Order Update 📦",
                            message = "Your order #${orderId.take(6).uppercase()} is now $newStatus!",
                            isRead = false
                        )
                        db.collection("Notifications").document(notifId).set(notif)
                    }
                } else {
                    Toast.makeText(this, "Failed to update status", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun setupDropdown() {
        val statuses = arrayOf("Pending", "Preparing", "Out for Delivery", "Delivered", "Cancelled")
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, statuses)
        binding.dropdownStatus.setAdapter(adapter)
    }

    private fun fetchOrderDetails(orderId: String) {
        db.collection("Orders").document(orderId).get().addOnSuccessListener { doc ->
            val order = documentToOrderModel(doc)
            if (order != null) {
                currentOrderUserId = order.userId

                binding.tvOrderId.text = "Order ID: ${order.orderId}"
                binding.tvCurrentStatus.text = "Status: ${order.status}"
                binding.tvCustomerName.text = "Name: ${order.customerName}"
                binding.tvDeliveryAddress.text = "Address: ${order.deliveryAddress}"
                binding.tvTotalBill.text = "Total Bill: Rs. ${order.totalAmount}"
                binding.dropdownStatus.setText(order.status, false)

                // ✅ Display items with full customization
                val itemsText = StringBuilder()
                for (item in order.items) {
                    itemsText.append("• ${item.quantity}x ${item.name} - Rs. ${item.totalPrice}\n")

                    if (item.selectedVariation.isNotEmpty()) {
                        itemsText.append("  ⤷ Variation: ${item.selectedVariation}\n")
                    }

                    if (item.selectedAddOns.isNotEmpty()) {
                        itemsText.append("  ⤷ Toppings: ${item.selectedAddOns.joinToString(", ")}\n")
                    }
                }
                binding.tvOrderItemsList.text = itemsText.toString().trim()

                // Fetch customer contact info
                userRepo.getUserProfile(order.userId) { isSuccess, data ->
                    if (isSuccess && data != null) {
                        customerPhone = data["phone"]?.toString() ?: ""
                        customerEmail = data["email"]?.toString() ?: ""
                    }
                }
            }
        }
    }

    private fun documentToOrderModel(doc: com.google.firebase.firestore.DocumentSnapshot): OrderModel? {
        return try { doc.toObject(OrderModel::class.java) } catch (e: Exception) { null }
    }
}