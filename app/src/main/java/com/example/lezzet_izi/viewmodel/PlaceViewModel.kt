package com.example.lezzet_izi.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.lezzet_izi.data.local.AppDatabase
import com.example.lezzet_izi.data.local.PlaceEntity
import com.example.lezzet_izi.data.repository.PlaceRepository
import com.example.lezzet_izi.data.repository.PublicPlace
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class PlaceViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getDatabase(application).placeDao()
    private val repository = PlaceRepository(dao)

    private val _selectedCategory = MutableStateFlow("Tümü")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedStatus = MutableStateFlow("ALL")
    val selectedStatus: StateFlow<String> = _selectedStatus.asStateFlow()

    val myPlaces: StateFlow<List<PlaceEntity>> = combine(_selectedCategory, _selectedStatus) { cat, status ->
        Pair(cat, status)
    }.flatMapLatest { (cat, status) ->
        repository.getMyPlaces(cat, status)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val publicFeed: StateFlow<List<PublicPlace>> = combine(
        repository.getPublicFeed(),
        _selectedCategory
    ) { list, cat ->
        if (cat == "Tümü") list else list.filter { it.category == cat }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun selectStatus(status: String) {
        _selectedStatus.value = status
    }

    fun addNewPlace(
        placeName: String,
        district: String,
        category: String,
        rating: Float,
        priceLevel: String,
        favoriteDish: String,
        note: String,
        imageUri: String?,
        status: String,
        shareToFeed: Boolean
    ) {
        viewModelScope.launch {
            val newPlace = PlaceEntity(
                userId = repository.currentUserId,
                placeName = placeName,
                district = district,
                category = category,
                rating = rating,
                priceLevel = priceLevel,
                favoriteDish = favoriteDish,
                note = note,
                imageUri = imageUri,
                status = status
            )
            repository.addPlace(newPlace, shareToFeed)
        }
    }

    fun saveFeedItemToRoom(publicPlace: PublicPlace) {
        viewModelScope.launch {
            repository.saveFromFeedToMyRoom(publicPlace)
        }
    }

    fun likeFeedPost(post: PublicPlace) {
        viewModelScope.launch {
            repository.likePost(post.id, post.likesCount)
        }
    }

    fun deletePlace(place: PlaceEntity) {
        viewModelScope.launch {
            repository.deletePlace(place)
        }
    }
}