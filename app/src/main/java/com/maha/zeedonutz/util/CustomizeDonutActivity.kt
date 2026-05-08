package com.maha.zeedonutz.util

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.maha.zeedonutz.Model.ProductModel
import com.maha.zeedonutz.databinding.ActivityCustomizeDonutBinding
import com.maha.zeedonutz.repository.CartRepository
import com.maha.zeedonutz.sharedpref.SharedPrefManager
import java.util.UUID
import com.maha.zeedonutz.R

class CustomizeDonutActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCustomizeDonutBinding
    private lateinit var sharedPref: SharedPrefManager
    private val cartRepo = CartRepository()

    private var totalPrice = 150.0 // Base price

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCustomizeDonutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPref = SharedPrefManager(this)

        binding.btnBack.setOnClickListener { finish() }

        setupPriceListeners()

        binding.btnAddCustomToCart.setOnClickListener {
            addCustomDonutToCart()
        }
    }

    private fun setupPriceListeners() {
        // Glaze selection
        binding.rgGlaze.setOnCheckedChangeListener { _, _ -> calculateTotal() }

        // Toppings
        binding.cbSprinkles.setOnCheckedChangeListener { _, _ -> calculateTotal() }
        binding.cbOreos.setOnCheckedChangeListener { _, _ -> calculateTotal() }
        binding.cbNuts.setOnCheckedChangeListener { _, _ -> calculateTotal() }

        // Size selection (inches)
        binding.rgSize.setOnCheckedChangeListener { _, _ -> calculateTotal() }
    }

    private fun calculateTotal() {
        var currentTotal = 150.0 // Base price

        // Glaze cost (+Rs. 50 if any glaze selected)
        if (binding.rgGlaze.checkedRadioButtonId != R.id.rbGlazeNone) {
            currentTotal += 50.0
        }

        // Toppings (+Rs. 30 each)
        if (binding.cbSprinkles.isChecked) currentTotal += 30.0
        if (binding.cbOreos.isChecked) currentTotal += 30.0
        if (binding.cbNuts.isChecked) currentTotal += 30.0

        // Size cost based on inches
        when (binding.rgSize.checkedRadioButtonId) {
            R.id.rbSize5Inch -> currentTotal += 50.0
            R.id.rbSize6Inch -> currentTotal += 100.0
            // 4 inch adds nothing
        }

        totalPrice = currentTotal
        binding.tvCustomTotal.text = "Total: Rs. $totalPrice"
    }

    private fun addCustomDonutToCart() {
        val userId = sharedPref.getUserId()
        if (userId == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
            return
        }

        val base = if (binding.rbBaseChocolate.isChecked) "Chocolate Cake" else "Classic Yeast"

        val glaze = when (binding.rgGlaze.checkedRadioButtonId) {
            R.id.rbGlazeVanilla -> "Vanilla Bean"
            R.id.rbGlazeStrawberry -> "Strawberry"
            R.id.rbGlazeChocolate -> "Dark Chocolate"
            else -> "No Glaze"
        }

        // Get size in inches
        val sizeText = when (binding.rgSize.checkedRadioButtonId) {
            R.id.rbSize4Inch -> "4 inch"
            R.id.rbSize5Inch -> "5 inch"
            R.id.rbSize6Inch -> "6 inch"
            else -> "4 inch"
        }

        val toppings = mutableListOf<String>()
        if (binding.cbSprinkles.isChecked) toppings.add("Rainbow Sprinkles")
        if (binding.cbOreos.isChecked) toppings.add("Crushed Oreos")
        if (binding.cbNuts.isChecked) toppings.add("Roasted Almonds")

        val variationDescription = "$base with $glaze ($sizeText)"

        binding.btnAddCustomToCart.isEnabled = false

        val customProduct = ProductModel(
            id = "custom_${UUID.randomUUID()}",
            name = "Custom Donut",
            price = totalPrice,
            imageUrl = "",
            categoryId = "Custom"
        )

        cartRepo.addOrUpdateProductToCart(
            userId = userId,
            product = customProduct,
            quantity = 1,
            unitPrice = totalPrice,
            selectedVariation = variationDescription,
            selectedAddOns = toppings,
            instructions = "",
            finalTotalPrice = totalPrice,
            onResult = { isSuccess, errorMsg ->
                binding.btnAddCustomToCart.isEnabled = true
                if (isSuccess) {
                    Toast.makeText(this, "Custom Donut Added to Cart! 🍩", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this, "Error: $errorMsg", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}