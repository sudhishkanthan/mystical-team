package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Article
import com.example.ui.theme.*
import com.example.ui.viewmodel.MysticalViewModel

@Composable
fun SearchResultsScreen(
    viewModel: MysticalViewModel,
    onBackClick: () -> Unit,
    onNavigateToArticle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBackClick()
    }

    val searchQuery by viewModel.searchResultsQuery.collectAsState()
    val selectedCategory by viewModel.searchResultsCategoryFilter.collectAsState()
    val roomResults by viewModel.roomSearchResults.collectAsState()
    val allArticles by viewModel.allArticles.collectAsState()
    val recentSearches by viewModel.recentSearchQueries.collectAsState()
    val focusManager = LocalFocusManager.current

    var savedOnlyFilter by remember { mutableStateOf(false) }

    val displayedResults = remember(roomResults, savedOnlyFilter) {
        if (savedOnlyFilter) {
            roomResults.filter { it.isSaved }
        } else {
            roomResults
        }
    }

    val categories = listOf(
        "All",
        "Paranormal",
        "History",
        "Archaeology",
        "Science",
        "Space",
        "Physics"
    )

    val quickMysteryPrompts = listOf(
        "Dyatlov Pass" to "Paranormal",
        "Antikythera" to "History",
        "Skinwalker" to "Paranormal",
        "Voynich" to "History",
        "Göbekli Tepe" to "Archaeology",
        "Mothman" to "Paranormal",
        "Hessdalen" to "Paranormal",
        "Nazca Lines" to "History"
    )

    val categoryCounts = remember(allArticles, searchQuery) {
        val cleanQuery = searchQuery.trim().removePrefix("#")
        val matchingQueryList = if (cleanQuery.isBlank()) {
            allArticles
        } else {
            allArticles.filter { article ->
                article.title.contains(cleanQuery, ignoreCase = true) ||
                    article.excerpt.contains(cleanQuery, ignoreCase = true) ||
                    article.content.contains(cleanQuery, ignoreCase = true) ||
                    article.category.contains(cleanQuery, ignoreCase = true) ||
                    article.author.contains(cleanQuery, ignoreCase = true) ||
                    article.quote?.contains(cleanQuery, ignoreCase = true) == true
            }
        }
        categories.associateWith { cat ->
            if (cat == "All") {
                matchingQueryList.size
            } else {
                matchingQueryList.count { it.category.equals(cat, ignoreCase = true) }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CosmosBackground)
            .statusBarsPadding()
            .testTag("search_results_screen")
    ) {
        // Top Search Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CosmosSurface.copy(alpha = 0.65f))
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(48.dp)
                        .background(CosmosSurfaceVariant, RoundedCornerShape(99.dp))
                        .testTag("search_results_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                TextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchResultsQuery(it) },
                    placeholder = {
                        Text(
                            text = "Search paranormal & historical mysteries...",
                            color = CosmosTextSecondary,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search Database",
                            tint = CosmosPrimary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.setSearchResultsQuery("") },
                                modifier = Modifier.testTag("search_results_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search query",
                                    tint = CosmosTextSecondary
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            viewModel.recordRecentSearch(searchQuery)
                            focusManager.clearFocus()
                        }
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = CosmosSurfaceVariant,
                        unfocusedContainerColor = CosmosSurface,
                        disabledContainerColor = CosmosSurface,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    shape = RoundedCornerShape(99.dp),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_results_input")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Category Filter Chips Row
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_results_category_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { category ->
                    val isSelected = selectedCategory.equals(category, ignoreCase = true)
                    val count = categoryCounts[category] ?: 0
                    Surface(
                        modifier = Modifier
                            .clickable { viewModel.setSearchResultsCategoryFilter(category) }
                            .testTag("search_category_chip_$category"),
                        shape = RoundedCornerShape(99.dp),
                        color = if (isSelected) CosmosPrimary else CosmosSurface,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) CosmosPrimary else Color.White.copy(alpha = 0.08f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = category,
                                color = if (isSelected) Color.White else CosmosTextSecondary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (isSelected) Color.Black.copy(alpha = 0.25f) else CosmosSurfaceVariant
                            ) {
                                Text(
                                    text = count.toString(),
                                    color = if (isSelected) Color.White else CosmosPrimaryList,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Scrollable Results & Quick Discovery Filters
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .testTag("search_results_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Quick Paranormal & Historical Mystery Chips
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "QUICK PARANORMAL & HISTORICAL QUERIES",
                            style = MaterialTheme.typography.labelSmall,
                            color = CosmosTextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                        if (searchQuery.isNotBlank() || selectedCategory != "All" || savedOnlyFilter) {
                            Text(
                                text = "Reset All",
                                style = MaterialTheme.typography.labelSmall,
                                color = CosmosPrimaryList,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable {
                                        viewModel.setSearchResultsQuery("")
                                        viewModel.setSearchResultsCategoryFilter("All")
                                        savedOnlyFilter = false
                                    }
                                    .padding(4.dp)
                                    .testTag("search_header_reset_button")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(quickMysteryPrompts) { (term, tagCategory) ->
                            val isTermActive = searchQuery.equals(term, ignoreCase = true)
                            Surface(
                                modifier = Modifier
                                    .clickable {
                                        viewModel.setSearchResultsQuery(term)
                                        viewModel.recordRecentSearch(term)
                                    }
                                    .testTag("quick_mystery_chip_$term"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isTermActive) CosmosPrimary.copy(alpha = 0.22f) else CosmosSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isTermActive) CosmosPrimary else Color.White.copy(alpha = 0.06f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = if (tagCategory == "Paranormal") CosmosPrimaryList else Color(0xFF64B5F6),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = term,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "• $tagCategory",
                                        color = CosmosTextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Searches Row (when query is blank)
            if (searchQuery.isBlank() && recentSearches.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "RECENT DATABASE SEARCHES",
                                style = MaterialTheme.typography.labelSmall,
                                color = CosmosTextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelSmall,
                                color = CosmosTextSecondary,
                                modifier = Modifier
                                    .clickable { viewModel.clearRecentSearches() }
                                    .padding(4.dp)
                                    .testTag("clear_recent_searches_button")
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(recentSearches) { recent ->
                                Surface(
                                    modifier = Modifier
                                        .clickable { viewModel.setSearchResultsQuery(recent) }
                                        .testTag("recent_search_chip_$recent"),
                                    shape = RoundedCornerShape(99.dp),
                                    color = CosmosSurfaceVariant.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = recent,
                                        color = CosmosTextSecondary,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Results Summary Bar & Bookmarked Filter Toggle
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CosmosSurface,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_results_count_badge")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = buildString {
                                    append("${displayedResults.size} ")
                                    append(if (displayedResults.size == 1) "Mystery Found" else "Mysteries Found")
                                    if (selectedCategory != "All") {
                                        append(" in $selectedCategory")
                                    }
                                },
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (searchQuery.isBlank()) {
                                    "Showing offline Room database archive"
                                } else {
                                    "Filtered local Room DB for \"${searchQuery.trim()}\""
                                },
                                color = CosmosTextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .clickable { savedOnlyFilter = !savedOnlyFilter }
                                .testTag("search_saved_only_toggle"),
                            shape = RoundedCornerShape(99.dp),
                            color = if (savedOnlyFilter) CosmosPrimary else CosmosSurfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (savedOnlyFilter) CosmosPrimary else Color.White.copy(alpha = 0.08f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (savedOnlyFilter) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Filter saved favorites",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Saved",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Results List or Empty State
            if (displayedResults.isEmpty()) {
                item {
                    SearchEmptyState(
                        query = searchQuery,
                        category = selectedCategory,
                        savedOnly = savedOnlyFilter,
                        onResetFilters = {
                            viewModel.setSearchResultsQuery("")
                            viewModel.setSearchResultsCategoryFilter("All")
                            savedOnlyFilter = false
                        },
                        onSelectSuggestion = { suggestion ->
                            savedOnlyFilter = false
                            viewModel.setSearchResultsCategoryFilter("All")
                            viewModel.setSearchResultsQuery(suggestion)
                        }
                    )
                }
            } else {
                items(displayedResults, key = { it.id }) { article ->
                    SearchResultArticleCard(
                        article = article,
                        searchQuery = searchQuery.trim().removePrefix("#"),
                        onCardClick = {
                            if (searchQuery.isNotBlank()) {
                                viewModel.recordRecentSearch(searchQuery)
                            }
                            viewModel.setActiveArticle(article.id)
                            onNavigateToArticle(article.id)
                        },
                        onBookmarkClick = {
                            viewModel.toggleSaveArticle(article.id, article.isSaved)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultArticleCard(
    article: Article,
    searchQuery: String,
    onCardClick: () -> Unit,
    onBookmarkClick: () -> Unit
) {
    val matchFieldLabel = remember(article, searchQuery) {
        if (searchQuery.isBlank()) {
            null
        } else {
            when {
                article.title.contains(searchQuery, ignoreCase = true) -> "Matched in Title"
                article.category.contains(searchQuery, ignoreCase = true) -> "Matched Category: ${article.category}"
                article.excerpt.contains(searchQuery, ignoreCase = true) -> "Matched in Summary"
                article.quote?.contains(searchQuery, ignoreCase = true) == true -> "Matched in Historical Quote"
                article.author.contains(searchQuery, ignoreCase = true) -> "Matched Author: ${article.author}"
                article.content.contains(searchQuery, ignoreCase = true) -> "Matched in Full Dossier"
                else -> "Database Match"
            }
        }
    }

    val snippetText = remember(article, searchQuery) {
        if (searchQuery.isNotBlank() &&
            !article.excerpt.contains(searchQuery, ignoreCase = true) &&
            article.content.contains(searchQuery, ignoreCase = true)
        ) {
            val index = article.content.indexOf(searchQuery, ignoreCase = true)
            val start = (index - 45).coerceAtLeast(0)
            val end = (index + searchQuery.length + 75).coerceAtMost(article.content.length)
            val prefix = if (start > 0) "..." else ""
            val suffix = if (end < article.content.length) "..." else ""
            prefix + article.content.substring(start, end).replace("\n", " ").trim() + suffix
        } else {
            article.excerpt
        }
    }

    val isParanormal = article.category.equals("Paranormal", ignoreCase = true)
    val isHistory = article.category.equals("History", ignoreCase = true) ||
        article.category.equals("Archaeology", ignoreCase = true)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() }
            .testTag("search_result_card_${article.id}"),
        shape = RoundedCornerShape(18.dp),
        color = CosmosSurface,
        border = BorderStroke(
            1.dp,
            if (isParanormal) CosmosPrimary.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.06f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                AsyncImage(
                    model = article.imageUrl,
                    contentDescription = article.title,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = when {
                                    isParanormal -> CosmosPrimary.copy(alpha = 0.2f)
                                    isHistory -> Color(0xFF64B5F6).copy(alpha = 0.18f)
                                    else -> CosmosSurfaceVariant
                                }
                            ) {
                                Text(
                                    text = article.category.uppercase(),
                                    color = when {
                                        isParanormal -> CosmosPrimaryList
                                        isHistory -> Color(0xFF90CAF9)
                                        else -> CosmosPrimaryList
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            if (matchFieldLabel != null) {
                                Text(
                                    text = "• $matchFieldLabel",
                                    color = CosmosPrimaryList,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    HighlightedText(
                        fullText = article.title,
                        query = searchQuery,
                        baseColor = Color.White,
                        highlightColor = CosmosPrimaryList,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 20.sp
                        ),
                        maxLines = 2
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    HighlightedText(
                        fullText = snippetText,
                        query = searchQuery,
                        baseColor = CosmosTextSecondary,
                        highlightColor = Color.White,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                        maxLines = 2
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            HorizontalDivider(color = Color.White.copy(alpha = 0.05f))

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${article.author} • ${article.publishDate} • ${article.readTime}",
                    color = CosmosTextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onBookmarkClick,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("search_result_bookmark_${article.id}")
                ) {
                    Icon(
                        imageVector = if (article.isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (article.isSaved) "Remove from favorites" else "Save to favorites",
                        tint = if (article.isSaved) CosmosPrimary else CosmosTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightedText(
    fullText: String,
    query: String,
    baseColor: Color,
    highlightColor: Color,
    style: androidx.compose.ui.text.TextStyle,
    maxLines: Int = 2
) {
    if (query.isBlank() || !fullText.contains(query, ignoreCase = true)) {
        Text(
            text = fullText,
            color = baseColor,
            style = style,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
        return
    }

    val annotated = remember(fullText, query, baseColor, highlightColor) {
        buildAnnotatedString {
            var currentIndex = 0
            val lowerText = fullText.lowercase()
            val lowerQuery = query.lowercase()
            while (currentIndex < fullText.length) {
                val matchIndex = lowerText.indexOf(lowerQuery, currentIndex)
                if (matchIndex == -1) {
                    withStyle(SpanStyle(color = baseColor)) {
                        append(fullText.substring(currentIndex))
                    }
                    break
                }
                if (matchIndex > currentIndex) {
                    withStyle(SpanStyle(color = baseColor)) {
                        append(fullText.substring(currentIndex, matchIndex))
                    }
                }
                val endMatch = (matchIndex + query.length).coerceAtMost(fullText.length)
                withStyle(
                    SpanStyle(
                        color = highlightColor,
                        fontWeight = FontWeight.ExtraBold,
                        background = CosmosPrimary.copy(alpha = 0.22f)
                    )
                ) {
                    append(fullText.substring(matchIndex, endMatch))
                }
                currentIndex = endMatch
            }
        }
    }

    Text(
        text = annotated,
        style = style,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun SearchEmptyState(
    query: String,
    category: String,
    savedOnly: Boolean,
    onResetFilters: () -> Unit,
    onSelectSuggestion: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp)
            .testTag("search_empty_state"),
        shape = RoundedCornerShape(20.dp),
        color = CosmosSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(CosmosPrimary.copy(alpha = 0.15f), RoundedCornerShape(99.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = CosmosPrimaryList,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "No Matching Mysteries Found",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = buildString {
                    append("No articles in the local Room database matched ")
                    if (query.isNotBlank()) append("\"$query\" ")
                    if (category != "All") append("in category $category ")
                    if (savedOnly) append("(Saved Favorites only)")
                }.trim(),
                color = CosmosTextSecondary,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Try searching for a known anomaly or historical dossier:",
                color = CosmosTextSecondary,
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("Dyatlov", "Antikythera", "Skinwalker").forEach { suggestion ->
                    Surface(
                        modifier = Modifier
                            .clickable { onSelectSuggestion(suggestion) }
                            .testTag("empty_suggestion_$suggestion"),
                        shape = RoundedCornerShape(99.dp),
                        color = CosmosSurfaceVariant
                    ) {
                        Text(
                            text = suggestion,
                            color = CosmosPrimaryList,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onResetFilters,
                colors = ButtonDefaults.buttonColors(containerColor = CosmosPrimary),
                shape = RoundedCornerShape(99.dp),
                modifier = Modifier.testTag("search_reset_filters_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Reset Search Filters",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
