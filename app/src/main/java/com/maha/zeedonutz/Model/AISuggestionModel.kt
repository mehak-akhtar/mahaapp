package com.maha.zeedonutz.Model

data class AISuggestionModel(
    val title: String,          // e.g., "Add discount on cupcakes"
    val description: String,    // e.g., "Increase sales by 20%"
    val actionType: String,     // "offer", "inventory", "broadcast", "analytics", etc.
    val actionData: String = "" // optional extra data like product name
)
