package com.example.data

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiService {
  private val client = OkHttpClient.Builder()
    .connectTimeout(30, TimeUnit.SECONDS)
    .readTimeout(30, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)
    .build()

  suspend fun generateContent(prompt: String): String = withContext(Dispatchers.IO) {
    val apiKey = BuildConfig.GEMINI_API_KEY
    if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
      Log.w("GeminiService", "API Key is empty or placeholder!")
      return@withContext "Error: API Key is not configured in Secrets. Please add GEMINI_API_KEY."
    }

    try {
      val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
      
      // Build JSON body
      val json = JSONObject().apply {
        put("contents", JSONArray().apply {
          put(JSONObject().apply {
            put("parts", JSONArray().apply {
              put(JSONObject().apply {
                put("text", prompt)
              })
            })
          })
        })
      }

      val requestBody = json.toString().toRequestBody("application/json".toMediaType())
      val request = Request.Builder()
        .url(url)
        .post(requestBody)
        .build()

      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          val errBody = response.body?.string() ?: ""
          Log.e("GeminiService", "Request failed: ${response.code} - $errBody")
          return@withContext "Failed to generate content: Status ${response.code}"
        }

        val responseBodyStr = response.body?.string() ?: ""
        val responseJson = JSONObject(responseBodyStr)
        val candidates = responseJson.optJSONArray("candidates")
        if (candidates != null && candidates.length() > 0) {
          val firstCandidate = candidates.getJSONObject(0)
          val content = firstCandidate.optJSONObject("content")
          if (content != null) {
            val parts = content.optJSONArray("parts")
            if (parts != null && parts.length() > 0) {
              return@withContext parts.getJSONObject(0).optString("text")
            }
          }
        }
        return@withContext "No response content from Gemini."
      }
    } catch (e: Exception) {
      Log.e("GeminiService", "API exception", e)
      return@withContext "Network error: ${e.localizedMessage}"
    }
  }
}
