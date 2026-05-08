package com.maha.zeedonutz.util

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.maha.zeedonutz.Model.OfferModel
import com.maha.zeedonutz.Model.ProductAddOn
import com.maha.zeedonutz.Model.ProductModel
import com.maha.zeedonutz.Model.ProductVariation
import com.maha.zeedonutz.databinding.ActivityProductDetailsBinding
import com.maha.zeedonutz.repository.CartRepository
import com.maha.zeedonutz.repository.FavoritesRepository
import com.maha.zeedonutz.repository.OfferRepository
import com.maha.zeedonutz.sharedpref.SharedPrefManager

class ProductDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProductDetailsBinding
    private lateinit var sharedPref: SharedPrefManager

    private val cartRepo = CartRepository()
    private val favRepo = FavoritesRepository()
    private val offerRepo = OfferRepository()

    private var product: ProductModel? = null
    private var quantity = 1
    private var isFavorite = false

    private var selectedVariation: ProductVariation? = null
    private val selectedAddOns = mutableSetOf<ProductAddOn>()

    private var activeOffer: OfferModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProductDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPref = SharedPrefManager(this)
        product = intent.getSerializableExtra("PRODUCT_DATA") as? ProductModel

        if (product == null) {
            Toast.makeText(this, "Error loading product", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupUI()
        populateVariations()
        populateAddOns()
        setupClickListeners()

        offerRepo.getOfferForProduct(product!!.id) { offer ->
            activeOffer = offer
            updateTotalPrice()
        }
    }

    private fun setupUI() {
        binding.tvProductName.text = product!!.name

        if (product!!.description.isNotEmpty()) {
            binding.tvProductDesc.text = product!!.description
        } else {
            binding.tvProductDesc.visibility = View.GONE
        }

        if (product!!.imageUrl.isNotEmpty()) {
            Glide.with(this).load(product!!.imageUrl).into(binding.ivProductImage)
        }

        updateTotalPrice()

        if (!product!!.isAvailable) {
            binding.btnAddToCart.isEnabled = false
            binding.btnAddToCart.text = "Out of Stock"
            binding.btnAddToCart.backgroundTintList = ColorStateList.valueOf(Color.GRAY)
            binding.ivProductImage.alpha = 0.5f
            binding.btnPlus.isEnabled = false
            binding.btnMinus.isEnabled = false
            binding.tvQuantity.alpha = 0.5f
            binding.tvProductPrice.text = "Out of Stock"
            binding.tvProductPrice.setTextColor(Color.RED)
            binding.tvOriginalPrice.visibility = View.GONE
        }

        val userId = sharedPref.getUserId()
        if (userId != null) {
            favRepo.checkIsFavorite(userId, product!!.id) { favorited ->
                isFavorite = favorited
                updateFavoriteIcon()
            }
        }
    }

    private fun populateVariations() {
        if (product!!.variations.isEmpty()) {
            binding.cvVariations.visibility = View.GONE
            return
        }

        val radioButtons = mutableListOf<RadioButton>()

        product!!.variations.forEachIndexed { index, variation ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 16, 0, 16)
                gravity = Gravity.CENTER_VERTICAL
            }

            val rb = RadioButton(this).apply {
                text = variation.name
                textSize = 16f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }

            val priceText = TextView(this).apply {
                text = "Rs. ${variation.price}"
                textSize = 16f
                setTextColor(Color.BLACK)
            }

            row.addView(rb)
            row.addView(priceText)
            binding.llVariationsContainer.addView(row)
            radioButtons.add(rb)

            val clickListener = View.OnClickListener {
                radioButtons.forEach { it.isChecked = false }
                rb.isChecked = true
                selectedVariation = variation
                updateTotalPrice()
            }

            row.setOnClickListener(clickListener)
            rb.setOnClickListener(clickListener)

            if (index == 0) {
                rb.isChecked = true
                selectedVariation = variation
            }
        }
    }

    private fun populateAddOns() {
        if (product!!.addOns.isEmpty()) {
            binding.cvAddOns.visibility = View.GONE
            return
        }

        product!!.addOns.forEach { addOn ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 16, 0, 16)
                gravity = Gravity.CENTER_VERTICAL
            }

            val cb = CheckBox(this).apply {
                text = addOn.name
                textSize = 16f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }

            val priceText = TextView(this).apply {
                text = "Rs. ${addOn.price}"
                textSize = 16f
                setTextColor(Color.BLACK)
            }

            row.addView(cb)
            row.addView(priceText)
            binding.llAddOnsContainer.addView(row)

            val clickListener = View.OnClickListener {
                cb.isChecked = !cb.isChecked
                if (cb.isChecked) selectedAddOns.add(addOn) else selectedAddOns.remove(addOn)
                updateTotalPrice()
            }

            cb.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) selectedAddOns.add(addOn) else selectedAddOns.remove(addOn)
                updateTotalPrice()
            }

            row.setOnClickListener { cb.isChecked = !cb.isChecked }
        }
    }

    private fun setupClickListeners() {
        binding.fabBack.setOnClickListener { finish() }

        binding.fabFavorite.setOnClickListener {
            val userId = sharedPref.getUserId() ?: return@setOnClickListener
            if (isFavorite) {
                favRepo.removeFavorite(userId, product!!.id) { success ->
                    if (success) { isFavorite = false; updateFavoriteIcon() }
                }
            } else {
                favRepo.addFavorite(userId, product!!) { success ->
                    if (success) { isFavorite = true; updateFavoriteIcon() }
                }
            }
        }

        binding.btnPlus.setOnClickListener {
            quantity++
            binding.tvQuantity.text = quantity.toString()
            updateTotalPrice()
        }

        binding.btnMinus.setOnClickListener {
            if (quantity > 1) {
                quantity--
                binding.tvQuantity.text = quantity.toString()
                updateTotalPrice()
            }
        }

        binding.btnAddToCart.setOnClickListener {
            val userId = sharedPref.getUserId()
            if (userId != null && product != null) {
                binding.btnAddToCart.isEnabled = false
                binding.btnAddToCart.text = "Adding..."

                val finalVariationName = selectedVariation?.name ?: ""
                val finalAddOnsList = selectedAddOns.map { it.name }
                val instructions = binding.etInstructions.text.toString().trim()

                val originalBasePrice = selectedVariation?.price ?: product!!.price
                val discountedBasePrice = getDiscountedBasePrice(originalBasePrice)
                val addOnsTotal = selectedAddOns.sumOf { it.price }
                val unitPrice = discountedBasePrice + addOnsTotal   // 🔴 correct per-piece price
                val finalTotalPrice = unitPrice * quantity

                cartRepo.addOrUpdateProductToCart(
                    userId = userId,
                    product = product!!,
                    quantity = quantity,
                    unitPrice = unitPrice,                     // 🔴 pass correct unit price
                    selectedVariation = finalVariationName,
                    selectedAddOns = finalAddOnsList,
                    instructions = instructions,
                    finalTotalPrice = finalTotalPrice,
                    onResult = { isSuccess, errorMsg ->
                        binding.btnAddToCart.isEnabled = true
                        updateTotalPrice()

                        if (isSuccess) {
                            Toast.makeText(this, "Added to Cart!", Toast.LENGTH_SHORT).show()
                            finish()
                        } else {
                            Toast.makeText(this, "Error: $errorMsg", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            } else {
                Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateFavoriteIcon() {
        binding.fabFavorite.setColorFilter(if (isFavorite) Color.RED else Color.GRAY)
    }

    private fun getDiscountedBasePrice(originalPrice: Double): Double {
        if (activeOffer != null && activeOffer!!.productId == product!!.id) {
            val discountAmount = originalPrice * (activeOffer!!.discount / 100.0)
            return originalPrice - discountAmount
        }
        return originalPrice
    }

    private fun updateTotalPrice() {
        if (!product!!.isAvailable) return

        val originalBasePrice = selectedVariation?.price ?: product!!.price
        val discountedBasePrice = getDiscountedBasePrice(originalBasePrice)

        if (discountedBasePrice < originalBasePrice) {
            binding.tvOriginalPrice.visibility = View.VISIBLE
            binding.tvOriginalPrice.text = "Rs. $originalBasePrice"
            binding.tvOriginalPrice.paintFlags = binding.tvOriginalPrice.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG

            binding.tvProductPrice.text = "Rs. $discountedBasePrice"
            binding.tvProductPrice.setTextColor(Color.RED)
        } else {
            binding.tvOriginalPrice.visibility = View.GONE
            binding.tvProductPrice.text = "from Rs. $originalBasePrice"
            binding.tvProductPrice.setTextColor(Color.BLACK)
        }

        val addOnsTotal = selectedAddOns.sumOf { it.price }
        val unitPrice = discountedBasePrice + addOnsTotal
        val total = unitPrice * quantity

        binding.btnAddToCart.text = "Add to Cart - Rs. ${String.format("%.2f", total)}"
    }
}