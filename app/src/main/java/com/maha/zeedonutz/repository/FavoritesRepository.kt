package com.maha.zeedonutz.repository



import com.google.firebase.firestore.FirebaseFirestore
import com.maha.zeedonutz.Model.ProductModel


class FavoritesRepository {
    private val db = FirebaseFirestore.getInstance()

    // Add to favorites
    fun addFavorite(userId: String, product: ProductModel, onResult: (Boolean) -> Unit) {
        db.collection("Users").document(userId).collection("Favorites").document(product.id)
            .set(product)
            .addOnSuccessListener { onResult(true) }
            .addOnFailureListener { onResult(false) }
    }

    // Remove from favorites
    fun removeFavorite(userId: String, productId: String, onResult: (Boolean) -> Unit) {
        db.collection("Users").document(userId).collection("Favorites").document(productId)
            .delete()
            .addOnSuccessListener { onResult(true) }
            .addOnFailureListener { onResult(false) }
    }

    // Check if an item is favorited
    fun checkIsFavorite(userId: String, productId: String, onResult: (Boolean) -> Unit) {
        db.collection("Users").document(userId).collection("Favorites").document(productId)
            .get()
            .addOnSuccessListener { document -> onResult(document.exists()) }
            .addOnFailureListener { onResult(false) }
    }

    // Get all favorites
    fun getFavorites(userId: String, onResult: (Boolean, List<ProductModel>?) -> Unit) {
        db.collection("Users").document(userId).collection("Favorites")
            .get()
            .addOnSuccessListener { result ->
                val list = mutableListOf<ProductModel>()
                for (doc in result) list.add(doc.toObject(ProductModel::class.java))
                onResult(true, list)
            }
            .addOnFailureListener { onResult(false, null) }
    }
}