package com.maha.zeedonutz.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.maha.zeedonutz.Model.CartModel
import com.maha.zeedonutz.Model.ProductModel
import java.util.UUID

class CartRepository {
    private val db = FirebaseFirestore.getInstance()

    /**
     * Generate a stable key that represents the exact configuration.
     * Used to decide if two cart items are identical.
     */
    private fun getConfigKey(
        productId: String,
        variation: String,
        addOns: List<String>,
        instructions: String,
        isCombo: Boolean,
        comboIds: List<String> = emptyList()
    ): String {
        return buildString {
            append(productId)
            append("|var:").append(variation)
            append("|addons:").append(addOns.sorted().joinToString(","))
            append("|ins:").append(instructions)
            append("|combo:").append(isCombo)
            if (isCombo) {
                append("|comboIds:").append(comboIds.sorted().joinToString(","))
            }
        }
    }

    // 🔴 UPDATED: Accept unitPrice (actual price per piece)
    fun addOrUpdateProductToCart(
        userId: String,
        product: ProductModel,
        quantity: Int,
        unitPrice: Double,                    // actual price per unit (variation + addOns)
        selectedVariation: String = "",
        selectedAddOns: List<String> = emptyList(),
        instructions: String = "",
        finalTotalPrice: Double = 0.0,       // optional, computed as unitPrice * quantity if not provided
        onResult: (Boolean, String?) -> Unit
    ) {
        val calculatedPrice = if (finalTotalPrice > 0.0) finalTotalPrice else (unitPrice * quantity)
        val configKey = getConfigKey(
            productId = product.id,
            variation = selectedVariation,
            addOns = selectedAddOns,
            instructions = instructions,
            isCombo = false
        )

        db.collection("Users").document(userId).collection("Cart")
            .whereEqualTo("configKey", configKey)
            .get()
            .addOnSuccessListener { snapshot ->
                if (!snapshot.isEmpty) {
                    // Existing item – increase quantity
                    val existingDoc = snapshot.documents[0]
                    val existingQty = existingDoc.getLong("quantity") ?: 0
                    val newQty = existingQty + quantity
                    val newTotal = unitPrice * newQty

                    existingDoc.reference.update(
                        mapOf(
                            "quantity" to newQty,
                            "totalPrice" to newTotal,
                            "price" to unitPrice   // update unit price in case it changed
                        )
                    ).addOnSuccessListener {
                        onResult(true, null)
                    }.addOnFailureListener { e ->
                        onResult(false, e.message)
                    }
                } else {
                    // New item – generate unique cartItemId
                    val cartItemId = UUID.randomUUID().toString()
                    val cartItem = hashMapOf(
                        "cartItemId" to cartItemId,
                        "configKey" to configKey,
                        "productId" to product.id,
                        "name" to product.name,
                        "price" to unitPrice,               // store variation unit price
                        "imageUrl" to product.imageUrl,
                        "quantity" to quantity,
                        "totalPrice" to calculatedPrice,
                        "selectedVariation" to selectedVariation,
                        "selectedAddOns" to selectedAddOns,
                        "instructions" to instructions,
                        "isCombo" to false,
                        "comboProductIds" to emptyList<String>(),
                        "comboOriginalPrice" to 0.0
                    )
                    db.collection("Users").document(userId)
                        .collection("Cart").document(cartItemId)
                        .set(cartItem)
                        .addOnSuccessListener { onResult(true, null) }
                        .addOnFailureListener { e -> onResult(false, e.message) }
                }
            }
            .addOnFailureListener { e ->
                onResult(false, e.message)
            }
    }

    // 🔴 UPDATED: Combo items also store correct unit price
    fun addOrUpdateComboToCart(
        userId: String,
        comboItem: CartModel,   // comboItem.price should already be the per-unit combo price
        onResult: (Boolean, String?) -> Unit
    ) {
        val configKey = getConfigKey(
            productId = comboItem.productId,
            variation = comboItem.selectedVariation,
            addOns = comboItem.selectedAddOns,
            instructions = comboItem.instructions,
            isCombo = true,
            comboIds = comboItem.comboProductIds
        )

        db.collection("Users").document(userId).collection("Cart")
            .whereEqualTo("configKey", configKey)
            .get()
            .addOnSuccessListener { snapshot ->
                if (!snapshot.isEmpty) {
                    val existingDoc = snapshot.documents[0]
                    val existingQty = existingDoc.getLong("quantity") ?: 0
                    val newQty = existingQty + comboItem.quantity
                    val newTotal = comboItem.price * newQty
                    existingDoc.reference.update(
                        mapOf(
                            "quantity" to newQty,
                            "totalPrice" to newTotal,
                            "price" to comboItem.price
                        )
                    ).addOnSuccessListener {
                        onResult(true, null)
                    }.addOnFailureListener { e ->
                        onResult(false, e.message)
                    }
                } else {
                    val cartItemId = UUID.randomUUID().toString()
                    val newItem = comboItem.copy(cartItemId = cartItemId, configKey = configKey)
                    db.collection("Users").document(userId)
                        .collection("Cart").document(cartItemId)
                        .set(newItem)
                        .addOnSuccessListener { onResult(true, null) }
                        .addOnFailureListener { e -> onResult(false, e.message) }
                }
            }
            .addOnFailureListener { e ->
                onResult(false, e.message)
            }
    }

    // Fetch all cart items (document ID becomes cartItemId)
    fun getCartItems(userId: String, onResult: (Boolean, List<CartModel>?, String?) -> Unit) {
        db.collection("Users").document(userId).collection("Cart")
            .get()
            .addOnSuccessListener { result ->
                val cartList = mutableListOf<CartModel>()
                for (doc in result) {
                    val item = doc.toObject(CartModel::class.java)
                    val completeItem = if (item.cartItemId.isEmpty()) {
                        item.copy(cartItemId = doc.id)
                    } else item
                    cartList.add(completeItem)
                }
                onResult(true, cartList, null)
            }
            .addOnFailureListener { e ->
                onResult(false, null, e.message)
            }
    }

    // Update quantity using cartItemId (document ID)
    fun updateCartItemQuantity(
        userId: String,
        cartItemId: String,
        newQuantity: Int,
        newTotalPrice: Double,
        onResult: (Boolean, String?) -> Unit
    ) {
        db.collection("Users").document(userId).collection("Cart")
            .document(cartItemId)
            .update("quantity", newQuantity, "totalPrice", newTotalPrice)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }

    // Remove item using cartItemId
    fun removeCartItem(userId: String, cartItemId: String, onResult: (Boolean, String?) -> Unit) {
        db.collection("Users").document(userId).collection("Cart")
            .document(cartItemId)
            .delete()
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }

    // Clear entire cart
    fun clearCart(userId: String, onResult: (Boolean, String?) -> Unit) {
        db.collection("Users").document(userId).collection("Cart")
            .get()
            .addOnSuccessListener { snapshot ->
                val batch = db.batch()
                for (doc in snapshot.documents) {
                    batch.delete(doc.reference)
                }
                batch.commit()
                    .addOnSuccessListener { onResult(true, null) }
                    .addOnFailureListener { e -> onResult(false, e.message) }
            }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }
}