package com.maha.zeedonutz.util

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.maha.zeedonutz.R

import android.content.Intent

import android.view.View
import android.widget.Toast

import androidx.recyclerview.widget.GridLayoutManager
import com.maha.zeedonutz.Adapter.RecommendationAdapter
import com.maha.zeedonutz.databinding.ActivityCategoryItemsBinding
import com.maha.zeedonutz.repository.ProductRepository

class CategoryItemsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCategoryItemsBinding
    private val productRepo = ProductRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCategoryItemsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val categoryName = intent.getStringExtra("CATEGORY_NAME") ?: "All"
        val categoryId = intent.getStringExtra("CATEGORY_ID") ?: categoryName
        binding.tvCategoryTitle.text = categoryName

        binding.btnBack.setOnClickListener { finish() }

        fetchCategoryItems(categoryId)
    }

    private fun fetchCategoryItems(categoryId: String) {
        binding.progressBar.visibility = View.VISIBLE

        productRepo.getProductsByCategory(categoryId) { isSuccess, list, errorMsg ->
            binding.progressBar.visibility = View.GONE
            if (isSuccess && list != null) {
                if (list.isEmpty()) {
                    binding.tvEmpty.visibility = View.VISIBLE
                } else {
                    val adapter = RecommendationAdapter(list) { product ->
                        val intent = Intent(this, ProductDetailsActivity::class.java)
                        intent.putExtra("PRODUCT_DATA", product)
                        startActivity(intent)
                    }
                    binding.rvCategoryItems.layoutManager = GridLayoutManager(this, 2) // 2 column grid
                    binding.rvCategoryItems.adapter = adapter
                }
            } else {
                Toast.makeText(this, "Error: $errorMsg", Toast.LENGTH_SHORT).show()
            }
        }
    }
}