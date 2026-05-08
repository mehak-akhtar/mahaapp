package com.maha.zeedonutz.util

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.maha.zeedonutz.R
import com.maha.zeedonutz.databinding.ActivityCustomerHomeBinding
import com.maha.zeedonutz.repository.UserRepository
import com.maha.zeedonutz.sharedpref.SharedPrefManager
import kotlinx.coroutines.launch

class CustomerHomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCustomerHomeBinding
    private lateinit var sharedPref: SharedPrefManager
    private lateinit var userRepo: UserRepository

    // Drawer header views
    private lateinit var tvName: TextView
    private lateinit var tvPhone: TextView
    private lateinit var imgProfile: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCustomerHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPref = SharedPrefManager(this)
        userRepo = UserRepository()

        // Default fragment
        if (savedInstanceState == null) {
            replaceFragment(HomeFragment())
        }

        // Bottom navigation
        binding.bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> replaceFragment(HomeFragment())
                R.id.nav_favorites -> replaceFragment(FavoritesFragment())
                R.id.nav_cart -> replaceFragment(CartFragment())
                R.id.nav_profile -> replaceFragment(ProfileFragment())
                else -> false
            }
            true
        }

        // Voice AI button
        binding.fabVoiceAI.setOnClickListener {
            Intent(this, SearchActivity::class.java).apply {
                putExtra("START_VOICE", true)
                startActivity(this)
            }
        }

        // Setup drawer header views
        setupDrawer()

        // Load cached data immediately
        updateDrawerFromCache()

        // Then fetch fresh profile from Firestore (updates SharedPref & drawer)
        fetchAndUpdateProfile()

        // Back button handling
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val currentFragment = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
                if (currentFragment is HomeFragment) {
                    finish()
                } else {
                    binding.bottomNavigationView.selectedItemId = R.id.nav_home
                }
            }
        })
    }

    private fun setupDrawer() {
        val headerView = binding.navigationView.getHeaderView(0)
        tvName = headerView.findViewById(R.id.tvUserName)
        tvPhone = headerView.findViewById(R.id.tvUserPhone)
        imgProfile = headerView.findViewById(R.id.ivProfile)

        binding.navigationView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_support -> {
                    showSupportDialog()
                    binding.drawerLayout.closeDrawers()
                    true
                }
                else -> false
            }
        }
    }

    /**
     * Show whatever is in SharedPref – runs instantly.
     */
    private fun updateDrawerFromCache() {
        tvName.text = sharedPref.getUserName().ifEmpty { "User Name" }
        tvPhone.text = sharedPref.getUserPhone().ifEmpty { "Enter phone number" }

        val imageUrl = sharedPref.getUserImage()
        if (!imageUrl.isNullOrEmpty()) {
            Glide.with(this)
                .load(imageUrl)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .override(140, 140)
                .placeholder(R.drawable.ic_profile)
                .error(R.drawable.ic_profile)
                .into(imgProfile)
        } else {
            imgProfile.setImageResource(R.drawable.ic_profile)
        }
    }

    /**
     * Fetch latest profile from Firestore, update SharedPref, and refresh drawer.
     * This ensures the drawer always shows the most recent data (e.g., after profile edit on another device).
     */
    private fun fetchAndUpdateProfile() {
        val userId = sharedPref.getUserId() ?: return
        lifecycleScope.launch {
            userRepo.getUserProfile(userId) { isSuccess, data ->
                if (isSuccess && data != null) {
                    val name = data["name"]?.toString() ?: ""
                    val phone = data["phone"]?.toString() ?: ""
                    val address = data["address"]?.toString() ?: ""
                    val imageUrl = data["profileImageUrl"]?.toString() ?: ""

                    // Save to SharedPref
                    sharedPref.saveUserName(name)
                    sharedPref.saveUserPhone(phone)
                    sharedPref.saveUserAddress(address)
                    sharedPref.saveUserImage(imageUrl)

                    // Update UI on main thread
                    runOnUiThread {
                        updateDrawerFromCache()
                    }
                }
            }
        }
    }

    /**
     * Public method to refresh drawer header – call this from ProfileFragment after saving.
     */
    fun refreshDrawerHeader() {
        updateDrawerFromCache()
        // Optionally fetch fresh again if needed, but cache is usually enough.
    }

    override fun onResume() {
        super.onResume()
        // Every time we return to this activity, refresh from cache (fast)
        updateDrawerFromCache()
        // Silently fetch latest from Firestore to catch any external changes
        fetchAndUpdateProfile()
    }

    private fun showSupportDialog() {
        BottomSheetDialog(this).apply {
            val view = layoutInflater.inflate(R.layout.dialog_support, null)
            setContentView(view)
            view.findViewById<TextView>(R.id.tvEmail)?.text = "Zeedonutz9@gmail.com"
            view.findViewById<TextView>(R.id.tvPhone)?.text = "+92 337 1710703"
            show()
        }
    }

    private fun replaceFragment(fragment: Fragment): Boolean {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
        return true
    }
}