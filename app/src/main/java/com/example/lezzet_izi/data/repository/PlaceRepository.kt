package com.example.lezzet_izi.data.local

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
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
                    "imageBase64" to (place.imageUri ?: ""),
                    "likedBy" to emptyList<String>(),
                    "createdAt" to System.currentTimeMillis()
                )
                val docRef = firestore.collection("public_places").add(postMap).await()
                placeDao.markAsSynced(insertedId, docRef.id)
            } catch (e: Exception) {
                // İnternet yoksa sadece Room'da kalır (Offline-First)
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
            imageUri = publicPlace.imageBase64,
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
                    val rawLikedBy = doc.get("likedBy") as? List<*>
                    val likedByList = rawLikedBy?.mapNotNull { it as? String } ?: emptyList()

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
                        imageBase64 = doc.getString("imageBase64"),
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
                    close(error)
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
        val commentMap = hashMapOf(
            "authorName" to (auth.currentUser?.email?.substringBefore("@") ?: "Gurme"),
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
}