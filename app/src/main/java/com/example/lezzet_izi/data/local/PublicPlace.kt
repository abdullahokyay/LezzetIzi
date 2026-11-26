package com.example.lezzet_izi.data.local

data class PublicPlace(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val placeName: String = "",
    val district: String = "",
    val category: String = "",
    val rating: Float = 5.0f,
    val priceLevel: String = "₺₺",
    val favoriteDish: String = "",
    val note: String = "",
    val imageBase64: String? = null,
    val imagesBase64: List<String> = emptyList(),
    val likedBy: List<String> = emptyList()
)
data class PlaceComment(
    val id: String = "",
    val authorName: String = "",
    val text: String = "",
    val createdAt: Long = 0L
)