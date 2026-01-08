package com.adam.adsdk.network

import android.util.Log
import com.adam.adsdk.ImageAds
import com.adam.adsdk.model.AdDto
import com.google.gson.Gson
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder
import java.time.Duration

internal object ApiClient {

    private const val TAG = "ADS_SDK"

    private val client = OkHttpClient.Builder()
        .callTimeout(Duration.ofSeconds(10))
        .connectTimeout(Duration.ofSeconds(10))
        .readTimeout(Duration.ofSeconds(10))
        .writeTimeout(Duration.ofSeconds(10))
        .build()

    private val gson = Gson()

    fun fetchNextAd(placement: String, cb: (Result<AdDto?>) -> Unit) {
        ImageAds.ensureInitialized()

        val url = buildString {
            append(ImageAds.baseUrl)
            append("/v1/ads/next")
            append("?appId=")
            append(encode(ImageAds.appId))
            append("&placement=")
            append(encode(placement))
        }

        Log.d(TAG, "GET $url")

        val req = Request.Builder()
            .url(url)
            .get()
            .build()

        client.newCall(req).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e(TAG, "fetchNextAd failed: ${e.message}", e)
                cb(Result.failure(e))
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    Log.d(TAG, "fetchNextAd HTTP ${it.code}")

                    if (!it.isSuccessful) {
                        cb(Result.failure(IllegalStateException("HTTP ${it.code}")))
                        return
                    }

                    val body = it.body?.string()?.trim()
                    if (body.isNullOrEmpty() || body == "null") {
                        cb(Result.success(null))
                        return
                    }

                    try {
                        val ad = gson.fromJson(body, AdDto::class.java)
                        cb(Result.success(ad))
                    } catch (t: Throwable) {
                        Log.e(TAG, "fetchNextAd parse failed: ${t.message}", t)
                        cb(Result.failure(t))
                    }
                }
            }
        })
    }

    fun postEvent(jsonBody: String, cb: (Result<Unit>) -> Unit) {
        ImageAds.ensureInitialized()

        val url = ImageAds.baseUrl + "/v1/events"
        Log.d(TAG, "POST $url body=$jsonBody")

        val body = jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType())

        val req = Request.Builder()
            .url(url)
            .post(body)
            .build()

        client.newCall(req).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e(TAG, "postEvent failed: ${e.message}", e)
                cb(Result.failure(e))
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    Log.d(TAG, "postEvent HTTP ${it.code}")

                    if (!it.isSuccessful) {
                        cb(Result.failure(IllegalStateException("HTTP ${it.code}")))
                        return
                    }
                    cb(Result.success(Unit))
                }
            }
        })
    }

    private fun encode(s: String): String =
        URLEncoder.encode(s, Charsets.UTF_8.name())
}
