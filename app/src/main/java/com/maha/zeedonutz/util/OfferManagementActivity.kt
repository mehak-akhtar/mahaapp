package com.maha.zeedonutz.util

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.firestore.FirebaseFirestore
import com.maha.zeedonutz.Adapter.AdminOfferAdapter
import com.maha.zeedonutz.Model.OfferModel
import com.maha.zeedonutz.Model.ProductModel
import com.maha.zeedonutz.databinding.ActivityOfferManagementBinding
import com.maha.zeedonutz.repository.ProductRepository
import com.maha.zeedonutz.repository.SupabaseStorageManager
import kotlinx.coroutines.launch

class OfferManagementActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOfferManagementBinding
    private val db = FirebaseFirestore.getInstance()
    private val productRepo = ProductRepository()
    private lateinit var supabaseManager: SupabaseStorageManager

    private lateinit var adminOfferAdapter: AdminOfferAdapter
    private var allProducts: List<ProductModel> = emptyList()
    private var selectedImageUri: Uri? = null

    // For multi‑select of products in combo
    private val selectedProductIndices = mutableSetOf<Int>()
    private var useComboPrice = false

    // Image picker launcher
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            binding.ivOfferImagePreview.setImageURI(uri)
            binding.ivOfferImagePreview.visibility = View.VISIBLE
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOfferManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supabaseManager = SupabaseStorageManager(this)

        setupRecyclerView()
        loadProductsForSelection()
        loadAllOffers()

        // Listeners
        binding.btnSelectImage.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        binding.btnSelectProducts.setOnClickListener {
            showProductMultiSelector()
        }

        binding.switchDiscountType.setOnCheckedChangeListener { _, isChecked ->
            useComboPrice = isChecked
            binding.layoutPercentage.visibility = if (isChecked) View.GONE else View.VISIBLE
            binding.layoutComboPrice.visibility = if (isChecked) View.VISIBLE else View.GONE
        }

        binding.btnSaveOffer.setOnClickListener { saveOffer() }
    }

    private fun setupRecyclerView() {
        adminOfferAdapter = AdminOfferAdapter(
            emptyList(),
            onEndClicked = { offer -> endSpecificOffer(offer) },
            onDeleteClicked = { offer -> deleteSpecificOffer(offer) }
        )
        binding.rvOffers.layoutManager = LinearLayoutManager(this)
        binding.rvOffers.adapter = adminOfferAdapter
    }

    private fun loadProductsForSelection() {
        productRepo.getAllProducts { isSuccess, products, _ ->
            if (isSuccess && products != null) {
                allProducts = products
                // Optional: also populate a spinner if you want a quick single product mode
                // but we use multi‑select button only now.
            } else {
                Toast.makeText(this, "Failed to load products", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showProductMultiSelector() {
        if (allProducts.isEmpty()) {
            Toast.makeText(this, "No products available. Add products first.", Toast.LENGTH_SHORT).show()
            return
        }
        val productNames = allProducts.map { it.name }.toTypedArray()
        val checkedItems = BooleanArray(allProducts.size) { idx ->
            selectedProductIndices.contains(idx)
        }

        AlertDialog.Builder(this)
            .setTitle("Select products for this offer")
            .setMultiChoiceItems(productNames, checkedItems) { _, which, isChecked ->
                if (isChecked) selectedProductIndices.add(which)
                else selectedProductIndices.remove(which)
            }
            .setPositiveButton("OK") { _, _ ->
                updateSelectedProductsTextView()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateSelectedProductsTextView() {
        if (selectedProductIndices.isEmpty()) {
            binding.tvSelectedProducts.text = "No products selected"
            return
        }
        val selectedNames = selectedProductIndices.map { allProducts[it].name }
        binding.tvSelectedProducts.text = "Selected: ${selectedNames.joinToString(", ")}"
    }

    private fun loadAllOffers() {
        db.collection("Offers").get().addOnSuccessListener { snap ->
            val offers = snap.documents.mapNotNull { it.toObject(OfferModel::class.java) }
            adminOfferAdapter.updateList(offers)
        }
    }

    private fun saveOffer() {
        val title = binding.etOfferTitle.text.toString().trim()
        val discountStr = binding.etDiscount.text.toString()
        val comboPriceStr = binding.etComboPrice.text.toString()

        // Validations
        if (title.isEmpty()) {
            Toast.makeText(this, "Please enter offer title", Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedProductIndices.isEmpty()) {
            Toast.makeText(this, "Select at least one product", Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedImageUri == null) {
            Toast.makeText(this, "Please select an offer image", Toast.LENGTH_SHORT).show()
            return
        }

        if (!useComboPrice && discountStr.isEmpty()) {
            Toast.makeText(this, "Enter discount percentage", Toast.LENGTH_SHORT).show()
            return
        }
        if (useComboPrice && comboPriceStr.isEmpty()) {
            Toast.makeText(this, "Enter combo fixed price", Toast.LENGTH_SHORT).show()
            return
        }

        val discount = if (!useComboPrice) discountStr.toIntOrNull() ?: 0 else 0
        val comboPrice = if (useComboPrice) comboPriceStr.toDoubleOrNull() else null

        val selectedProducts = selectedProductIndices.map { allProducts[it] }
        val productIds = selectedProducts.map { it.id }
        val productNames = selectedProducts.map { it.name }
        val isCombo = productIds.size > 1

        // Disable button while uploading
        binding.btnSaveOffer.isEnabled = false
        binding.btnSaveOffer.text = "Uploading image..."

        lifecycleScope.launch {
            val uploadedUrl = supabaseManager.uploadImage(selectedImageUri!!, "offers")
            if (uploadedUrl == null) {
                Toast.makeText(this@OfferManagementActivity, "Image upload failed", Toast.LENGTH_SHORT).show()
                binding.btnSaveOffer.isEnabled = true
                binding.btnSaveOffer.text = "Activate Offer"
                return@launch
            }

            val id = db.collection("Offers").document().id
            val now = System.currentTimeMillis()

            val newOffer = OfferModel(
                id = id,
                title = title,
                discount = discount,
                offerActive = true,
                startTime = now,
                endTime = now + 24L * 60 * 60 * 1000,  // 24 hours validity
                imageUrl = uploadedUrl,
                // Combo fields
                productIds = productIds,
                productNames = productNames,
                comboPrice = comboPrice,
                // Legacy single fields (for backward compatibility)
                productId = if (!isCombo && productIds.isNotEmpty()) productIds.first() else "",
                productName = if (!isCombo && productNames.isNotEmpty()) productNames.first() else ""
            )

            db.collection("Offers").document(id).set(newOffer)
                .addOnSuccessListener {
                    Toast.makeText(this@OfferManagementActivity, "Offer added successfully!", Toast.LENGTH_SHORT).show()
                    resetForm()
                    loadAllOffers()
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this@OfferManagementActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
                .addOnCompleteListener {
                    binding.btnSaveOffer.isEnabled = true
                    binding.btnSaveOffer.text = "Activate Offer"
                }
        }
    }

    private fun resetForm() {
        binding.etOfferTitle.text?.clear()
        binding.etDiscount.text?.clear()
        binding.etComboPrice.text?.clear()
        selectedProductIndices.clear()
        updateSelectedProductsTextView()
        selectedImageUri = null
        binding.ivOfferImagePreview.visibility = View.GONE
        binding.switchDiscountType.isChecked = false  // back to % mode
        binding.layoutPercentage.visibility = View.VISIBLE
        binding.layoutComboPrice.visibility = View.GONE
    }

    private fun endSpecificOffer(offer: OfferModel) {
        db.collection("Offers").document(offer.id)
            .update("offerActive", false)
            .addOnSuccessListener { loadAllOffers() }
    }

    private fun deleteSpecificOffer(offer: OfferModel) {
        db.collection("Offers").document(offer.id)
            .delete()
            .addOnSuccessListener { loadAllOffers() }
    }
}