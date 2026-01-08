package com.adam.adsdk.model

data class AdDto(
    val adId: String,
    val imageUrl: String,
    val clickUrl: String? = null
)
