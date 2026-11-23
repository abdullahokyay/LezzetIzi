package com.example.lezzet_izi.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.lezzet_izi.viewmodel.AuthViewModel
import com.example.lezzet_izi.viewmodel.PlaceViewModel
import kotlinx.coroutines.launch
import com.example.lezzet_izi.data.local.PlaceEntity
import com.example.lezzet_izi.data.repository.PublicPlace

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    placeViewModel: PlaceViewModel,
    authViewModel: AuthViewModel
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddSheet by remember { mutableStateOf(false) }

    val selectedCategory by placeViewModel.selectedCategory.collectAsState()
    val selectedStatus by placeViewModel.selectedStatus.collectAsState()
    val publicFeed by placeViewModel.publicFeed.collectAsState()
    val myPlaces by placeViewModel.myPlaces.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val espresso = Color(0xFF3E2723)
    val amber = Color(0xFFD97706)
    val creamBg = Color(0xFFFFFBF5)
    val categories = listOf("Tümü", "Kahve", "Tatlı", "Sokak Lezzeti")

    Scaffold(
        containerColor = creamBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocalCafe, contentDescription = null, tint = Color(0xFFFBBF24))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Lezzetİzi", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { authViewModel.logout() }) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Çıkış Yap", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = espresso)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = amber,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = "Mekan Ekle")
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 8.dp) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Explore, contentDescription = null) },
                    label = { Text("Keşfet (Bulut)") },
                    colors = NavigationBarItemDefaults.colors(selectedIconColor = amber, selectedTextColor = amber)
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Bookmark, contentDescription = null) },
                    label = { Text("Defterim (Room)") },
                    colors = NavigationBarItemDefaults.colors(selectedIconColor = amber, selectedTextColor = amber)
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { placeViewModel.selectCategory(category) },
                        label = { Text(category) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = amber,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            if (selectedTab == 0) {
                if (publicFeed.isEmpty()) {
                    EmptyStateBox("Henüz keşfet akışında paylaşım yok.\nSağ alttaki + butonundan ilk mekanı sen paylaş!")
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(publicFeed) { post ->
                            PublicFeedCard(
                                post = post,
                                onLike = { placeViewModel.likeFeedPost(post) },
                                onSaveToRoom = {
                                    placeViewModel.saveFeedItemToRoom(post)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("'${post.placeName}' Room defterine (Gidilecekler) kaydedildi!")
                                    }
                                }
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val statuses = listOf("ALL" to "Tümü", "VISITED" to "Gittiklerim", "WISHLIST" to "Gidilecekler")
                    statuses.forEach { (code, label) ->
                        AssistChip(
                            onClick = { placeViewModel.selectStatus(code) },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = if (selectedStatus == code) espresso else Color.White,
                                labelColor = if (selectedStatus == code) Color.White else espresso
                            )
                        )
                    }
                }

                if (myPlaces.isEmpty()) {
                    EmptyStateBox("Room defterinde bu filtreye uygun mekan yok.\nYeni mekan ekle veya Keşfet'ten kaydet!")
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(myPlaces) { place ->
                            MyRoomPlaceCard(
                                place = place,
                                onDelete = {
                                    placeViewModel.deletePlace(place)
                                    scope.launch { snackbarHostState.showSnackbar("Kayıt yerel veritabanından silindi.") }
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showAddSheet) {
            AddPlaceBottomSheet(
                onDismiss = { showAddSheet = false },
                onSave = { name, district, cat, rating, price, dish, note, uri, status, share ->
                    placeViewModel.addNewPlace(name, district, cat, rating, price, dish, note, uri, status, share)
                    showAddSheet = false
                    scope.launch {
                        val msg = if (share) "Room'a kaydedildi ve Keşfet'te paylaşıldı!" else "Çevrimdışı olarak Room defterine kaydedildi!"
                        snackbarHostState.showSnackbar(msg)
                    }
                }
            )
        }
    }
}

@Composable
fun PublicFeedCard(post: PublicPlace, onLike: () -> Unit, onSaveToRoom: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = Color(0xFFFEF3C7), modifier = Modifier.size(34.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(post.authorName.take(1).uppercase(), fontWeight = FontWeight.Bold, color = Color(0xFFD97706))
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("@${post.authorName}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("${post.district} • ${post.category}", fontSize = 11.sp, color = Color.Gray)
                }
                Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFFFFBEB)) {
                    Text(
                        text = "★ ${post.rating} • ${post.priceLevel}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB45309)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(post.placeName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF3E2723))
            if (post.favoriteDish.isNotBlank()) {
                Text("Öne Çıkan: ${post.favoriteDish}", fontSize = 13.sp, color = Color(0xFFD97706), fontWeight = FontWeight.Medium)
            }
            if (post.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(post.note, fontSize = 14.sp, color = Color.DarkGray)
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = Color(0xFFF3F4F6))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onLike) {
                    Icon(Icons.Default.Favorite, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${post.likesCount} Beğeni", color = Color.DarkGray, fontSize = 13.sp)
                }
                FilledTonalButton(
                    onClick = onSaveToRoom,
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFFFEF3C7))
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Room'a Kaydet", color = Color(0xFFB45309), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun MyRoomPlaceCard(place: PlaceEntity, onDelete: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            if (!place.imageUri.isNullOrBlank()) {
                AsyncImage(
                    model = Uri.parse(place.imageUri),
                    contentDescription = place.placeName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                )
            }
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (place.status == "VISITED") Color(0xFFD1FAE5) else Color(0xFFE0E7FF)
                    ) {
                        Text(
                            text = if (place.status == "VISITED") "✓ Gidildi" else "★ Gidilecek",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (place.status == "VISITED") Color(0xFF065F46) else Color(0xFF3730A3)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (place.isSynced) "☁ Bulutla Eşit" else "📱 Sadece Cihazda (Room)",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Sil", tint = Color.Gray)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(place.placeName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF3E2723))
                Text("${place.district} • ${place.category} • ★ ${place.rating} (${place.priceLevel})", fontSize = 12.sp, color = Color.Gray)

                if (place.favoriteDish.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Favori: ${place.favoriteDish}", fontSize = 13.sp, color = Color(0xFFD97706), fontWeight = FontWeight.Medium)
                }
                if (place.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(place.note, fontSize = 13.sp, color = Color.DarkGray)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPlaceBottomSheet(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Float, String, String, String, String?, String, Boolean) -> Unit
) {
    var placeName by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Kahve") }
    var rating by remember { mutableFloatStateOf(4.5f) }
    var priceLevel by remember { mutableStateOf("₺₺") }
    var favoriteDish by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("VISITED") }
    var shareToFeed by remember { mutableStateOf(true) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedImageUri = uri
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color.White) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Yeni Mekan Kaydet", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF3E2723))
            }

            item {
                OutlinedButton(
                    onClick = { imagePickerLauncher.launch("image/*") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (selectedImageUri != null) "Fotoğraf Seçildi (Değiştir)" else "Galeriden Fotoğraf Seç")
                }
                if (selectedImageUri != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    AsyncImage(
                        model = selectedImageUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(12.dp))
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
                OutlinedTextField(
                    value = district,
                    onValueChange = { district = it },
                    label = { Text("Semt / Şehir (örn: Moda, Kadıköy)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Text("Kategori", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Kahve", "Tatlı", "Sokak Lezzeti").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Fiyat:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    listOf("₺", "₺₺", "₺₺₺").forEach { price ->
                        FilterChip(
                            selected = priceLevel == price,
                            onClick = { priceLevel = price },
                            label = { Text(price) }
                        )
                    }
                }
            }

            item {
                Text("Puan: ${String.format("%.1f", rating)} / 5.0", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
                    Column {
                        Text("Keşfet Akışında Paylaş", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Açık olursa diğer kullanıcılar görebilir", fontSize = 11.sp, color = Color.Gray)
                    }
                    Switch(checked = shareToFeed, onCheckedChange = { shareToFeed = it })
                }
            }

            item {
                Button(
                    onClick = {
                        if (placeName.isNotBlank()) {
                            onSave(
                                placeName, district, category, rating, priceLevel,
                                favoriteDish, note, selectedImageUri?.toString(), status, shareToFeed
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Kaydet", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun EmptyStateBox(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = message, color = Color.Gray, fontSize = 14.sp)
    }
}