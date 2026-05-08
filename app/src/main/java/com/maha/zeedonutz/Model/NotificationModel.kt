package com.maha.zeedonutz.Model

data class NotificationModel(
    val notificationId: String = "",
    val userId: String = "", // "all" for everyone, or specific user ID for order updates
    val title: String = "",
    val message: String = "",
    var isRead: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)
