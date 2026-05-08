// Model/OfferModel.kt
package com.maha.zeedonutz.Model

data class OfferModel(
    val id: String = "",
    val title: String = "",
    val discount: Int = 0,                     // percentage discount (0 if using comboPrice)
    val offerActive: Boolean = false,
    val startTime: Long = 0,
    val endTime: Long = 0,
    val imageUrl: String = "",

    // 🔴 NEW - Combo fields
    val productIds: List<String> = emptyList(),    // list of product IDs
    val productNames: List<String> = emptyList(),  // list of product names (for display)
    val comboPrice: Double? = null,                // fixed price for the combo (if used)

    // 👇 Kept for backward compatibility (single product offers)
    val productId: String = "",
    val productName: String = ""
) {
    // Helper to know if this is a combo offer
    val isCombo: Boolean get() = productIds.isNotEmpty()
}