package com.adam.adsdk

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.util.AttributeSet
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ProgressBar
import androidx.core.view.isVisible
import com.adam.adsdk.model.AdDto
import com.adam.adsdk.network.ApiClient
import com.adam.adsdk.tracking.EventTracker
import com.bumptech.glide.Glide


class ImageAdView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private val imageView = ImageView(context).apply {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        adjustViewBounds = true
        scaleType = ImageView.ScaleType.CENTER_CROP
        isClickable = true
    }

    private val progress = ProgressBar(context).apply {
        isIndeterminate = true
        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            gravity = android.view.Gravity.CENTER
        }
    }

    private var placement: String = "default"
    private var autoLoad: Boolean = true

    private var currentAd: AdDto? = null
    private var impressionSentForAdId: String? = null

    init {
        addView(imageView)
        addView(progress)

        if (attrs != null) {
            val a = context.obtainStyledAttributes(attrs, R.styleable.ImageAdView)
            placement = a.getString(R.styleable.ImageAdView_placement) ?: "default"
            autoLoad = a.getBoolean(R.styleable.ImageAdView_autoLoad, true)
            a.recycle()
        }

        imageView.setOnClickListener {
            val ad = currentAd ?: return@setOnClickListener
            EventTracker.trackClick(context, ad.adId)

            val url = ad.clickUrl ?: return@setOnClickListener
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (autoLoad) load()
        viewTreeObserver.addOnScrollChangedListener(scrollListener)
        addOnLayoutChangeListener(layoutListener)
        post { maybeSendImpression() }
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnScrollChangedListener(scrollListener)
        removeOnLayoutChangeListener(layoutListener)
        super.onDetachedFromWindow()
    }

    fun setPlacement(value: String) {
        placement = value
    }

    fun load() {
        ImageAds.ensureInitialized()

        progress.isVisible = true

        ApiClient.fetchNextAd(placement) { result ->
            post {
                val ad = result.getOrNull()

                if (ad != null) {
                    // API הצליח והחזיר מודעה
                    showAd(ad)
                    return@post
                }

                // API נכשל / אין מודעה -> Debug fallback
                val debugAd = AdDto(
                    adId = "debug-ad",
                    imageUrl = "https://picsum.photos/900/300",
                    clickUrl = "https://example.com"
                )
                showAd(debugAd)
            }
        }
    }

    private fun showAd(ad: AdDto) {
        progress.isVisible = false
        currentAd = ad
        impressionSentForAdId = null

        Glide.with(context)
            .load(ad.imageUrl)
            .into(imageView)

        post { maybeSendImpression() }
    }



    private val scrollListener = ViewTreeObserver.OnScrollChangedListener {
        maybeSendImpression()
    }

    private val layoutListener = OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
        maybeSendImpression()
    }

    private fun maybeSendImpression() {
        val ad = currentAd ?: return
        if (impressionSentForAdId == ad.adId) return
        if (!isActuallyVisibleEnough()) return

        impressionSentForAdId = ad.adId
        EventTracker.trackImpression(context, ad.adId)
    }

    private fun isActuallyVisibleEnough(): Boolean {
        if (!isShown) return false
        val rect = Rect()
        val visible = getGlobalVisibleRect(rect)
        if (!visible) return false

        // Visible area threshold: at least 50% of view height
        val visibleHeight = rect.height()
        val totalHeight = height.takeIf { it > 0 } ?: return false
        return visibleHeight >= (totalHeight / 2)
    }
}
