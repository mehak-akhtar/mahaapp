package com.maha.zeedonutz.util

import android.Manifest
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.maha.zeedonutz.databinding.ActivityCheckoutMapBinding
import com.maha.zeedonutz.sharedpref.SharedPrefManager
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import java.util.Locale

import android.content.Intent
import android.provider.Settings

class CheckoutMapActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCheckoutMapBinding
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var sharedPref: SharedPrefManager

    private val geocodeHandler = Handler(Looper.getMainLooper())
    private var geocodeRunnable: Runnable? = null

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) enableUserLocation()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Init OSMDroid
        Configuration.getInstance().load(applicationContext, getSharedPreferences("osmdroid", MODE_PRIVATE))

        binding = ActivityCheckoutMapBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPref = SharedPrefManager(this)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // Show the Region they selected on the home screen
        binding.tvRegionWarning.text = "Region: ${sharedPref.getDeliveryCity()}"

        // Setup OSM Map
        binding.map.setTileSource(TileSourceFactory.MAPNIK)
        binding.map.setMultiTouchControls(true)
        binding.map.controller.setZoom(18.0) // Zoomed in closer for street level

        // Start map at their previously saved GPS location (from home screen)
        val lat = sharedPref.getLatitude()
        val lng = sharedPref.getLongitude()
        if (lat != 0.0 && lng != 0.0) {
            binding.map.controller.setCenter(GeoPoint(lat, lng))
            updateAddressFromLocation(lat, lng)
        } else {
            binding.map.controller.setCenter(GeoPoint(32.0836, 72.6711)) // Default Sargodha
        }

        // Listen for Map Dragging to auto-fill the address box
        binding.map.addMapListener(object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean {
                geocodeRunnable?.let { geocodeHandler.removeCallbacks(it) }
                geocodeRunnable = Runnable {
                    val center = binding.map.mapCenter
                    updateAddressFromLocation(center.latitude, center.longitude)
                }
                geocodeHandler.postDelayed(geocodeRunnable!!, 800) // Delay to prevent lag
                return false
            }
            override fun onZoom(event: ZoomEvent?): Boolean { return false }
        })

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            enableUserLocation()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }

        binding.btnBack.setOnClickListener { finish() }
        binding.btnLocateMe.setOnClickListener { enableUserLocation() }

        // Save Button Click
        binding.btnSaveAddress.setOnClickListener {
            val finalAddress = binding.etExactAddress.text.toString().trim()
            if (finalAddress.isEmpty()) {
                Toast.makeText(this, "Please enter an address", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Save the exact typed string!
            sharedPref.saveExactAddress(finalAddress)

            // Optionally update the GPS coords to the new pin location
            val center = binding.map.mapCenter
            sharedPref.saveLocation(center.latitude, center.longitude)

            Toast.makeText(this, "Address Saved!", Toast.LENGTH_SHORT).show()
            finish() // Returns back to CheckoutActivity
        }
    }

    private fun enableUserLocation() {

        if (!LocationHelper.isLocationEnabled(this)) {
            Toast.makeText(this, "Turn ON GPS", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            return
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED
        ) {

            LocationHelper.getFreshLocation(fusedLocationClient) { location ->
                if (location != null) {
                    val point = GeoPoint(location.latitude, location.longitude)
                    binding.map.controller.animateTo(point)
                    updateAddressFromLocation(location.latitude, location.longitude)
                } else {
                    Toast.makeText(this, "Location not found", Toast.LENGTH_SHORT).show()
                }
            }

        } else {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    private fun updateAddressFromLocation(lat: Double, lng: Double) {
        try {
            val geocoder = Geocoder(this, Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lng, 1)
            if (!addresses.isNullOrEmpty()) {
                // Get the exact street address line!
                val fullAddress = addresses[0].getAddressLine(0)
                binding.etExactAddress.setText(fullAddress)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onResume() { super.onResume(); binding.map.onResume() }
    override fun onPause() { super.onPause(); binding.map.onPause() }
}