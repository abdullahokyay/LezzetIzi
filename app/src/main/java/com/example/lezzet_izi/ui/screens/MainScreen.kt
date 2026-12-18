package com.example.lezzet_izi.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.lezzet_izi.data.local.PlaceEntity
import com.example.lezzet_izi.data.local.PublicPlace
import com.example.lezzet_izi.util.ImageUtils
import com.example.lezzet_izi.util.LocationUtils
import com.example.lezzet_izi.viewmodel.AuthViewModel
import com.example.lezzet_izi.viewmodel.PlaceViewModel
import com.google.firebase.auth.FirebaseAuth
import java.io.File
import kotlinx.coroutines.launch

val PLACE_CATEGORIES = listOf(
    "Kahve",
    "Tatlı",
    "Sokak Lezzeti",
    "Restoran",
    "Kahvaltı",
    "Fast Food",
    "Esnaf Lokantası"
)

data class PriceOption(
    val code: String,
    val label: String,
    val containerColor: Color,
    val contentColor: Color
)

val PRICE_OPTIONS = listOf(
    PriceOption("₺", "₺ • Uygun", Color(0xFFD1FAE5), Color(0xFF065F46)),
    PriceOption("₺₺", "₺₺ • Orta", Color(0xFFFEF3C7), Color(0xFFB45309)),
    PriceOption("₺₺₺", "₺₺₺ • Pahalı", Color(0xFFFEE2E2), Color(0xFF991B1B)),
    PriceOption("₺₺₺₺", "₺₺₺₺ • Lüks", Color(0xFFF3E8FF), Color(0xFF6B21A8))
)

enum class SortOption(val label: String) {
    NEWEST("En Yeni"),
    RATING("En Yüksek Puan"),
    PRICE("En Uygun Fiyat"),
    MOST_LIKED("En Çok Beğeni")
}

fun getPriceOption(priceLevel: String): PriceOption {
    return PRICE_OPTIONS.find { it.code == priceLevel }
        ?: PriceOption(priceLevel, priceLevel, Color(0xFFFFFBEB), Color(0xFFB45309))
}

fun getCategoryIcon(category: String): ImageVector {
    return when (category) {
        "Tümü" -> Icons.Default.Apps
        "Kahve" -> Icons.Default.LocalCafe
        "Tatlı" -> Icons.Default.Cake
        "Sokak Lezzeti" -> Icons.Default.Fastfood
        "Restoran" -> Icons.Default.Restaurant
        "Kahvaltı" -> Icons.Default.FreeBreakfast
        "Fast Food" -> Icons.Default.LunchDining
        "Esnaf Lokantası" -> Icons.Default.SoupKitchen
        else -> Icons.Default.RestaurantMenu
    }
}

