package com.maha.zeedonutz.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.maha.zeedonutz.Model.ProductModel

class ProductRepository {
    private val db = FirebaseFirestore.getInstance()

    fun addProduct(product: ProductModel, onResult: (Boolean, String?) -> Unit) {
        val documentRef = db.collection("Products").document()
        val newProduct = product.copy(id = documentRef.id)
        documentRef.set(newProduct)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }

    fun getAllProducts(onResult: (Boolean, List<ProductModel>?, String?) -> Unit) {
        db.collection("Products")
            .get()
            .addOnSuccessListener { result ->
                val productList = mutableListOf<ProductModel>()
                for (document in result) {
                    productList.add(document.toObject(ProductModel::class.java))
                }
                onResult(true, productList, null)
            }
            .addOnFailureListener { exception ->
                onResult(false, null, exception.message)
            }
    }

    fun getProductsByCategory(categoryId: String, onResult: (Boolean, List<ProductModel>?, String?) -> Unit) {
        db.collection("Products")
            .whereEqualTo("categoryId", categoryId)
            .get()
            .addOnSuccessListener { result ->
                val productList = mutableListOf<ProductModel>()
                for (document in result) {
                    productList.add(document.toObject(ProductModel::class.java))
                }
                onResult(true, productList, null)
            }
            .addOnFailureListener { e ->
                onResult(false, null, e.message)
            }
    }

    fun getProductById(productId: String, onResult: (Boolean, ProductModel?, String?) -> Unit) {
        db.collection("Products").document(productId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val product = document.toObject(ProductModel::class.java)
                    onResult(true, product, null)
                } else {
                    onResult(false, null, "Product not found")
                }
            }
            .addOnFailureListener { e ->
                onResult(false, null, e.message)
            }
    }

    fun updateProductAvailability(productId: String, isAvailable: Boolean, onResult: (Boolean, String?) -> Unit) {
        db.collection("Products").document(productId)
            .update("isAvailable", isAvailable, "available", isAvailable)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }

    // ✅ UPDATE PRODUCT DETAILS (name, price, description, categoryId, imageUrl)
    fun updateProduct(productId: String, updates: Map<String, Any>, onResult: (Boolean, String?) -> Unit) {
        db.collection("Products").document(productId)
            .update(updates)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }

    fun deleteProduct(productId: String, onResult: (Boolean, String?) -> Unit) {
        db.collection("Products").document(productId)
            .delete()
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }
}