package com.maha.zeedonutz.Model

data class CartModel(
    val productId: String = "",
    val name: String = "",
    val price: Double = 0.0,
    val imageUrl: String = "",
    var quantity: Int = 0,
    var totalPrice: Double = 0.0,


    val selectedVariation: String = "",             // Picked size/type
    val selectedAddOns: List<String> = emptyList(), // Picked extras
    val instructions: String = "" , // Special instructions

    // 🔴 NEW combo fields
    val isCombo: Boolean = false,
    val comboProductIds: List<String> = emptyList(),
    val comboOriginalPrice: Double = 0.0,


    val cartItemId: String = "" ,                   // 🔴 NEW: unique ID for this cart row


    val configKey: String = ""                  // 🔴 NEW: stable key for duplicate detection





)