private fun createCameraImageUri(context: Context): Uri {
    val imageFile = File.createTempFile("lezzet_${System.currentTimeMillis()}", ".jpg", context.cacheDir)
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        imageFile
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    placeViewModel: PlaceViewModel,
    authViewModel: AuthViewModel
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddSheet by remember { mutableStateOf(false) }
    var editingPlace by remember { mutableStateOf<PlaceEntity?>(null) }
    var activeCommentPost by remember { mutableStateOf<PublicPlace?>(null) }
    var previewImages by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }
    var selectedProfileUser by remember { mutableStateOf<Pair<String, String>?>(null) }
    var selectedSort by remember { mutableStateOf(SortOption.NEWEST) }
    var showSortMenu by remember { mutableStateOf(false) }

    val selectedCategory by placeViewModel.selectedCategory.collectAsState()
    val selectedStatus by placeViewModel.selectedStatus.collectAsState()
    val searchQuery by placeViewModel.searchQuery.collectAsState()
    val publicFeed by placeViewModel.publicFeed.collectAsState()
    val myPlaces by placeViewModel.myPlaces.collectAsState()
    val savedRemoteIds by placeViewModel.savedRemoteIds.collectAsState()

    val sortedPublicFeed = remember(publicFeed, selectedSort) {
        when (selectedSort) {
            SortOption.NEWEST -> publicFeed
            SortOption.RATING -> publicFeed.sortedByDescending { it.rating }
            SortOption.PRICE -> publicFeed.sortedBy { it.priceLevel.length }
            SortOption.MOST_LIKED -> publicFeed.sortedByDescending { it.likedBy.size }
        }
    }

    val sortedMyPlaces = remember(myPlaces, selectedSort) {
        when (selectedSort) {
            SortOption.NEWEST, SortOption.MOST_LIKED -> myPlaces
            SortOption.RATING -> myPlaces.sortedByDescending { it.rating }
            SortOption.PRICE -> myPlaces.sortedBy { it.priceLevel.length }
        }
    }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val colors = MaterialTheme.colorScheme
    val amber = colors.secondary
    val categories = listOf("Tümü") + PLACE_CATEGORIES

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CompactBrandHeader(
                selectedTab = selectedTab,
                onProfileClick = {
                    selectedTab = 2
                    placeViewModel.selectCategory("Tümü")
                    placeViewModel.selectStatus("ALL")
                    placeViewModel.updateSearchQuery("")
                },
                onLogout = { authViewModel.logout() }
            )
        },
        floatingActionButton = {
            if (selectedTab != 2) {
                ExtendedFloatingActionButton(
                    onClick = { showAddSheet = true },
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                    shape = RoundedCornerShape(18.dp),
                    elevation = FloatingActionButtonDefaults.elevation(6.dp),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = if (colors.primary == Color(0xFFFBBF24)) colors.onPrimary else Color(0xFFFBBF24)
                        )
                    },
                    text = { Text("Mekan Ekle", fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                )
            }
        },
        bottomBar = {
            Surface(
                color = colors.surface,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, colors.outline)
            ) {
                NavigationBar(
                    containerColor = colors.surface,
                    tonalElevation = 0.dp,
                    modifier = Modifier.height(68.dp)
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Explore, contentDescription = null) },
                        label = { Text("Keşfet", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.onPrimaryContainer,
                            selectedTextColor = colors.onSurface,
                            unselectedIconColor = colors.onSurfaceVariant,
                            unselectedTextColor = colors.onSurfaceVariant,
                            indicatorColor = colors.primaryContainer
                        )
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null) },
                        label = { Text("Defterim", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.onPrimaryContainer,
                            selectedTextColor = colors.onSurface,
                            unselectedIconColor = colors.onSurfaceVariant,
                            unselectedTextColor = colors.onSurfaceVariant,
                            indicatorColor = colors.primaryContainer
                        )
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = {
                            selectedTab = 2
                            placeViewModel.selectCategory("Tümü")
                            placeViewModel.selectStatus("ALL")
                            placeViewModel.updateSearchQuery("")
                        },
                        icon = { Icon(Icons.Default.Person, contentDescription = null) },
                        label = { Text("Profil", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.onPrimaryContainer,
                            selectedTextColor = colors.onSurface,
                            unselectedIconColor = colors.onSurfaceVariant,
                            unselectedTextColor = colors.onSurfaceVariant,
                            indicatorColor = colors.primaryContainer
                        )
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (selectedTab != 2) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    TextField(
                        value = searchQuery,
                        onValueChange = { placeViewModel.updateSearchQuery(it) },
                        placeholder = {
                            Text(
                                text = "Mekan, semt veya lezzet ara...",
                                fontSize = 13.sp,
                                color = colors.onSurfaceVariant
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = amber,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { placeViewModel.updateSearchQuery("") },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Temizle",
                                            tint = colors.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Box {
                                    IconButton(
                                        onClick = { showSortMenu = true },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Sort,
                                            contentDescription = "Sırala",
                                            tint = if (selectedSort == SortOption.NEWEST) colors.onSurfaceVariant else amber,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false },
                                        modifier = Modifier.background(colors.surface)
                                    ) {
                                        val options = if (selectedTab == 0) {
                                            SortOption.entries
                                        } else {
                                            SortOption.entries.filter { it != SortOption.MOST_LIKED }
                                        }
                                        options.forEach { option ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = option.label,
                                                        fontWeight = if (selectedSort == option) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (selectedSort == option) amber else colors.onSurface
                                                    )
                                                },
                                                leadingIcon = {
                                                    if (selectedSort == option) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            tint = amber,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    selectedSort = option
                                                    showSortMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = colors.surface,
                            unfocusedContainerColor = colors.surface,
                            focusedTextColor = colors.onSurface,
                            unfocusedTextColor = colors.onSurface,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    )
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { category ->
                        val isSelected = selectedCategory == category
                        FilterChip(
                            selected = isSelected,
                            onClick = { placeViewModel.selectCategory(category) },
                            leadingIcon = {
                                Icon(
                                    imageVector = getCategoryIcon(category),
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = if (isSelected) colors.onPrimary else amber
                                )
                            },
                            label = {
                                Text(
                                    text = category,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.surface,
                                labelColor = colors.onSurface,
                                selectedContainerColor = colors.primary,
                                selectedLabelColor = colors.onPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = colors.outline
                            )
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    if (sortedPublicFeed.isEmpty()) {
                        EmptyStateBox(
                            icon = Icons.Default.Explore,
                            title = "Keşfet Akışı Şu An Sakin",
                            message = "Eşleşen paylaşım bulunamadı. Sağ alttaki 'Mekan Ekle' butonundan ilk önerini paylaş!"
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(sortedPublicFeed, key = { it.id }) { post ->
                                val isLiked = post.likedBy.contains(placeViewModel.currentUserId)
                                val isOwner = post.authorId == placeViewModel.currentUserId
                                val isSaved = savedRemoteIds.contains(post.id)

                                PublicFeedCard(
                                    post = post,
                                    isLiked = isLiked,
                                    isOwner = isOwner,
                                    isSaved = isSaved,
                                    onAuthorClick = {
                                        selectedProfileUser = post.authorId to post.authorName
                                    },
                                    onImageClick = { images, index ->
                                        previewImages = images to index
                                    },
                                    onOpenMaps = {
                                        LocationUtils.openInMaps(context, post.placeName, post.district)
                                    },
                                    onLike = { placeViewModel.toggleLikePost(post) },
                                    onCommentClick = { activeCommentPost = post },
                                    onDeletePost = {
                                        placeViewModel.deletePublicPost(post.id)
                                        scope.launch { snackbarHostState.showSnackbar("Gönderi keşfet akışından silindi.") }
                                    },
                                    onSaveToRoom = {
                                        val wasSaved = isSaved
                                        placeViewModel.saveFeedItemToRoom(post)
                                        scope.launch {
                                            val msg = if (wasSaved) {
                                                "'${post.placeName}' defterinden çıkarıldı."
                                            } else {
                                                "'${post.placeName}' defterine (Gidilecekler) eklendi!"
                                            }
                                            snackbarHostState.showSnackbar(msg)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                1 -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val statuses = listOf("ALL" to "Tümü", "VISITED" to "Gittiklerim", "WISHLIST" to "Gidilecekler")
                        statuses.forEach { (code, label) ->
                            val isSelected = selectedStatus == code
                            Surface(
                                onClick = { placeViewModel.selectStatus(code) },
                                shape = CircleShape,
                                color = if (isSelected) amber else colors.surface,
                                border = BorderStroke(1.dp, if (isSelected) amber else colors.outline)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    if (sortedMyPlaces.isEmpty()) {
                        EmptyStateBox(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            title = "Defterin Henüz Boş",
                            message = "Bu filtreye uygun mekan bulunamadı. Yeni mekan ekle veya Keşfet'ten beğendiklerini defterine kaydet!"
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(sortedMyPlaces, key = { it.id }) { place ->
                                MyRoomPlaceCard(
                                    place = place,
                                    onImageClick = { images, index ->
                                        previewImages = images to index
                                    },
                                    onOpenMaps = {
                                        LocationUtils.openInMaps(context, place.placeName, place.district)
                                    },
                                    onEdit = {
                                        editingPlace = place
                                    },
                                    onMarkVisited = {
                                        placeViewModel.markPlaceAsVisited(place)
                                        scope.launch {
                                            snackbarHostState.showSnackbar("'${place.placeName}' Gittiklerim listesine taşındı!")
                                        }
                                    },
                                    onDelete = {
                                        placeViewModel.deletePlace(place)
                                        scope.launch { snackbarHostState.showSnackbar("Mekan defterinden silindi.") }
                                    }
                                )
                            }
                        }
                    }
                }

                2 -> {
                    ProfileAndStatsScreen(
                        myPlaces = myPlaces,
                        publicFeed = publicFeed,
                        currentUserId = placeViewModel.currentUserId,
                        onLogout = { authViewModel.logout() }
                    )
                }
            }
        }

        if (showAddSheet) {
            AddPlaceBottomSheet(
                onDismiss = { showAddSheet = false },
                onSave = { name, district, cat, rating, price, dish, note, uris, status, share ->
                    placeViewModel.addNewPlace(name, district, cat, rating, price, dish, note, uris, status, share)
                    showAddSheet = false
                    scope.launch {
                        val msg = if (share) "Defterine kaydedildi ve Keşfet'te paylaşıldı!" else "Özel olarak defterine kaydedildi!"
                        snackbarHostState.showSnackbar(msg)
                    }
                }
            )
        }

        editingPlace?.let { targetPlace ->
            EditPlaceBottomSheet(
                place = targetPlace,
                onDismiss = { editingPlace = null },
                onUpdate = { name, district, cat, rating, price, dish, note, keptBase64, newUris, status ->
                    placeViewModel.updateExistingPlace(
                        originalPlace = targetPlace,
                        placeName = name,
                        district = district,
                        category = cat,
                        rating = rating,
                        priceLevel = price,
                        favoriteDish = dish,
                        note = note,
                        existingBase64Images = keptBase64,
                        newImageUris = newUris,
                        status = status
                    )
                    editingPlace = null
                    scope.launch {
                        snackbarHostState.showSnackbar("'${name}' bilgileri güncellendi!")
                    }
                }
            )
        }

        if (activeCommentPost != null) {
            CommentsBottomSheet(
                post = activeCommentPost!!,
                placeViewModel = placeViewModel,
                onDismiss = { activeCommentPost = null }
            )
        }

        previewImages?.let { (images, initialIndex) ->
            FullScreenImageDialog(
                base64List = images,
                initialPage = initialIndex,
                onDismiss = { previewImages = null }
            )
        }

        selectedProfileUser?.let { (authorId, authorName) ->
            UserProfileBottomSheet(
                authorId = authorId,
                authorName = authorName,
                publicFeed = publicFeed,
                currentUserId = placeViewModel.currentUserId,
                savedRemoteIds = savedRemoteIds,
                onDismiss = { selectedProfileUser = null },
                onImageClick = { images, index ->
                    previewImages = images to index
                },
                onOpenMaps = { name, district ->
                    LocationUtils.openInMaps(context, name, district)
                },
                onLike = { post -> placeViewModel.toggleLikePost(post) },
                onCommentClick = { post ->
                    selectedProfileUser = null
                    activeCommentPost = post
                },
                onDeletePost = { postId ->
                    placeViewModel.deletePublicPost(postId)
                    scope.launch { snackbarHostState.showSnackbar("Gönderi keşfet akışından silindi.") }
                },
                onSaveToRoom = { post ->
                    val wasSaved = savedRemoteIds.contains(post.id)
                    placeViewModel.saveFeedItemToRoom(post)
                    scope.launch {
                        val msg = if (wasSaved) {
                            "'${post.placeName}' defterinden çıkarıldı."
                        } else {
                            "'${post.placeName}' defterine (Gidilecekler) eklendi!"
                        }
                        snackbarHostState.showSnackbar(msg)
                    }
                }
            )
        }
    }
}

@Composable
fun CompactBrandHeader(
    selectedTab: Int,
    onProfileClick: () -> Unit,
    onLogout: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val amber = colors.secondary
    val subtitle = when (selectedTab) {
        0 -> "Topluluk Keşifleri"
        1 -> "Kişisel Lezzet Defterim"
        else -> "Gurme Profilim & İstatistikler"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.primary,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.LocalCafe,
                        contentDescription = null,
                        tint = if (colors.primary == Color(0xFFFBBF24)) colors.onPrimary else Color(0xFFFBBF24),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Lezzetİzi",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.onBackground,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(amber, CircleShape)
                    )
                }
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (selectedTab != 2) {
                Surface(
                    onClick = onProfileClick,
                    shape = CircleShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PersonOutline,
                            contentDescription = "Profil",
                            tint = colors.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Surface(
                onClick = onLogout,
                shape = CircleShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Çıkış Yap",
                        tint = colors.error,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EditorialHeroPlaceholder(
    category: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF2C1A12),
                    Color(0xFF4E342E),
                    Color(0xFF78350F)
                )
            )
        )
    ) {
        Icon(
            imageVector = getCategoryIcon(category),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.08f),
            modifier = Modifier
                .size(130.dp)
                .align(Alignment.CenterEnd)
                .offset(x = 16.dp, y = (-8).dp)
        )
    }
}

@Composable
fun OverlaidHeroInfo(
    placeName: String,
    district: String,
    category: String,
    rating: Float,
    priceOption: PriceOption,
    onOpenMaps: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.White.copy(alpha = 0.20f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = getCategoryIcon(category),
                        contentDescription = null,
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = category,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFFBBF24)
            ) {
                Text(
                    text = "★ $rating",
                    color = Color(0xFF2C1A12),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = priceOption.containerColor
            ) {
                Text(
                    text = priceOption.label,
                    color = priceOption.contentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = placeName,
            fontSize = 21.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 25.sp
        )

        if (district.isNotBlank()) {
            Spacer(modifier = Modifier.height(5.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onOpenMaps() }
                    .padding(vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Haritada Aç",
                    tint = Color(0xFFFCA5A5),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "$district • Yol Tarifi",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.90f),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun PublicFeedCard(
    post: PublicPlace,
    isLiked: Boolean,
    isOwner: Boolean,
    isSaved: Boolean,
    onAuthorClick: () -> Unit,
    onImageClick: (List<String>, Int) -> Unit,
    onOpenMaps: () -> Unit,
    onLike: () -> Unit,
    onCommentClick: () -> Unit,
    onDeletePost: () -> Unit,
    onSaveToRoom: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val images = remember(post.imagesBase64, post.imageBase64) {
        post.imagesBase64.ifEmpty {
            listOfNotNull(post.imageBase64).filter { it.isNotBlank() }
        }
    }
    val priceOption = remember(post.priceLevel) { getPriceOption(post.priceLevel) }
    val heroHeight = if (images.isNotEmpty()) 245.dp else 160.dp

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outline),
        elevation = CardDefaults.cardElevation(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroHeight)
            ) {
                if (images.isNotEmpty()) {
                    Base64ImageCarousel(
                        base64List = images,
                        contentDescription = post.placeName,
                        onImageClick = { index -> onImageClick(images, index) },
                        showPageBadge = false,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    EditorialHeroPlaceholder(
                        category = post.category,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.85f)
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onAuthorClick,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.52f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFD97706),
                                modifier = Modifier.size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = post.authorName.take(1).uppercase(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "@${post.authorName}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (images.size > 1) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.52f)
                            ) {
                                Text(
                                    text = "${images.size} Fotoğraf",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                        if (isOwner) {
                            IconButton(
                                onClick = onDeletePost,
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(Color.Black.copy(alpha = 0.52f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Paylaşımı Sil",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                OverlaidHeroInfo(
                    placeName = post.placeName,
                    district = post.district,
                    category = post.category,
                    rating = post.rating,
                    priceOption = priceOption,
                    onOpenMaps = onOpenMaps,
                    modifier = Modifier.align(Alignment.BottomStart)
                )
            }

            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                if (post.favoriteDish.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.primaryContainer,
                        border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.4f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestaurantMenu,
                                contentDescription = null,
                                tint = colors.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Öne Çıkan: ${post.favoriteDish}",
                                fontSize = 12.sp,
                                color = colors.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (post.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = post.note,
                        fontSize = 13.sp,
                        color = colors.onSurface,
                        lineHeight = 19.sp
                    )
                }

                if (post.favoriteDish.isNotBlank() || post.note.isNotBlank()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(top = 10.dp, bottom = 6.dp),
                        color = colors.outline
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onLike, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Icon(
                                imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = null,
                                tint = if (isLiked) Color(0xFFEF4444) else colors.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${post.likedBy.size}",
                                color = colors.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        TextButton(onClick = onCommentClick, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Icon(
                                imageVector = Icons.Default.ChatBubbleOutline,
                                contentDescription = null,
                                tint = colors.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Yorumlar",
                                color = colors.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = onSaveToRoom,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (isSaved) Color(0xFFD1FAE5) else colors.primaryContainer
                        )
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Default.BookmarkAdded else Icons.Default.BookmarkAdd,
                            contentDescription = null,
                            tint = if (isSaved) Color(0xFF065F46) else colors.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isSaved) "Defterde" else "Deftere Ekle",
                            color = if (isSaved) Color(0xFF065F46) else colors.onPrimaryContainer,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MyRoomPlaceCard(
    place: PlaceEntity,
    onImageClick: (List<String>, Int) -> Unit,
    onOpenMaps: () -> Unit,
    onEdit: () -> Unit,
    onMarkVisited: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val images = remember(place.imageUri) { ImageUtils.decodeImageList(place.imageUri) }
    val priceOption = remember(place.priceLevel) { getPriceOption(place.priceLevel) }
    val heroHeight = if (images.isNotEmpty()) 225.dp else 155.dp

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outline),
        elevation = CardDefaults.cardElevation(3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroHeight)
            ) {
                if (images.isNotEmpty()) {
                    Base64ImageCarousel(
                        base64List = images,
                        contentDescription = place.placeName,
                        onImageClick = { index -> onImageClick(images, index) },
                        showPageBadge = false,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    EditorialHeroPlaceholder(
                        category = place.category,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.85f)
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = if (place.status == "VISITED") Color(0xFF059669) else Color(0xFF4F46E5)
                        ) {
                            Text(
                                text = if (place.status == "VISITED") "✓ Gidildi" else "★ Gidilecek",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.52f)
                        ) {
                            Text(
                                text = if (place.isSynced) "🌍 Yayında" else "🔒 Özel",
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                fontSize = 11.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .size(30.dp)
                                .background(Color.Black.copy(alpha = 0.52f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Düzenle",
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(30.dp)
                                .background(Color.Black.copy(alpha = 0.52f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Sil",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                OverlaidHeroInfo(
                    placeName = place.placeName,
                    district = place.district,
                    category = place.category,
                    rating = place.rating,
                    priceOption = priceOption,
                    onOpenMaps = onOpenMaps,
                    modifier = Modifier.align(Alignment.BottomStart)
                )
            }

            if (place.favoriteDish.isNotBlank() || place.note.isNotBlank() || place.status == "WISHLIST") {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    if (place.favoriteDish.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.primaryContainer,
                            border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.4f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestaurantMenu,
                                    contentDescription = null,
                                    tint = colors.secondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Favori: ${place.favoriteDish}",
                                    fontSize = 12.sp,
                                    color = colors.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (place.note.isNotBlank()) {
                        if (place.favoriteDish.isNotBlank()) Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = place.note,
                            fontSize = 13.sp,
                            color = colors.onSurface,
                            lineHeight = 19.sp
                        )
                    }

                    if (place.status == "WISHLIST") {
                        Spacer(modifier = Modifier.height(10.dp))
                        FilledTonalButton(
                            onClick = onMarkVisited,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color(0xFFD1FAE5),
                                contentColor = Color(0xFF065F46)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Gittim Olarak İşaretle", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileAndStatsScreen(
    myPlaces: List<PlaceEntity>,
    publicFeed: List<PublicPlace>,
    currentUserId: String,
    onLogout: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val currentUser = remember { FirebaseAuth.getInstance().currentUser }
    val email = currentUser?.email ?: "gurme@lezzetizi.app"
    val username = email.substringBefore("@")

    val visitedPlaces = remember(myPlaces) { myPlaces.filter { it.status == "VISITED" } }
    val wishlistPlaces = remember(myPlaces) { myPlaces.filter { it.status == "WISHLIST" } }

    val averageRating = remember(myPlaces) {
        if (myPlaces.isEmpty()) 0f
        else myPlaces.map { it.rating }.average().toFloat()
    }

    val myPublicPosts = remember(publicFeed, currentUserId) {
        publicFeed.filter { it.authorId == currentUserId }
    }
    val totalLikesReceived = remember(myPublicPosts) {
        myPublicPosts.sumOf { it.likedBy.size }
    }

    val topDistrict = remember(myPlaces) {
        myPlaces
            .map { it.district.trim() }
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
    }

    val categoryStats = remember(myPlaces) {
        val counts = myPlaces.groupingBy { it.category }.eachCount()
        PLACE_CATEGORIES
            .map { cat -> cat to (counts[cat] ?: 0) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
    }

    val badgeTitle = when {
        visitedPlaces.size >= 20 -> "🏆 Usta Degüstatör"
        visitedPlaces.size >= 10 -> "⭐ Şehir Gurmesi"
        visitedPlaces.size >= 4 -> "🔥 Lezzet Avcısı"
        else -> "🌱 Yeni Kaşif"
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF2C1A12), Color(0xFF5D4037))
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFD97706),
                            border = BorderStroke(2.dp, Color(0xFFFBBF24)),
                            modifier = Modifier.size(60.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = username.take(1).uppercase(),
                                    fontSize = 25.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "@$username",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = email,
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFFEF3C7)
                            ) {
                                Text(
                                    text = badgeTitle,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFB45309),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatMetricCard(
                    title = "Gittiklerim",
                    value = "${visitedPlaces.size}",
                    subtitle = "Ziyaret edilen",
                    icon = Icons.Default.CheckCircle,
                    accentColor = Color(0xFF059669),
                    containerColor = Color(0xFFD1FAE5),
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "Gidilecekler",
                    value = "${wishlistPlaces.size}",
                    subtitle = "Listede bekleyen",
                    icon = Icons.Default.Bookmark,
                    accentColor = Color(0xFF4338CA),
                    containerColor = Color(0xFFE0E7FF),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatMetricCard(
                    title = "Ortalama Puan",
                    value = if (myPlaces.isEmpty()) "-" else String.format("%.1f", averageRating),
                    subtitle = "${myPlaces.size} toplam mekan",
                    icon = Icons.Default.Star,
                    accentColor = Color(0xFFD97706),
                    containerColor = Color(0xFFFEF3C7),
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "Alınan Beğeni",
                    value = "$totalLikesReceived",
                    subtitle = "${myPublicPosts.size} paylaşım",
                    icon = Icons.Default.Favorite,
                    accentColor = Color(0xFFDC2626),
                    containerColor = Color(0xFFFEE2E2),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (topDistrict != null) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outline),
                    elevation = CardDefaults.cardElevation(2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFFEE2E2),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = Color(0xFFDC2626)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Favori Keşif Bölgesi",
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariant
                            )
                            Text(
                                text = topDistrict.key,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.primaryContainer
                        ) {
                            Text(
                                text = "${topDistrict.value} mekan",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outline),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Kategori Dağılımı",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (categoryStats.isEmpty()) {
                        Text(
                            text = "Henüz kayıtlı mekanın yok. Defterine mekan ekledikçe lezzet haritan burada oluşacak!",
                            fontSize = 13.sp,
                            color = colors.onSurfaceVariant
                        )
                    } else {
                        val total = myPlaces.size.coerceAtLeast(1)
                        categoryStats.forEachIndexed { index, (cat, count) ->
                            val ratio = count.toFloat() / total.toFloat()
                            val percentage = (ratio * 100).toInt()

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = getCategoryIcon(cat),
                                            contentDescription = null,
                                            tint = colors.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = cat,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSurface
                                        )
                                    }
                                    Text(
                                        text = "$count mekan (%$percentage)",
                                        fontSize = 12.sp,
                                        color = colors.onSurfaceVariant,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = colors.secondary,
                                    trackColor = colors.primaryContainer
                                )
                            }

                            if (index < categoryStats.lastIndex) {
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colors.error.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Hesaptan Çıkış Yap", fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun StatMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outline),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = containerColor,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
fun Base64ImageCarousel(
    base64List: List<String>,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    showPageBadge: Boolean = true,
    onImageClick: ((Int) -> Unit)? = null
) {
    if (base64List.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { base64List.size })

    Box(modifier = modifier) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val bitmap = remember(base64List[page]) { ImageUtils.base64ToBitmap(base64List[page]) }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (onImageClick != null) {
                                Modifier.clickable { onImageClick(page) }
                            } else {
                                Modifier
                            }
                        )
                )
            }
        }

        if (base64List.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(base64List.size) { index ->
                    val active = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(4.dp)
                            .width(if (active) 16.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (active) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.5f))
                    )
                }
            }
        }

        if (showPageBadge && base64List.size > 1) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.Black.copy(alpha = 0.6f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Text(
                    text = "${pagerState.currentPage + 1} / ${base64List.size}",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun FullScreenImageDialog(
    base64List: List<String>,
    initialPage: Int,
    onDismiss: () -> Unit
) {
    if (base64List.isEmpty()) return

    val safeInitialPage = initialPage.coerceIn(0, base64List.lastIndex)
    val pagerState = rememberPagerState(
        initialPage = safeInitialPage,
        pageCount = { base64List.size }
    )

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(pagerState.currentPage) {
        scale = 1f
        offset = Offset.Zero
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = scale <= 1.02f,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val bitmap = remember(base64List[page]) { ImageUtils.base64ToBitmap(base64List[page]) }
                val transformableState = rememberTransformableState { zoomChange, panChange, _ ->
                    val newScale = (scale * zoomChange).coerceIn(1f, 4f)
                    scale = newScale
                    offset = if (newScale > 1f) {
                        offset + panChange
                    } else {
                        Offset.Zero
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(page) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.5f
                                    }
                                }
                            )
                        }
                        .transformable(
                            state = transformableState,
                            lockRotationOnZoomPan = true
                        )
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Tam Ekran Fotoğraf",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y
                                )
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (base64List.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${base64List.size}",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color.White.copy(alpha = 0.16f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Kapat",
                        tint = Color.White
                    )
                }
            }

            Text(
                text = "Yakınlaştırmak için çift dokunun veya iki parmağınızla açın",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    post: PublicPlace,
    placeViewModel: PlaceViewModel,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val comments by placeViewModel.getCommentsFlow(post.id).collectAsState(initial = emptyList())
    var commentText by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "${post.placeName} - Yorumlar",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (comments.isEmpty()) {
                Text(
                    text = "Henüz yorum yapılmamış. İlk yorumu sen yaz!",
                    color = colors.onSurfaceVariant,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(comments) { comment ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("@${comment.authorName}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = colors.secondary)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(comment.text, fontSize = 14.sp, color = colors.onSurface)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    placeholder = { Text("Yorumunu yaz...") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (commentText.isNotBlank()) {
                            placeViewModel.sendComment(post.id, commentText)
                            commentText = ""
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Gönder", tint = colors.secondary)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPlaceBottomSheet(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Float, String, String, String, List<Uri>, String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    var placeName by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Kahve") }
    var rating by remember { mutableFloatStateOf(4.5f) }
    var priceLevel by remember { mutableStateOf("₺₺") }
    var favoriteDish by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("VISITED") }
    var shareToFeed by remember { mutableStateOf(true) }
    var selectedImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isFetchingLocation by remember { mutableStateOf(false) }

    fun fetchLocation() {
        scope.launch {
            isFetchingLocation = true
            val resolved = LocationUtils.getCurrentDistrictAndCity(context)
            if (!resolved.isNullOrBlank()) {
                district = resolved
            }
            isFetchingLocation = false
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchLocation()
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            selectedImageUris = (selectedImageUris + uris).distinct().take(4)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            selectedImageUris = (selectedImageUris + uri).distinct().take(4)
        }
        pendingCameraUri = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createCameraImageUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Yeni Mekan Kaydet", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { imagePickerLauncher.launch("image/*") },
                        enabled = selectedImageUris.size < 4,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (selectedImageUris.isEmpty()) "Galeri" else "Galeri (${selectedImageUris.size}/4)",
                            fontSize = 13.sp
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val hasCamera = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCamera) {
                                val uri = createCameraImageUri(context)
                                pendingCameraUri = uri
                                cameraLauncher.launch(uri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        enabled = selectedImageUris.size < 4,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kamera", fontSize = 13.sp)
                    }
                }

                if (selectedImageUris.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selectedImageUris) { uri ->
                            Box(modifier = Modifier.size(96.dp)) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                IconButton(
                                    onClick = { selectedImageUris = selectedImageUris - uri },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(22.dp)
                                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Kaldır",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Durum", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = status == "VISITED",
                        onClick = { status = "VISITED" },
                        label = { Text("✓ Gittim") }
                    )
                    FilterChip(
                        selected = status == "WISHLIST",
                        onClick = {
                            status = "WISHLIST"
                            shareToFeed = false
                        },
                        label = { Text("★ Gideceğim") }
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = placeName,
                    onValueChange = { placeName = it },
                    label = { Text("Mekan Adı *") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = district,
                        onValueChange = { district = it },
                        label = { Text("Semt / Şehir (örn: Moda, Kadıköy)") },
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalIconButton(
                        onClick = {
                            val hasFine = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED

                            if (hasFine || hasCoarse) {
                                fetchLocation()
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        enabled = !isFetchingLocation,
                        modifier = Modifier.size(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = colors.primaryContainer,
                            contentColor = colors.onPrimaryContainer
                        )
                    ) {
                        if (isFetchingLocation) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = colors.onPrimaryContainer
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = "Konumumu Bul"
                            )
                        }
                    }
                }
            }

            item {
                Text("Kategori", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PLACE_CATEGORIES) { cat ->
                        val isSelected = category == cat
                        FilterChip(
                            selected = isSelected,
                            onClick = { category = cat },
                            leadingIcon = {
                                Icon(
                                    imageVector = getCategoryIcon(cat),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (isSelected) Color.White else colors.secondary
                                )
                            },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.secondary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            item {
                Text("Fiyat / Performans Seviyesi", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PRICE_OPTIONS) { option ->
                        val isSelected = priceLevel == option.code
                        FilterChip(
                            selected = isSelected,
                            onClick = { priceLevel = option.code },
                            label = {
                                Text(
                                    text = option.label,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = option.containerColor.copy(alpha = 0.45f),
                                labelColor = option.contentColor,
                                selectedContainerColor = option.contentColor,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            item {
                Text("Puan: ${String.format("%.1f", rating)} / 5.0", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                Slider(
                    value = rating,
                    onValueChange = { rating = it },
                    valueRange = 1f..5f,
                    steps = 7
                )
            }

            item {
                OutlinedTextField(
                    value = favoriteDish,
                    onValueChange = { favoriteDish = it },
                    label = { Text("Öne Çıkan Lezzet (örn: Cortado)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Kısa Notun / Yorumun") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Keşfet Akışında Paylaş", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.onSurface)
                        Text(
                            text = if (shareToFeed) "Paylaşılan mekanlar otomatik 'Gittiklerim'e eklenir" else "Sadece senin kişisel defterinde saklanır",
                            fontSize = 11.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = shareToFeed,
                        onCheckedChange = { isChecked ->
                            shareToFeed = isChecked
                            if (isChecked) {
                                status = "VISITED"
                            }
                        }
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        if (placeName.isNotBlank()) {
                            onSave(
                                placeName, district, category, rating, priceLevel,
                                favoriteDish, note, selectedImageUris, status, shareToFeed
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.secondary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Kaydet", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPlaceBottomSheet(
    place: PlaceEntity,
    onDismiss: () -> Unit,
    onUpdate: (String, String, String, Float, String, String, String, List<String>, List<Uri>, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    var placeName by remember { mutableStateOf(place.placeName) }
    var district by remember { mutableStateOf(place.district) }
    var category by remember { mutableStateOf(place.category) }
    var rating by remember { mutableFloatStateOf(place.rating) }
    var priceLevel by remember { mutableStateOf(place.priceLevel) }
    var favoriteDish by remember { mutableStateOf(place.favoriteDish) }
    var note by remember { mutableStateOf(place.note) }
    var status by remember { mutableStateOf(place.status) }

    var existingBase64Images by remember {
        mutableStateOf(ImageUtils.decodeImageList(place.imageUri))
    }
    var newImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isFetchingLocation by remember { mutableStateOf(false) }

    val totalImageCount = existingBase64Images.size + newImageUris.size

    fun fetchLocation() {
        scope.launch {
            isFetchingLocation = true
            val resolved = LocationUtils.getCurrentDistrictAndCity(context)
            if (!resolved.isNullOrBlank()) {
                district = resolved
            }
            isFetchingLocation = false
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchLocation()
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val maxAllowed = (4 - existingBase64Images.size).coerceAtLeast(0)
            newImageUris = (newImageUris + uris).distinct().take(maxAllowed)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            val maxAllowed = (4 - existingBase64Images.size).coerceAtLeast(0)
            newImageUris = (newImageUris + uri).distinct().take(maxAllowed)
        }
        pendingCameraUri = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createCameraImageUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Mekanı Düzenle", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { imagePickerLauncher.launch("image/*") },
                        enabled = totalImageCount < 4,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (totalImageCount == 0) "Galeri" else "Galeri ($totalImageCount/4)",
                            fontSize = 13.sp
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val hasCamera = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCamera) {
                                val uri = createCameraImageUri(context)
                                pendingCameraUri = uri
                                cameraLauncher.launch(uri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        enabled = totalImageCount < 4,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kamera", fontSize = 13.sp)
                    }
                }

                if (totalImageCount > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(existingBase64Images) { base64Str ->
                            val bitmap = remember(base64Str) { ImageUtils.base64ToBitmap(base64Str) }
                            if (bitmap != null) {
                                Box(modifier = Modifier.size(96.dp)) {
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    IconButton(
                                        onClick = { existingBase64Images = existingBase64Images - base64Str },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(22.dp)
                                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Kaldır",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        items(newImageUris) { uri ->
                            Box(modifier = Modifier.size(96.dp)) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                IconButton(
                                    onClick = { newImageUris = newImageUris - uri },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(22.dp)
                                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Kaldır",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Durum", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = status == "VISITED",
                        onClick = { status = "VISITED" },
                        label = { Text("✓ Gittim") }
                    )
                    FilterChip(
                        selected = status == "WISHLIST",
                        onClick = { status = "WISHLIST" },
                        label = { Text("★ Gideceğim") }
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = placeName,
                    onValueChange = { placeName = it },
                    label = { Text("Mekan Adı *") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = district,
                        onValueChange = { district = it },
                        label = { Text("Semt / Şehir (örn: Moda, Kadıköy)") },
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalIconButton(
                        onClick = {
                            val hasFine = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED

                            if (hasFine || hasCoarse) {
                                fetchLocation()
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        enabled = !isFetchingLocation,
                        modifier = Modifier.size(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = colors.primaryContainer,
                            contentColor = colors.onPrimaryContainer
                        )
                    ) {
                        if (isFetchingLocation) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = colors.onPrimaryContainer
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = "Konumumu Bul"
                            )
                        }
                    }
                }
            }

            item {
                Text("Kategori", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PLACE_CATEGORIES) { cat ->
                        val isSelected = category == cat
                        FilterChip(
                            selected = isSelected,
                            onClick = { category = cat },
                            leadingIcon = {
                                Icon(
                                    imageVector = getCategoryIcon(cat),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (isSelected) Color.White else colors.secondary
                                )
                            },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.secondary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            item {
                Text("Fiyat / Performans Seviyesi", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PRICE_OPTIONS) { option ->
                        val isSelected = priceLevel == option.code
                        FilterChip(
                            selected = isSelected,
                            onClick = { priceLevel = option.code },
                            label = {
                                Text(
                                    text = option.label,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = option.containerColor.copy(alpha = 0.45f),
                                labelColor = option.contentColor,
                                selectedContainerColor = option.contentColor,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            item {
                Text("Puan: ${String.format("%.1f", rating)} / 5.0", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                Slider(
                    value = rating,
                    onValueChange = { rating = it },
                    valueRange = 1f..5f,
                    steps = 7
                )
            }

            item {
                OutlinedTextField(
                    value = favoriteDish,
                    onValueChange = { favoriteDish = it },
                    label = { Text("Öne Çıkan Lezzet (örn: Cortado)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Kısa Notun / Yorumun") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Button(
                    onClick = {
                        if (placeName.isNotBlank()) {
                            onUpdate(
                                placeName, district, category, rating, priceLevel,
                                favoriteDish, note, existingBase64Images, newImageUris, status
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.secondary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Değişiklikleri Kaydet", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun EmptyStateBox(
    icon: ImageVector,
    title: String,
    message: String
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = colors.primaryContainer,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.secondary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                color = colors.onSurfaceVariant,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileBottomSheet(
    authorId: String,
    authorName: String,
    publicFeed: List<PublicPlace>,
    currentUserId: String,
    savedRemoteIds: Set<String>,
    onDismiss: () -> Unit,
    onImageClick: (List<String>, Int) -> Unit,
    onOpenMaps: (String, String) -> Unit,
    onLike: (PublicPlace) -> Unit,
    onCommentClick: (PublicPlace) -> Unit,
    onDeletePost: (String) -> Unit,
    onSaveToRoom: (PublicPlace) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val userPosts = remember(publicFeed, authorId) {
        publicFeed.filter { it.authorId == authorId }
    }
    val totalLikes = remember(userPosts) { userPosts.sumOf { it.likedBy.size } }
    val avgRating = remember(userPosts) {
        if (userPosts.isEmpty()) 0f else userPosts.map { it.rating }.average().toFloat()
    }
    val topDistrict = remember(userPosts) {
        userPosts
            .map { it.district.trim() }
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }?.key
    }
    val badgeTitle = when {
        userPosts.size >= 15 -> "🏆 Usta Degüstatör"
        userPosts.size >= 8 -> "⭐ Şehir Gurmesi"
        userPosts.size >= 3 -> "🔥 Lezzet Avcısı"
        else -> "🌱 Yeni Kaşif"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF2C1A12), Color(0xFF5D4037))
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFD97706),
                                    border = BorderStroke(2.dp, Color(0xFFFBBF24)),
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = authorName.take(1).uppercase(),
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "@$authorName",
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    if (!topDistrict.isNullOrBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.LocationOn,
                                                contentDescription = null,
                                                tint = Color(0xFFFCA5A5),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "Favori Bölge: $topDistrict",
                                                fontSize = 12.sp,
                                                color = Color.White.copy(alpha = 0.8f)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFFEF3C7)
                                    ) {
                                        Text(
                                            text = badgeTitle,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFB45309),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "Paylaşım" to "${userPosts.size}",
                                    "Beğeni" to "$totalLikes",
                                    "Ort. Puan" to if (userPosts.isEmpty()) "-" else String.format("%.1f", avgRating)
                                ).forEach { (label, value) ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White.copy(alpha = 0.12f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = value,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFFBBF24)
                                            )
                                            Text(
                                                text = label,
                                                fontSize = 11.sp,
                                                color = Color.White.copy(alpha = 0.8f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Paylaştığı Mekanlar (${userPosts.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (userPosts.isEmpty()) {
                item {
                    Text(
                        text = "Bu kullanıcının henüz herkese açık paylaşımı yok.",
                        fontSize = 13.sp,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            } else {
                items(userPosts, key = { it.id }) { post ->
                    PublicFeedCard(
                        post = post,
                        isLiked = post.likedBy.contains(currentUserId),
                        isOwner = post.authorId == currentUserId,
                        isSaved = savedRemoteIds.contains(post.id),
                        onAuthorClick = {},
                        onImageClick = onImageClick,
                        onOpenMaps = { onOpenMaps(post.placeName, post.district) },
                        onLike = { onLike(post) },
                        onCommentClick = { onCommentClick(post) },
                        onDeletePost = { onDeletePost(post.id) },
                        onSaveToRoom = { onSaveToRoom(post) }
                    )
                }
            }
        }
    }
}