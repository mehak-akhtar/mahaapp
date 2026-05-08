package com.maha.zeedonutz.Model



import java.io.Serializable

data class ProductVariation(
    val name: String = "",
    val price: Double = 0.0
) : Serializable

data class ProductAddOn(
    val name: String = "",
    val price: Double = 0.0
) : Serializable

data class ProductModel(
    val id: String = "",
    val name: String = "",
    val description: String = "", // Added description
    val price: Double = 0.0,
    val imageUrl: String = "",
    val categoryId: String = "",
    val originalPrice: Double = 0.0, // ✅ NEW
    var isAvailable: Boolean = true,
    val variations: List<ProductVariation> = emptyList(), // Added variations
    val addOns: List<ProductAddOn> = emptyList()          // Added add-ons
) : Serializable





