package com.example.lezzet_izi.data.repository

import com.example.lezzet_izi.data.local.PlaceComment
import com.example.lezzet_izi.data.local.PlaceDao
import com.example.lezzet_izi.data.local.PlaceEntity
import com.example.lezzet_izi.data.local.PublicPlace
import com.example.lezzet_izi.util.ImageUtils
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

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
                val imageList = ImageUtils.decodeImageList(place.imageUri)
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
                    "imageBase64" to (imageList.firstOrNull() ?: ""),
                    "imagesBase64" to imageList,
                    "likedBy" to emptyList<String>(),
                    "createdAt" to System.currentTimeMillis()
                )
                val docRef = firestore.collection("public_places").add(postMap).await()
                placeDao.markAsSynced(insertedId, docRef.id)
            } catch (e: Exception) {
            }
        }
    }

    fun getSavedRemoteIds(): Flow<Set<String>> {
        return placeDao.getSavedRemoteIds(currentUserId).map { it.toSet() }
    }

    suspend fun toggleSaveFromFeed(publicPlace: PublicPlace): Boolean {
        return if (placeDao.isRemotePlaceSaved(currentUserId, publicPlace.id)) {
            placeDao.deleteByRemoteId(currentUserId, publicPlace.id)
            false
        } else {
            val combinedImages = if (publicPlace.imagesBase64.isNotEmpty()) {
                ImageUtils.encodeImageList(publicPlace.imagesBase64)
            } else {
                publicPlace.imageBase64
            }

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
                imageUri = combinedImages,
                status = "WISHLIST",
                isSynced = true
            )
            placeDao.insertPlace(entity)
            true
        }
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
                    val rawLikedBy = doc.get("likedBy") as? List<*>
                    val likedByList = rawLikedBy?.mapNotNull { it as? String } ?: emptyList()

                    val rawImages = doc.get("imagesBase64") as? List<*>
                    val parsedImages = rawImages?.mapNotNull { it as? String }?.filter { it.isNotBlank() } ?: emptyList()
                    val singleFallback = doc.getString("imageBase64")
                    val finalImages = parsedImages.ifEmpty {
                        if (!singleFallback.isNullOrBlank()) listOf(singleFallback) else emptyList()
                    }

                    PublicPlace(
                        id = doc.id,
                        authorId = doc.getString("authorId") ?: "",
                        authorName = doc.getString("authorName") ?: "Anonim",
                        placeName = doc.getString("placeName") ?: "",
                        district = doc.getString("district") ?: "",
                        category = doc.getString("category") ?: "Kahve",
                        rating = (doc.getDouble("rating") ?: 5.0).toFloat(),
                        priceLevel = doc.getString("priceLevel") ?: "₺₺",
                        favoriteDish = doc.getString("favoriteDish") ?: "",
                        note = doc.getString("note") ?: "",
                        imageBase64 = finalImages.firstOrNull(),
                        imagesBase64 = finalImages,
                        likedBy = likedByList
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun toggleLike(post: PublicPlace) {
        val docRef = firestore.collection("public_places").document(post.id)
        if (post.likedBy.contains(currentUserId)) {
            docRef.update("likedBy", FieldValue.arrayRemove(currentUserId)).await()
        } else {
            docRef.update("likedBy", FieldValue.arrayUnion(currentUserId)).await()
        }
    }

    suspend fun deletePublicPost(postId: String) {
        firestore.collection("public_places").document(postId).delete().await()
    }

    fun getComments(postId: String): Flow<List<PlaceComment>> = callbackFlow {
        val listener = firestore.collection("public_places")
            .document(postId)
            .collection("comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    close()
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    PlaceComment(
                        id = doc.id,
                        authorName = doc.getString("authorName") ?: "Gurme",
                        text = doc.getString("text") ?: "",
                        createdAt = doc.getLong("createdAt") ?: 0L
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun addComment(postId: String, text: String) {
        if (text.isBlank()) return
        val user = auth.currentUser ?: return
        val commentMap = hashMapOf(
            "authorId" to user.uid,
            "authorName" to (user.email?.substringBefore("@") ?: "Gurme"),
            "text" to text.trim(),
            "createdAt" to System.currentTimeMillis()
        )
        firestore.collection("public_places")
            .document(postId)
            .collection("comments")
            .add(commentMap)
            .await()
    }

    suspend fun deletePlace(place: PlaceEntity) {
        placeDao.deletePlace(place)
    }

    suspend fun markPlaceAsVisited(placeId: Int) {
        placeDao.markAsVisited(placeId)
    }

    suspend fun updatePlace(place: PlaceEntity) {
        placeDao.updatePlace(place)

        if (place.isSynced && !place.remoteId.isNullOrBlank()) {
            try {
                val imageList = ImageUtils.decodeImageList(place.imageUri)
                val updates = hashMapOf<String, Any>(
                    "placeName" to place.placeName,
                    "district" to place.district,
                    "category" to place.category,
                    "rating" to place.rating,
                    "priceLevel" to place.priceLevel,
                    "favoriteDish" to place.favoriteDish,
                    "note" to place.note,
                    "imageBase64" to (imageList.firstOrNull() ?: ""),
                    "imagesBase64" to imageList
                )
                firestore.collection("public_places")
                    .document(place.remoteId)
                    .update(updates)
                    .await()
            } catch (_: Exception) {
            }
        }
    }
}