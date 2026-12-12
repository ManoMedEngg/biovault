package com.example.biovault.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object AppsScriptService {
    const val WEBHOOK_URL = "https://script.google.com/macros/s/AKfycbw3BnEn-frgnLS_jcnxvoYPHY-L135iB_jztHVA0Hxsw8UXnFyqAqmrnMthDpvst0iT/exec"
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun syncToWorkspace(
        action: String,
        payload: Map<String, Any>,
        user: UserProfile
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val jsonBody = JSONObject().apply {
                put("action", action)
                val payloadObj = JSONObject()
                for ((k, v) in payload) {
                    payloadObj.put(k, v)
                }
                put("payload", payloadObj)
                put("user", JSONObject().apply {
                    put("fullName", user.fullName)
                    put("email", user.email)
                    put("role", user.role)
                    put("hospitalLocation", user.hospitalLocation)
                })
            }

            val requestBody = jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url(WEBHOOK_URL)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                val success = response.isSuccessful
                Log.d("AppsScriptService", "Sync action $action success: $success code: ${response.code}")
                success
            }
        } catch (e: Exception) {
            Log.e("AppsScriptService", "Sync action $action failed", e)
            false
        }
    }

    suspend fun uploadPhoto(
        fileName: String,
        mimeType: String,
        base64Data: String,
        user: UserProfile
    ): String? = withContext(Dispatchers.IO) {
        try {
            val jsonBody = JSONObject().apply {
                put("action", "UPLOAD_PHOTO")
                put("payload", JSONObject().apply {
                    put("fileName", fileName)
                    put("mimeType", mimeType)
                    put("base64Data", base64Data)
                })
                put("user", JSONObject().apply {
                    put("fullName", user.fullName)
                    put("email", user.email)
                    put("role", user.role)
                    put("hospitalLocation", user.hospitalLocation)
                })
            }

            val requestBody = jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url(WEBHOOK_URL)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyString = response.body?.string() ?: ""
                    val json = JSONObject(bodyString)
                    // Expecting url or fileUrl in response
                    val url = json.optString("url", "").ifEmpty { json.optString("fileUrl", "") }
                    if (url.isNotEmpty()) return@withContext url
                }
            }
            null
        } catch (e: Exception) {
            Log.e("AppsScriptService", "Photo upload failed", e)
            null
        }
    }
}
