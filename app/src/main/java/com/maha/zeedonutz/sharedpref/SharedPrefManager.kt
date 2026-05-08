package com.maha.zeedonutz.sharedpref

import android.content.Context
import android.content.SharedPreferences

class SharedPrefManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("ZeeDonutzPrefs", Context.MODE_PRIVATE)

    // --- Session ---
    fun saveUserSession(userId: String, role: String) {
        prefs.edit().apply {
            putString("USER_ID", userId)
            putString("USER_ROLE", role)
            apply()
        }
    }

    fun getUserId(): String? = prefs.getString("USER_ID", null)

    fun getUserRole(): String? = prefs.getString("USER_ROLE", "customer")

    fun clearSession() {
        prefs.edit().clear().apply()
    }

    // --- User Profile ---
    fun saveUserName(name: String) {
        prefs.edit().putString("USER_NAME", name).apply()
    }

    fun getUserName(): String {
        return prefs.getString("USER_NAME", "User Name") ?: "User Name"
    }

    fun saveUserPhone(phone: String) {
        prefs.edit().putString("USER_PHONE", phone).apply()
    }

    fun getUserPhone(): String {
        return prefs.getString("USER_PHONE", "+92xxxx") ?: "+92xxxx"
    }

    fun saveUserAddress(address: String) {
        prefs.edit().putString("USER_ADDRESS", address).apply()
    }

    fun getUserAddress(): String {
        return prefs.getString("USER_ADDRESS", "Your Address") ?: "Your Address"
    }

    // 🔥 NEW: Profile Image
    fun saveUserImage(url: String) {
        prefs.edit().putString("USER_IMAGE", url).apply()
    }

    fun getUserImage(): String? {
        return prefs.getString("USER_IMAGE", null)
    }

    // --- Location ---
    fun saveLocation(lat: Double, lng: Double) {
        prefs.edit().apply {
            putFloat("LATITUDE", lat.toFloat())
            putFloat("LONGITUDE", lng.toFloat())
            apply()
        }
    }

    fun saveDeliveryAddress(city: String, area: String) {
        prefs.edit().apply {
            putString("DELIVERY_CITY", city)
            putString("DELIVERY_AREA", area)
            apply()
        }
    }

    fun getDeliveryCity(): String =
        prefs.getString("DELIVERY_CITY", "Select City") ?: "Select City"

    fun getDeliveryArea(): String =
        prefs.getString("DELIVERY_AREA", "Select Area") ?: "Select Area"

    fun getLatitude(): Double =
        prefs.getFloat("LATITUDE", 0.0f).toDouble()

    fun getLongitude(): Double =
        prefs.getFloat("LONGITUDE", 0.0f).toDouble()

    fun saveExactAddress(address: String) {
        prefs.edit().putString("EXACT_ADDRESS", address).apply()
    }

    fun getExactAddress(): String {
        return prefs.getString("EXACT_ADDRESS", "") ?: ""
    }

    // --- First Time ---
    fun isFirstTimeLaunch(): Boolean =
        prefs.getBoolean("IS_FIRST_TIME", true)

    fun setFirstTimeLaunch(isFirstTime: Boolean) {
        prefs.edit().putBoolean("IS_FIRST_TIME", isFirstTime).apply()
    }
}