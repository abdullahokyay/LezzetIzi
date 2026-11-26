package com.example.lezzet_izi.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.lezzet_izi.data.local.*
import com.example.lezzet_izi.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.lezzet_izi.data.repository.PlaceRepository

@OptIn(ExperimentalCoroutinesApi::class)
class PlaceViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getDatabase(application).placeDao()
    private val repository = PlaceRepository(dao)

    val currentUserId: String
        get() = repository.currentUserId

    private val _selectedCategory = MutableStateFlow("Tümü")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedStatus = MutableStateFlow("ALL")
    val selectedStatus: StateFlow<String> = _selectedStatus.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val myPlaces: StateFlow<List<PlaceEntity>> = combine(
        _selectedCategory,
        _selectedStatus,
        _searchQuery
    ) { cat, status, query ->
        Triple(cat, status, query)
    }.flatMapLatest { (cat, status, query) ->
        repository.getMyPlaces(cat, status).map { list ->
            if (query.isBlank()) list
            else list.filter {
                it.placeName.contains(query, ignoreCase = true) ||
                        it.district.contains(query, ignoreCase = true) ||
                        it.favoriteDish.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val publicFeed: StateFlow<List<PublicPlace>> = combine(
        repository.getPublicFeed(),
        _selectedCategory,
        _searchQuery
    ) { list, cat, query ->
        list.filter { post ->
            val matchesCat = (cat == "Tümü" || post.category == cat)
            val matchesQuery = query.isBlank() ||
                    post.placeName.contains(query, ignoreCase = true) ||
                    post.district.contains(query, ignoreCase = true) ||
                    post.favoriteDish.contains(query, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun selectStatus(status: String) {
        _selectedStatus.value = status
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun addNewPlace(
        placeName: String,
        district: String,
        category: String,
        rating: Float,
        priceLevel: String,
        favoriteDish: String,
        note: String,
        imageUris: List<Uri>,
        status: String,
        shareToFeed: Boolean
    ) {
        viewModelScope.launch {
            val encodedImages = withContext(Dispatchers.IO) {
                val base64List = imageUris.take(4).mapNotNull { uri ->
                    ImageUtils.uriToCompressedBase64(getApplication(), uri)
                }
                ImageUtils.encodeImageList(base64List)
            }

            val newPlace = PlaceEntity(
                userId = repository.currentUserId,
                placeName = placeName,
                district = district,
                category = category,
                rating = rating,
                priceLevel = priceLevel,
                favoriteDish = favoriteDish,
                note = note,
                imageUri = encodedImages.ifBlank { null },
                status = status
            )
            repository.addPlace(newPlace, shareToFeed)
        }
    }

    val savedRemoteIds: StateFlow<Set<String>> = flow { emit(Unit) }
        .flatMapLatest { repository.getSavedRemoteIds() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun saveFeedItemToRoom(publicPlace: PublicPlace) {
        viewModelScope.launch {
            repository.toggleSaveFromFeed(publicPlace)
        }
    }

    fun toggleLikePost(post: PublicPlace) {
        viewModelScope.launch {
            try {
                repository.toggleLike(post)
            } catch (_: Exception) {
            }
        }
    }

    fun deletePublicPost(postId: String) {
        viewModelScope.launch {
            try {
                repository.deletePublicPost(postId)
            } catch (_: Exception) {
            }
        }
    }

    fun getCommentsFlow(postId: String): Flow<List<PlaceComment>> {
        return repository.getComments(postId)
    }

    fun sendComment(postId: String, text: String) {
        viewModelScope.launch {
            try {
                repository.addComment(postId, text)
            } catch (_: Exception) {
            }
        }
    }

    fun deletePlace(place: PlaceEntity) {
        viewModelScope.launch {
            repository.deletePlace(place)
        }
    }
    fun markPlaceAsVisited(place: PlaceEntity) {
        viewModelScope.launch {
            repository.markPlaceAsVisited(place.id)
        }
    }

    fun updateExistingPlace(
        originalPlace: PlaceEntity,
        placeName: String,
        district: String,
        category: String,
        rating: Float,
        priceLevel: String,
        favoriteDish: String,
        note: String,
        existingBase64Images: List<String>,
        newImageUris: List<Uri>,
        status: String
    ) {
        viewModelScope.launch {
            val encodedImages = withContext(Dispatchers.IO) {
                val remainingSlots = (4 - existingBase64Images.size).coerceAtLeast(0)
                val newBase64List = newImageUris.take(remainingSlots).mapNotNull { uri ->
                    ImageUtils.uriToCompressedBase64(getApplication(), uri)
                }
                val combined = (existingBase64Images + newBase64List).take(4)
                ImageUtils.encodeImageList(combined)
            }

            val updatedPlace = originalPlace.copy(
                placeName = placeName.trim(),
                district = district.trim(),
                category = category,
                rating = rating,
                priceLevel = priceLevel,
                favoriteDish = favoriteDish.trim(),
                note = note.trim(),
                imageUri = encodedImages.ifBlank { null },
                status = status
            )
            repository.updatePlace(updatedPlace)
        }
    }

}