package com.maha.zeedonutz.Model

data class FeedbackModel(
    val feedbackId: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Float = 0f,
    val comment: String = "",
    var adminReply: String = "", // ✅ NEW: Stores the Admin's response
    val orderId: String = "", // ✅ Added so Order History can link feedback to a specific order!
    val timestamp: Long = System.currentTimeMillis()
)
