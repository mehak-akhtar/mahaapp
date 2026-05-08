package com.maha.zeedonutz.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.maha.zeedonutz.Model.CartModel
import com.maha.zeedonutz.Model.OrderModel

class OrderRepository {
    private val db = FirebaseFirestore.getInstance()

    fun placeOrder(order: OrderModel, cartItems: List<CartModel>, onResult: (Boolean, String?) -> Unit) {
        val orderRef = db.collection("Orders").document()
        val newOrder = order.copy(orderId = orderRef.id, items = cartItems)

        orderRef.set(newOrder)
            .addOnSuccessListener {
                clearUserCart(order.userId, cartItems)
                onResult(true, orderRef.id)
            }
            .addOnFailureListener { e ->
                onResult(false, e.message)
            }
    }

    private fun clearUserCart(userId: String, cartItems: List<CartModel>) {
        val cartRef = db.collection("Users").document(userId).collection("Cart")
        for (item in cartItems) {
            cartRef.document(item.productId).delete()
        }
    }

    fun getAllOrders(onResult: (Boolean, List<OrderModel>?, String?) -> Unit) {
        db.collection("Orders")
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { result ->
                val orderList = mutableListOf<OrderModel>()
                for (document in result) {
                    val order = document.toObject(OrderModel::class.java)
                    orderList.add(order)
                }
                onResult(true, orderList, null)
            }
            .addOnFailureListener { e ->
                onResult(false, null, e.message)
            }
    }

    fun updateOrderStatus(orderId: String, newStatus: String, onResult: (Boolean, String?) -> Unit) {
        db.collection("Orders").document(orderId)
            .update("status", newStatus)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }

    fun getCustomerOrders(userId: String, onResult: (Boolean, List<OrderModel>?, String?) -> Unit) {
        db.collection("Orders")
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { result ->
                val orderList = mutableListOf<OrderModel>()
                for (document in result) {
                    orderList.add(document.toObject(OrderModel::class.java))
                }
                orderList.sortByDescending { it.timestamp }
                onResult(true, orderList, null)
            }
            .addOnFailureListener { e ->
                onResult(false, null, e.message)
            }
    }

    // 🔴 100% FIXED: Marks the order so the user cannot review it twice!
    fun markOrderAsReviewed(orderId: String, onResult: (Boolean, String?) -> Unit) {
        db.collection("Orders").document(orderId)
            .update("isReviewed", true)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }
}