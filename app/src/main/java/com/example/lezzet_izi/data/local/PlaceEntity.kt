package com.example.lezzet_izi.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "places")
data class PlaceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val remoteId: String? = null,
    val userId: String,
    val placeName: String,
    val district: String,
    val category: String,
    val rating: Float,
    val priceLevel: String,
    val favoriteDish: String,
    val note: String,
    val imageUri: String?,
    val status: String,
    val isSynced: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)