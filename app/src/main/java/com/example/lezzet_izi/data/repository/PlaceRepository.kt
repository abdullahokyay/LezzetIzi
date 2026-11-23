package com.example.lezzet_izi.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.example.lezzet_izi.data.local.PlaceDao
import com.example.lezzet_izi.data.local.PlaceEntity
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class PublicPlace(
    val id: String = "",
    val authorName: String = "",
    val placeName: String = "",
    val district: String = "",
    val category: String = "",
    val rating: Float = 5f,
    val priceLevel: String = "₺₺",
    val favoriteDish: String = "",
    val note: String = "",
    val likesCount: Int = 0
)

class PlaceRepository(
    private val placeDao: PlaceDao,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    val currentUserId: String
        get() = auth.currentUser?.uid ?: "guest"

    fun getMyPlaces(category: String, status: String): Flow<List<PlaceEntity>> {
        return placeDao.getFilteredPlaces(currentUserId, category, status)
    }

    suspend fun addPlace(place: PlaceEntity, shareToFeed: Boolean) {
        val myPlace = place.copy(userId = currentUserId)
        val insertedId = placeDao.insertPlace(myPlace).toInt()

        if (shareToFeed) {
            try {
                val postMap = hashMapOf(
                    "authorId" to currentUserId,
                    "authorName" to (auth.currentUser?.email?.substringBefore("@") ?: "Gurme"),
                    "placeName" to place.placeName,
                    "district" to place.district,
                    "category" to place.category,
                    "rating" to place.rating,
                    "priceLevel" to place.priceLevel,
                    "favoriteDish" to place.favoriteDish,
                    "note" to place.note,
                    "likesCount" to 0,
                    "createdAt" to System.currentTimeMillis()
                )
                val docRef = firestore.collection("public_places").add(postMap).await()
                placeDao.markAsSynced(insertedId, docRef.id)
            } catch (e: Exception) {
            }
        }
    }

    suspend fun saveFromFeedToMyRoom(publicPlace: PublicPlace) {
        val entity = PlaceEntity(
            remoteId = publicPlace.id,
            userId = currentUserId,
            placeName = publicPlace.placeName,
            district = publicPlace.district,
            category = publicPlace.category,
            rating = publicPlace.rating,
            priceLevel = publicPlace.priceLevel,
            favoriteDish = publicPlace.favoriteDish,
            note = publicPlace.note,
            imageUri = null,
            status = "WISHLIST",
            isSynced = true
        )
        placeDao.insertPlace(entity)
    }

    fun getPublicFeed(): Flow<List<PublicPlace>> = callbackFlow {
        val listener = firestore.collection("public_places")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    PublicPlace(
                        id = doc.id,
                        authorName = doc.getString("authorName") ?: "Anonim",
                        placeName = doc.getString("placeName") ?: "",
                        district = doc.getString("district") ?: "",
                        category = doc.getString("category") ?: "Kahve",
                        rating = (doc.getDouble("rating") ?: 5.0).toFloat(),
                        priceLevel = doc.getString("priceLevel") ?: "₺₺",
                        favoriteDish = doc.getString("favoriteDish") ?: "",
                        note = doc.getString("note") ?: "",
                        likesCount = (doc.getLong("likesCount") ?: 0L).toInt()
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun likePost(postId: String, currentLikes: Int) {
        firestore.collection("public_places").document(postId)
            .update("likesCount", currentLikes + 1)
    }

    suspend fun deletePlace(place: PlaceEntity) {
        placeDao.deletePlace(place)
    }
}