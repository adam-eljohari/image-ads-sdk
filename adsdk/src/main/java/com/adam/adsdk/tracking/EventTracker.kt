package com.adam.adsdk.tracking

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import com.adam.adsdk.ImageAds
import com.adam.adsdk.network.ApiClient
import com.google.gson.Gson

internal object EventTracker {
    private val gson = Gson()

    fun trackImpression(context: Context, adId: String) {
        send(context, adId, "impression")
    }

    fun trackClick(context: Context, adId: String) {
        send(context, adId, "click")
    }

    @SuppressLint("HardwareIds")
    private fun send(context: Context, adId: String, type: String) {
        ImageAds.ensureInitialized()

        val deviceId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        ) ?: "unknown"

        val payload = mapOf(
            "appId" to ImageAds.appId,
            "adId" to adId,
            "type" to type,
            "ts" to System.currentTimeMillis(),
            "deviceId" to deviceId
        )

        ApiClient.postEvent(gson.toJson(payload)) { _ ->
            // MVP: ignore failures; later add retry/queue
        }
    }
}
