package com.adam.adsdk

import android.content.Context

object ImageAds {
    @Volatile private var initialized = false

    internal lateinit var baseUrl: String
        private set

    internal lateinit var appId: String
        private set

    fun initialize(context: Context, baseUrl: String, appId: String) {
        // context reserved for future (prefs, identifiers, etc.)
        this.baseUrl = baseUrl.trimEnd('/')
        this.appId = appId
        initialized = true
    }

    internal fun ensureInitialized() {
        check(initialized) {
            "ImageAds is not initialized. Call ImageAds.initialize(context, baseUrl, appId) first."
        }
    }
}
