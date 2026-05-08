package com.maha.zeedonutz.util

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.google.firebase.firestore.FirebaseFirestore
import com.maha.zeedonutz.Adapter.ComboProductsAdapter
import com.maha.zeedonutz.Model.CartModel
import com.maha.zeedonutz.Model.OfferModel
import com.maha.zeedonutz.Model.ProductModel
import com.maha.zeedonutz.databinding.ActivityComboOfferDetailBinding
import com.maha.zeedonutz.repository.CartRepository
import com.maha.zeedonutz.sharedpref.SharedPrefManager
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.launch

class ComboOfferDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityComboOfferDetailBinding
    private val db = FirebaseFirestore.getInstance()
    private lateinit var cartRepo: CartRepository
    private lateinit var sharedPref: SharedPrefManager

    private var offer: OfferModel? = null
    private var productsInCombo: List<ProductModel> = emptyList()
    private var originalTotalPrice = 0.0
    private var offerPrice = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityComboOfferDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        cartRepo = CartRepository()
        sharedPref = SharedPrefManager(this)

        val offerId = intent.getStringExtra("offer_id") ?: run {
            Toast.makeText(this, "Invalid offer", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        loadOfferAndProducts(offerId)

        binding.btnAddComboToCart.setOnClickListener {
            addComboToCart()
        }
    }

    private fun loadOfferAndProducts(offerId: String) {
        binding.btnAddComboToCart.isEnabled = false
        binding.btnAddComboToCart.text = "Loading..."

        lifecycleScope.launch {
            try {
                val offerDoc = db.collection("Offers").document(offerId).get().await()
                offer = offerDoc.toObject(OfferModel::class.java)

                if (offer == null || offer!!.productIds.isEmpty()) {
                    Toast.makeText(this@ComboOfferDetailActivity, "Combo offer not found", Toast.LENGTH_SHORT).show()
                    finish()
                    return@launch
                }

                val products = mutableListOf<ProductModel>()
                for (id in offer!!.productIds) {
                    val productDoc = db.collection("Products").document(id).get().await()
                    val product = productDoc.toObject(ProductModel::class.java)
                    if (product != null) products.add(product)
                }
                productsInCombo = products

                originalTotalPrice = productsInCombo.sumOf { it.price }
                offerPrice = if (offer!!.comboPrice != null && offer!!.comboPrice!! > 0) {
                    offer!!.comboPrice!!
                } else {
                    originalTotalPrice * (100 - offer!!.discount) / 100.0
                }

                displayUI()
                binding.btnAddComboToCart.isEnabled = true
                binding.btnAddComboToCart.text = "Add Combo to Cart"
            } catch (e: Exception) {
                Toast.makeText(this@ComboOfferDetailActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private fun displayUI() {
        offer?.let { off ->
            binding.tvComboTitle.text = off.title
            Glide.with(this).load(off.imageUrl).into(binding.ivComboImage)

            val adapter = ComboProductsAdapter(productsInCombo)
            binding.rvComboProducts.layoutManager = LinearLayoutManager(this)
            binding.rvComboProducts.adapter = adapter

            binding.tvOriginalPrice.text = String.format("Rs. %.2f", originalTotalPrice)
            binding.tvOfferPrice.text = String.format("Rs. %.2f", offerPrice)

            if (offerPrice >= originalTotalPrice - 0.01) {
                binding.tvOriginalPriceLabel.visibility = android.view.View.GONE
                binding.tvOriginalPrice.visibility = android.view.View.GONE
                binding.tvOfferPriceLabel.text = "Price:"
            }
        }
    }

    private fun addComboToCart() {
        if (productsInCombo.isEmpty()) {
            Toast.makeText(this, "No products in combo", Toast.LENGTH_SHORT).show()
            return
        }

        val userId = sharedPref.getUserId()
        if (userId == null || userId.isEmpty()) {
            Toast.makeText(this, "Please log in to add items to cart", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnAddComboToCart.isEnabled = false
        binding.btnAddComboToCart.text = "Adding..."

        val comboId = "combo_${offer!!.id}"
        val cartItem = CartModel(
            productId = comboId,
            name = offer!!.title,
            price = offerPrice,
            imageUrl = offer!!.imageUrl,
            quantity = 1,
            totalPrice = offerPrice,
            selectedVariation = "",
            selectedAddOns = emptyList(),
            instructions = "",
            isCombo = true,
            comboProductIds = offer!!.productIds,
            comboOriginalPrice = originalTotalPrice
        )

        // Use the new dedicated combo method
        cartRepo.addOrUpdateComboToCart(userId, cartItem) { success, error ->
            binding.btnAddComboToCart.isEnabled = true
            binding.btnAddComboToCart.text = "Add Combo to Cart"

            if (success) {
                Toast.makeText(this, "Combo added to cart!", Toast.LENGTH_SHORT).show()
                finish() // go back to previous screen (e.g., Home)
            } else {
                Toast.makeText(this, "Failed to add: $error", Toast.LENGTH_SHORT).show()
            }
        }
    }
}