package com.maha.zeedonutz.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID

class SupabaseStorageManager(private val context: Context) {

    // ✅ Use the ANON key from Supabase (starts with eyJ...)
    private val SUPABASE_URL = "https://qtulfgtdjnoqkfbbnuoo.supabase.co"
    private val SUPABASE_KEY = "sb_publishable_TLo4ho8YOGuQDVGNdOxbLg_l4rHmmgl"
    private val client = OkHttpClient()

    suspend fun uploadImage(imageUri: Uri, bucketName: String): String? = withContext(Dispatchers.IO) {
        try {
            val inputStream = context.contentResolver.openInputStream(imageUri)
            val bytes = inputStream?.readBytes()
            inputStream?.close()

            if (bytes == null) {
                Log.e("Supabase", "Failed to read image bytes")
                return@withContext null
            }

            val fileName = "img_${UUID.randomUUID()}.jpg"
            val requestBody = bytes.toRequestBody("image/jpeg".toMediaTypeOrNull())

            val request = Request.Builder()
                .url("$SUPABASE_URL/storage/v1/object/$bucketName/$fileName")
                .addHeader("Authorization", "Bearer $SUPABASE_KEY")
                .addHeader("apikey", SUPABASE_KEY)
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()

            if (response.isSuccessful) {
                Log.d("Supabase", "Upload successful: $fileName")
                return@withContext "$SUPABASE_URL/storage/v1/object/public/$bucketName/$fileName"
            } else {
                Log.e("Supabase", "Upload failed (${response.code}): $responseBody")
                return@withContext null
            }
        } catch (e: Exception) {
            Log.e("Supabase", "Upload exception: ${e.message}", e)
            return@withContext null
        }
    }
}