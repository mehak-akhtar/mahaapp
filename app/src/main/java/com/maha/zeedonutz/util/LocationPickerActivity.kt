package com.maha.zeedonutz.util

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.maha.zeedonutz.databinding.ActivityLocationPickerBinding
import com.maha.zeedonutz.sharedpref.SharedPrefManager
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import java.util.Locale
import android.provider.Settings

class LocationPickerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLocationPickerBinding
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var sharedPref: SharedPrefManager

    private val geocodeHandler = Handler(Looper.getMainLooper())
    private var geocodeRunnable: Runnable? = null

    // Permission Launcher
    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                enableUserLocation()
            } else {
                Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. MUST be initialized BEFORE inflating layout for OSMDroid to work
        Configuration.getInstance().load(applicationContext, getSharedPreferences("osmdroid", MODE_PRIVATE))

        binding = ActivityLocationPickerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPref = SharedPrefManager(this)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // Setup City Dropdown
        val cities = arrayOf("Sargodha", "Lahore", "Islamabad", "Karachi", "Faisalabad")
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, cities)
        binding.actvCity.setAdapter(adapter)

        // Setup FREE OpenStreetMap
        binding.map.setTileSource(TileSourceFactory.MAPNIK)
        binding.map.setMultiTouchControls(true)
        binding.map.controller.setZoom(16.0)

        // Default start location (Sargodha)
        binding.map.controller.setCenter(GeoPoint(32.0836, 72.6711))

        // Listen for Map Dragging to update the address text automatically
        binding.map.addMapListener(object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean {
                // Delay so it doesn't lag while dragging
                geocodeRunnable?.let { geocodeHandler.removeCallbacks(it) }
                geocodeRunnable = Runnable {
                    val center = binding.map.mapCenter
                    updateAddressFromLocation(center.latitude, center.longitude)
                }
                geocodeHandler.postDelayed(geocodeRunnable!!, 800)
                return false
            }
            override fun onZoom(event: ZoomEvent?): Boolean { return false }
        })

        // Check permission right away
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            enableUserLocation()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }

        binding.btnBack.setOnClickListener { finish() }

        binding.btnLocateMe.setOnClickListener {
            enableUserLocation()
        }

        binding.btnLocateMe.setOnClickListener {
            enableUserLocation()
        }

        binding.btnConfirmLocation.setOnClickListener {
            val city = binding.actvCity.text.toString()
            val area = binding.etArea.text.toString()

            if (city.isEmpty() || area.isEmpty()) {
                Toast.makeText(this, "Please enter city and area", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Save text to shared preferences
            sharedPref.saveDeliveryAddress(city, area)

            // Save map center coordinates
            val center = binding.map.mapCenter
            sharedPref.saveLocation(center.latitude, center.longitude)

            Toast.makeText(this, "Location Confirmed!", Toast.LENGTH_SHORT).show()
            finish()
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
                val address = addresses[0]
                // Try to get a specific area name, fallback to the general feature name
                val subLocality = address.subLocality ?: address.thoroughfare ?: address.featureName ?: ""
                if (subLocality.isNotEmpty()) {
                    binding.etArea.setText(subLocality)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onResume() {
        super.onResume()
        binding.map.onResume()
    }

    override fun onPause() {
        super.onPause()
        binding.map.onPause()
    }
}