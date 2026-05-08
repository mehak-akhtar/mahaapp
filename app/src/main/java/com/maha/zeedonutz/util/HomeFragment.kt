package com.maha.zeedonutz.util

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.textview.MaterialTextView
import com.google.firebase.firestore.FirebaseFirestore
import com.maha.zeedonutz.Adapter.CategoryAdapter
import com.maha.zeedonutz.Adapter.OfferBannerAdapter
import com.maha.zeedonutz.Adapter.RecommendationAdapter
import com.maha.zeedonutz.Model.CategoryModel
import com.maha.zeedonutz.R
import com.maha.zeedonutz.databinding.FragmentHomeBinding
import com.maha.zeedonutz.repository.AIRecommendationEngine
import com.maha.zeedonutz.repository.CategoryRepository
import com.maha.zeedonutz.repository.OfferRepository
import com.maha.zeedonutz.repository.ProductRepository
import com.maha.zeedonutz.sharedpref.SharedPrefManager

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var sharedPref: SharedPrefManager
    private val productRepo = ProductRepository()
    private val categoryRepo = CategoryRepository()
    private val offerRepo = OfferRepository()
    private val db = FirebaseFirestore.getInstance()

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var hasShownWarningThisSession = false

    private lateinit var offerBannerAdapter: OfferBannerAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sharedPref = SharedPrefManager(requireContext())
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())

        setupCategories()
        fetchRealProducts()
        setupClickListeners()
        listenForNotifications()
    }

    override fun onResume() {
        super.onResume()

        val savedArea = sharedPref.getDeliveryArea()
        binding.tvCurrentLocation.text = savedArea

        checkLocationMismatch()

        // Refresh offers every time user returns to this screen
        fetchActiveOffer()
    }

    /**
     * Fetches active offers and displays them in a horizontal RecyclerView.
     * Handles both single‑product and combo offers separately.
     */
    private fun fetchActiveOffer() {
        offerRepo.getAllActiveOffers { activeOffers ->
            if (activeOffers.isNotEmpty() && isAdded) {
                binding.rvOffersBanner.visibility = View.VISIBLE

                offerBannerAdapter = OfferBannerAdapter(activeOffers) { clickedOffer ->
                    // IMPORTANT: Different behaviour for combo vs single product
                    if (clickedOffer.isCombo) {
                        // Navigate to combo detail screen
                        val intent = Intent(requireContext(), ComboOfferDetailActivity::class.java)
                        intent.putExtra("offer_id", clickedOffer.id)
                        startActivity(intent)
                    } else {
                        // Single product offer – open product details
                        productRepo.getProductById(clickedOffer.productId) { success, product, _ ->
                            if (success && product != null) {
                                val intent = Intent(requireContext(), ProductDetailsActivity::class.java)
                                intent.putExtra("PRODUCT_DATA", product)
                                startActivity(intent)
                            } else {
                                Toast.makeText(requireContext(), "Product currently unavailable", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                binding.rvOffersBanner.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
                binding.rvOffersBanner.adapter = offerBannerAdapter
            } else {
                // No active offers – hide the banner completely
                binding.rvOffersBanner.visibility = View.GONE
            }
        }
    }

    private fun checkLocationMismatch() {
        val savedLat = sharedPref.getLatitude()
        val savedLng = sharedPref.getLongitude()
        val savedArea = sharedPref.getDeliveryArea()

        if (savedLat == 0.0 || savedLng == 0.0 || savedArea == "Select Area" || hasShownWarningThisSession) return

        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    val results = FloatArray(1)
                    Location.distanceBetween(
                        location.latitude, location.longitude,
                        savedLat, savedLng,
                        results
                    )

                    val distanceInMeters = results[0]

                    if (distanceInMeters > 2000) {
                        showMismatchDialog(savedArea)
                        hasShownWarningThisSession = true
                    }
                }
            }
        }
    }

    private fun showMismatchDialog(savedArea: String) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_location_mismatch, null)
        val dialog = BottomSheetDialog(requireContext())
        dialog.setContentView(dialogView)

        val tvMismatchArea = dialogView.findViewById<MaterialTextView>(R.id.tvMismatchArea)
        val btnChangeLocation = dialogView.findViewById<MaterialButton>(R.id.btnChangeLocation)
        val btnKeepLocation = dialogView.findViewById<MaterialButton>(R.id.btnKeepLocation)

        tvMismatchArea.text = savedArea

        btnChangeLocation.setOnClickListener {
            dialog.dismiss()
            startActivity(Intent(requireContext(), LocationPickerActivity::class.java))
        }

        btnKeepLocation.setOnClickListener {
            dialog.dismiss()
            Toast.makeText(requireContext(), "Location kept as $savedArea", Toast.LENGTH_SHORT).show()
        }

        dialog.show()
    }

    private fun listenForNotifications() {
        val currentUserId = sharedPref.getUserId() ?: ""
        db.collection("Notifications").addSnapshotListener { snapshots, e ->
            if (e != null || snapshots == null) return@addSnapshotListener
            var hasUnread = false
            for (doc in snapshots.documents) {
                val targetUserId = doc.getString("userId") ?: ""
                val isRead = doc.getBoolean("read") ?: true
                if ((targetUserId == currentUserId || targetUserId == "all") && !isRead) {
                    hasUnread = true
                    break
                }
            }
            if (hasUnread) {
                binding.badgeNotification.visibility = View.VISIBLE
            } else {
                binding.badgeNotification.visibility = View.GONE
            }
        }
    }

    private fun setupCategories() {
        categoryRepo.getAllCategories { isSuccess, list, errorMsg ->
            if (isSuccess && list != null) {
                val displayList = if (list.isEmpty()) {
                    listOf(
                        CategoryModel("1", "Cupcake", ""),
                        CategoryModel("2", "Cakes", ""),
                        CategoryModel("3", "Donuts", ""),
                        CategoryModel("4", "Brownies", "")
                    )
                } else {
                    list
                }
                val categoryAdapter = CategoryAdapter(displayList) { category ->
                    val intent = Intent(requireContext(), CategoryItemsActivity::class.java)
                    intent.putExtra("CATEGORY_NAME", category.name)
                    intent.putExtra("CATEGORY_ID", category.id)
                    startActivity(intent)
                }
                binding.rvCategories.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
                binding.rvCategories.adapter = categoryAdapter
            }
        }
    }

    private fun fetchRealProducts() {
        val aiEngine = AIRecommendationEngine()
        val userId = sharedPref.getUserId()

        // Optional: Set a loading text while AI thinks
        binding.tvRecommendationsTitle.text = "AI is thinking... 🤖"

        productRepo.getAllProducts { isSuccess, productList, errorMsg ->
            if (isSuccess && productList != null) {
                aiEngine.getSmartRecommendations(userId, productList) { personalizedList, dynamicTitle ->
                    if (isAdded) {
                        binding.tvRecommendationsTitle.text = dynamicTitle

                        val recommendationAdapter = RecommendationAdapter(personalizedList) { product ->
                            val intent = Intent(requireContext(), ProductDetailsActivity::class.java)
                            intent.putExtra("PRODUCT_DATA", product)
                            startActivity(intent)
                        }
                        binding.rvRecommendations.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
                        binding.rvRecommendations.adapter = recommendationAdapter
                    }
                }
            }
        }
    }

    private fun setupClickListeners() {
        binding.llDeliverTo.setOnClickListener {
            startActivity(Intent(requireContext(), LocationPickerActivity::class.java))
        }
        binding.cardSearch.setOnClickListener {
            val intent = Intent(requireContext(), SearchActivity::class.java)
            intent.putExtra("START_VOICE", false)
            startActivity(intent)
        }
        binding.flNotification.setOnClickListener {
            binding.badgeNotification.visibility = View.GONE
            startActivity(Intent(requireContext(), NotificationActivity::class.java))
        }
        binding.btnBuildCustom.setOnClickListener {
            startActivity(Intent(requireContext(), CustomizeDonutActivity::class.java))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}