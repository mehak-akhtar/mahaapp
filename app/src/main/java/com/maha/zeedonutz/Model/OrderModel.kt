package com.maha.zeedonutz.Model

data class OrderModel(
    val orderId: String = "",
    val userId: String = "",
    val customerName: String = "",
    val deliveryAddress: String = "",
    val totalAmount: Double = 0.0,
    val status: String = "Pending", // Statuses: Pending, Preparing, Out for Delivery, Delivered
    val items: List<CartModel> = emptyList(),
    val timestamp: Long = System.currentTimeMillis(),


    val customerPhone: String = "",   // Added
    val customerEmail: String = "",   // Added
    val instructions: String = "" ,   // <-- Added Instructions (This fixes the error!)


    // 🔴 IMPORTANT FIX
    var isReviewed: Boolean = false



)
