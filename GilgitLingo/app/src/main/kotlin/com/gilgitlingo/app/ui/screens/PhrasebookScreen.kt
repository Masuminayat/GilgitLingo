package com.gilgitlingo.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gilgitlingo.app.data.model.Phrase
import com.gilgitlingo.app.data.model.Word
import com.gilgitlingo.app.ui.components.*
import com.gilgitlingo.app.ui.theme.*
import com.gilgitlingo.app.viewmodel.CategoryInfo
import com.gilgitlingo.app.viewmodel.PhrasebookViewModel

val TOURIST_ESSENTIAL_CATEGORIES = setOf(
    "Greetings & Basics",
    "Greetings",
    "Emergency & Medical",
    "Medical / Emergency",
    "Directions & Places",
    "Navigation",
    "Food & Drink",
    "Dining",
    "Market / Bargaining",
    "Money & Shopping",
    "Travel / Transport",
    "Accommodation",
    "Time & Days",
    "Weather"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhrasebookScreen(
    viewModel: PhrasebookViewModel = viewModel(),
    onNavigateToCourse: () -> Unit,
    onNavigateToContribute: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showShinaBottomSheet by remember { mutableStateOf(false) }
    var isSearchActive by remember { mutableStateOf(false) }
    var isFavoritesActive by remember { mutableStateOf(false) }

    if (state.selectedCategory != null) {
        CategoryDetailView(
            category = state.selectedCategory!!,
            words = state.categoryWords,
            phrases = state.categoryPhrases,
            onBack = { viewModel.selectCategory(null) },
            onPlayAudio = { fileName: String ->
                if (state.selectedCategory!!.isPhraseCategory) {
                    viewModel.playPhraseAudio(fileName)
                } else {
                    viewModel.playWordAudio(fileName)
                }
            },
            onToggleWordFav = { id: Int, fav: Boolean -> viewModel.toggleWordFavorite(id, fav) },
            onTogglePhraseFav = { id: Int, fav: Boolean -> viewModel.togglePhraseFavorite(id, fav) }
        )
        return
    }

    if (isFavoritesActive) {
        FavoritesView(
            favoriteWords = state.favoriteWords,
            favoritePhrases = state.favoritePhrases,
            onBack = { isFavoritesActive = false },
            onPlayWordAudio = viewModel::playWordAudio,
            onPlayPhraseAudio = viewModel::playPhraseAudio,
            onToggleWordFav = { id: Int, fav: Boolean -> viewModel.toggleWordFavorite(id, fav) },
            onTogglePhraseFav = { id: Int, fav: Boolean -> viewModel.togglePhraseFavorite(id, fav) }
        )
        return
    }

    if (isSearchActive) {
        PhrasebookSearchView(
            query = state.searchQuery,
            words = state.searchResultsWords,
            phrases = state.searchResultsPhrases,
            onQueryChange = viewModel::onSearchQueryChange,
            onBack = {
                isSearchActive = false
                viewModel.onSearchQueryChange("")
            },
            onPlayWordAudio = viewModel::playWordAudio,
            onPlayPhraseAudio = viewModel::playPhraseAudio,
            onToggleWordFav = { id: Int, fav: Boolean -> viewModel.toggleWordFavorite(id, fav) },
            onTogglePhraseFav = { id: Int, fav: Boolean -> viewModel.togglePhraseFavorite(id, fav) }
        )
        return
    }

    val filteredWordCats = state.wordCategories.filter { it.name in TOURIST_ESSENTIAL_CATEGORIES }
    val filteredPhraseCats = state.phraseCategories.filter { it.name in TOURIST_ESSENTIAL_CATEGORIES }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MountainIllustration(modifier = Modifier.size(36.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Tourist Helpbook",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Essential Mountain Survival Phrases",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row {
                IconButton(onClick = { isSearchActive = true }) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = { isFavoritesActive = true }) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Favorites",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        // Language Selector Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = true,
                onClick = {},
                label = { Text("Burushaski", fontWeight = FontWeight.Bold) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(12.dp)
            )

            FilterChip(
                selected = false,
                onClick = { showShinaBottomSheet = true },
                label = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Shina", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(6.dp))
                        ComingSoonBadge()
                    }
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(12.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tourist Learning Reminder Card Banner
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🎒 Learn to Speak Fluently",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Take interactive lessons on the Learning Path to master pronunciation and grammar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onNavigateToCourse,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Start Course", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Categories Grid (2 Columns)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            // Essential Tourist Phrases Section
            item(span = { GridItemSpan(2) }) {
                Text(
                    text = "Essential Tourist Phrases",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            items(filteredPhraseCats) { catInfo ->
                CategoryGridTile(
                    category = catInfo,
                    onClick = { viewModel.selectCategory(catInfo) }
                )
            }

            // Essential Tourist Words Section
            item(span = { GridItemSpan(2) }) {
                Text(
                    text = "Key Vocabulary & Numbers",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)
                )
            }

            items(filteredWordCats) { catInfo ->
                CategoryGridTile(
                    category = catInfo,
                    onClick = { viewModel.selectCategory(catInfo) }
                )
            }

            item(span = { GridItemSpan(2) }) {
                Spacer(modifier = Modifier.height(90.dp))
            }
        }
    }

    // Shina Coming Soon Bottom Sheet
    if (showShinaBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showShinaBottomSheet = false },
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("🏔️", fontSize = 48.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Shina is on the way!",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "We are actively collecting verified audio recordings from native Shina speakers across Gilgit-Baltistan.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        showShinaBottomSheet = false
                        onNavigateToContribute()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text("Help Contribute", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
fun CategoryGridTile(
    category: CategoryInfo,
    onClick: () -> Unit
) {
    val icon = getCategoryIcon(category.name)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (category.isPhraseCategory) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (category.isPhraseCategory) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = category.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )

            Text(
                text = "${category.count} entries",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CategoryDetailView(
    category: CategoryInfo,
    words: List<Word>,
    phrases: List<Phrase>,
    onBack: () -> Unit,
    onPlayAudio: (String) -> Unit,
    onToggleWordFav: (Int, Boolean) -> Unit,
    onTogglePhraseFav: (Int, Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.padding(start = 8.dp)) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (category.isPhraseCategory) "${phrases.size} Phrases" else "${words.size} Words",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (category.isPhraseCategory) {
                items(phrases, key = { it.id }) { phrase ->
                    PhraseCard(
                        phrase = phrase,
                        onPlayAudio = onPlayAudio,
                        onFavoriteToggle = { fav -> onTogglePhraseFav(phrase.id, fav) }
                    )
                }
            } else {
                items(words, key = { it.id }) { word ->
                    WordCard(
                        word = word,
                        onPlayAudio = onPlayAudio,
                        onFavoriteToggle = { fav -> onToggleWordFav(word.id, fav) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(90.dp)) }
        }
    }
}

@Composable
fun FavoritesView(
    favoriteWords: List<Word>,
    favoritePhrases: List<Phrase>,
    onBack: () -> Unit,
    onPlayWordAudio: (String) -> Unit,
    onPlayPhraseAudio: (String) -> Unit,
    onToggleWordFav: (Int, Boolean) -> Unit,
    onTogglePhraseFav: (Int, Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Favorite Entries",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (favoriteWords.isEmpty() && favoritePhrases.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No favorites saved yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (favoriteWords.isNotEmpty()) {
                    item {
                        Text(
                            text = "Words (${favoriteWords.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(favoriteWords) { word ->
                        WordCard(
                            word = word,
                            onPlayAudio = onPlayWordAudio,
                            onFavoriteToggle = { fav -> onToggleWordFav(word.id, fav) }
                        )
                    }
                }

                if (favoritePhrases.isNotEmpty()) {
                    item {
                        Text(
                            text = "Phrases (${favoritePhrases.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                    items(favoritePhrases) { phrase ->
                        PhraseCard(
                            phrase = phrase,
                            onPlayAudio = onPlayPhraseAudio,
                            onFavoriteToggle = { fav -> onTogglePhraseFav(phrase.id, fav) }
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(90.dp)) }
            }
        }
    }
}

@Composable
fun PhrasebookSearchView(
    query: String,
    words: List<Word>,
    phrases: List<Phrase>,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onPlayWordAudio: (String) -> Unit,
    onPlayPhraseAudio: (String) -> Unit,
    onToggleWordFav: (Int, Boolean) -> Unit,
    onTogglePhraseFav: (Int, Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search English, Urdu, Burushaski...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (words.isNotEmpty()) {
                item {
                    Text(
                        text = "Words (${words.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(words) { word ->
                    WordCard(
                        word = word,
                        onPlayAudio = onPlayWordAudio,
                        onFavoriteToggle = { fav -> onToggleWordFav(word.id, fav) }
                    )
                }
            }

            if (phrases.isNotEmpty()) {
                item {
                    Text(
                        text = "Phrases (${phrases.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(phrases) { phrase ->
                    PhraseCard(
                        phrase = phrase,
                        onPlayAudio = onPlayPhraseAudio,
                        onFavoriteToggle = { fav -> onTogglePhraseFav(phrase.id, fav) }
                    )
                }
            }

            if (query.isNotBlank() && words.isEmpty() && phrases.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                        Text("No matching words or phrases found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(90.dp)) }
        }
    }
}

fun getCategoryIcon(categoryName: String): ImageVector {
    return when (categoryName) {
        "Greetings & Basics", "Greetings" -> Icons.Default.Handshake
        "Numbers" -> Icons.Default.Pin
        "Food & Drink", "Dining" -> Icons.Default.Restaurant
        "Directions & Places", "Navigation" -> Icons.Default.Explore
        "Emergency & Medical", "Medical / Emergency" -> Icons.Default.LocalHospital
        "Money & Shopping", "Market / Bargaining" -> Icons.Default.ShoppingBag
        "Time & Days" -> Icons.Default.Schedule
        "Weather" -> Icons.Default.WbSunny
        "Family" -> Icons.Default.People
        "Body Parts" -> Icons.Default.Accessibility
        "Pronouns", "Question Words" -> Icons.Default.HelpOutline
        "Verbs" -> Icons.Default.DirectionsRun
        "Adjectives", "Colors" -> Icons.Default.Palette
        "Nature" -> Icons.Default.Landscape
        "Accommodation" -> Icons.Default.Hotel
        "Travel / Transport" -> Icons.Default.DirectionsBus
        "Small Talk / Requests" -> Icons.Default.Chat
        else -> Icons.Default.Folder
    }
}
