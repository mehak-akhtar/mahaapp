package com.maha.zeedonutz.util

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.FirebaseFirestore
import com.maha.zeedonutz.R
import com.maha.zeedonutz.databinding.FragmentAdminDashboardBinding
import com.maha.zeedonutz.repository.OrderRepository
import com.maha.zeedonutz.repository.ProductRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.net.URL

class AdminDashboardFragment : Fragment() {

    private var _binding: FragmentAdminDashboardBinding? = null
    private val binding get() = _binding!!

    private val orderRepo = OrderRepository()
    private val productRepo = ProductRepository()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        fetchDashboardStats()
        setupClickListeners()

        // 🔴 FIXED: Listen to the new beautiful Floating Action Button
        binding.btnAiInsights.setOnClickListener {
            generateSmartPricingInsights()
        }
    }

    private fun generateSmartPricingInsights() {
        val progressDialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("🤖 AI Analyst is working...")
            .setMessage("Calculating your sales data and finding the best pricing strategy...")
            .setCancelable(false)
            .show()

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                // 1. Fetch all Products
                var productsList = emptyList<com.maha.zeedonutz.Model.ProductModel>()
                productRepo.getAllProducts { success, list, _ ->
                    if (success && list != null) productsList = list
                }

                // Wait for products to load
                kotlinx.coroutines.delay(1000)

                // 2. Fetch all Orders
                val snapshot = db.collection("Orders").get().await()
                val salesCountMap = mutableMapOf<String, Int>()

                for (doc in snapshot.documents) {
                    val items = doc.get("items") as? List<HashMap<String, Any>> ?: continue
                    for (item in items) {
                        val name = item["name"].toString()
                        val qty = (item["quantity"] as? Long)?.toInt() ?: 1
                        salesCountMap[name] = salesCountMap.getOrDefault(name, 0) + qty
                    }
                }

                // 3. Build Data Report
                val reportBuilder = StringBuilder()
                for (product in productsList.take(15)) {
                    val soldCount = salesCountMap[product.name] ?: 0
                    reportBuilder.append("${product.name} (Sold: $soldCount). ")
                }

                val prompt = """
                    You are a bakery business manager. Look at this sales data: $reportBuilder
                    
                    Write exactly 2 sentences:
                    1. Name the product selling the FASTEST and suggest raising its price by Rs. 50.
                    2. Name the product selling the SLOWEST and suggest a 20% discount.
                """.trimIndent()

                // 4. Ask AI
                val encodedPrompt = Uri.encode(prompt)
                val url = URL("https://text.pollinations.ai/$encodedPrompt")
                val aiAdvice = url.readText()

                withContext(Dispatchers.Main) {
                    progressDialog.dismiss()
                    showAIBottomSheet(aiAdvice)
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressDialog.dismiss()
                    Toast.makeText(requireContext(), "Error generating insights.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun showAIBottomSheet(aiAdvice: String) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("🤖 Smart Pricing Insights")
            .setMessage(aiAdvice)
            .setPositiveButton("Got it!") { d, _ -> d.dismiss() }
            .setNeutralButton("Go to Inventory") { _, _ ->
                val bottomNav = requireActivity().findViewById<BottomNavigationView>(R.id.adminBottomNavigation)
                bottomNav?.selectedItemId = R.id.nav_admin_inventory
            }
            .show()
    }

    private fun fetchDashboardStats() {
        orderRepo.getAllOrders { isSuccess, list, errorMsg ->
            if (isSuccess && list != null) {
                var totalRevenue = 0.0
                var pendingCount = 0

                for (order in list) {
                    if (order.status != "Cancelled") {
                        totalRevenue += order.totalAmount
                    }
                    if (order.status.equals("Pending", ignoreCase = true)) {
                        pendingCount++
                    }
                }

                binding.tvTotalRevenue.text = "Rs. $totalRevenue"
                binding.tvPendingOrdersCount.text = pendingCount.toString()
            } else {
                Toast.makeText(requireContext(), "Failed to load stats: $errorMsg", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupClickListeners() {
        binding.cardPendingOrders.setOnClickListener {
            val bottomNav = requireActivity().findViewById<BottomNavigationView>(R.id.adminBottomNavigation)
            bottomNav?.selectedItemId = R.id.nav_admin_orders
        }
        binding.cardRevenue.setOnClickListener {
            startActivity(Intent(requireContext(), RevenueAnalyticsActivity::class.java))
        }
        binding.btnAddProductQuick.setOnClickListener {
            startActivity(Intent(requireContext(), AddProductActivity::class.java))
        }
        binding.btnManageOffers.setOnClickListener {
            startActivity(Intent(requireContext(), OfferManagementActivity::class.java))
        }
        binding.btnViewInventoryQuick.setOnClickListener {
            val bottomNav = requireActivity().findViewById<BottomNavigationView>(R.id.adminBottomNavigation)
            bottomNav?.selectedItemId = R.id.nav_admin_inventory
        }
        binding.btnViewFeedback.setOnClickListener {
            startActivity(Intent(requireContext(), AdminFeedbackActivity::class.java))
        }
        binding.btnManageCategoriesQuick.setOnClickListener {
            startActivity(Intent(requireContext(), ManageCategoriesActivity::class.java))
        }
        binding.tvAdminGreeting.setOnClickListener {
            showBroadcastOfferDialog()
        }
    }

    private fun showBroadcastOfferDialog() {
        val input = EditText(requireContext())
        input.hint = "e.g., Flat 50% off all Cupcakes today!"
        input.setPadding(40, 40, 40, 40)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Broadcast Deal/Offer \uD83D\uDCE2")
            .setMessage("Type the offer message below. This will instantly send a notification to ALL users.")
            .setView(input)
            .setPositiveButton("Send") { _, _ ->
                val message = input.text.toString().trim()
                if (message.isNotEmpty()) {
                    sendGlobalOfferNotification(message)
                } else {
                    Toast.makeText(requireContext(), "Message cannot be empty", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun sendGlobalOfferNotification(offerMessage: String) {
        val notifId = db.collection("Notifications").document().id
        val notifMap = hashMapOf(
            "notificationId" to notifId,
            "userId" to "all",
            "title" to "Special Offer! \uD83C\uDF89",
            "message" to offerMessage,
            "read" to false,
            "timestamp" to System.currentTimeMillis()
        )

        db.collection("Notifications").document(notifId).set(notifMap).addOnSuccessListener {
            Toast.makeText(requireContext(), "Offer broadcasted successfully!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}