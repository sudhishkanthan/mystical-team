package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Article
import com.example.data.model.HomeCategoryFilter
import com.example.ui.theme.*
import com.example.ui.viewmodel.MysticalViewModel

@Composable
fun HomeScreen(
    viewModel: MysticalViewModel,
    onNavigateToArticle: (String) -> Unit,
    onNavigateToProfile: () -> Unit = {},
    onNavigateToSearch: (String?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val featuredArticle by viewModel.featuredArticle.collectAsState()
    val homeCategory by viewModel.homeCategory.collectAsState()
    val categoryCounts by viewModel.homeCategoryCounts.collectAsState()
    val filteredArticles by viewModel.homeFilteredArticles.collectAsState()
    val homeSearchQuery by viewModel.homeSearchQuery.collectAsState()
    val isSearchExpanded by viewModel.isHomeSearchExpanded.collectAsState()
    val userProfileState by viewModel.userProfile.collectAsState()

    val categoryFilters = remember { HomeCategoryFilter.entries }
    val activeFilter = remember(homeCategory) {
        HomeCategoryFilter.fromId(homeCategory) ?: HomeCategoryFilter.ALL
    }
    val isFiltered = activeFilter != HomeCategoryFilter.ALL
    var isTopicGridExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CosmosBackground)
            .testTag("home_screen_container")
    ) {
        // Sticky Header App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .statusBarsPadding(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (isSearchExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            viewModel.setHomeSearchExpanded(false)
                            viewModel.setHomeSearchQuery("")
                        },
                        modifier = Modifier.testTag("home_search_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Collapse search",
                            tint = Color.White
                        )
                    }

                    TextField(
                        value = homeSearchQuery,
                        onValueChange = {
                            viewModel.setHomeSearchQuery(it)
                            viewModel.setSearchResultsQuery(it)
                        },
                        placeholder = {
                            Text(
                                text = "Search mysteries...",
                                color = CosmosTextSecondary,
                                fontSize = 14.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search icon",
                                tint = CosmosTextSecondary
                            )
                        },
                        trailingIcon = {
                            if (homeSearchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        viewModel.setHomeSearchQuery("")
                                        viewModel.setSearchResultsQuery("")
                                    },
                                    modifier = Modifier.testTag("home_search_clear_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search",
                                        tint = CosmosTextSecondary
                                    )
                                }
                            }
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = CosmosSurface,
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
                            .height(48.dp)
                            .testTag("home_search_input")
                    )

                    Surface(
                        modifier = Modifier
                            .clickable { onNavigateToSearch(homeSearchQuery) }
                            .testTag("home_open_search_results_button"),
                        shape = RoundedCornerShape(99.dp),
                        color = CosmosPrimary
                    ) {
                        Text(
                            text = "Results",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                }
            } else {
                Text(
                    text = "Mystical Team",
                    style = MaterialTheme.typography.displayLarge,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = { onNavigateToSearch(homeSearchQuery) },
                    modifier = Modifier.testTag("home_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search paranormal & historical mysteries",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                val isAdminActive by viewModel.isAdminProfile.collectAsState()
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .then(
                            if (isAdminActive) {
                                Modifier.background(CosmosPrimary.copy(alpha = 0.2f), RoundedCornerShape(99.dp))
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onNavigateToProfile() }
                        .testTag("home_profile_pic_box")
                ) {
                    AsyncImage(
                        model = userProfileState?.avatarUrl ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&q=80&w=256",
                        contentDescription = if (isAdminActive) "Admin Profile Picture" else "Profile Picture",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }

        // Scrollable Feed List directly on CosmosBackground
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .testTag("home_article_list"),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Quick Search Archive Bar
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToSearch(homeSearchQuery.ifBlank { null }) }
                        .testTag("home_search_archive_bar"),
                    shape = RoundedCornerShape(16.dp),
                    color = CosmosSurface,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = CosmosPrimaryList,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Search paranormal articles & historical mysteries...",
                                color = CosmosTextSecondary,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = CosmosPrimary.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "Search DB",
                                color = CosmosPrimaryList,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 2. Category Filter System (Horizontal Rail + Expandable Topic Grid)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_category_filter_section"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "BROWSE BY TOPIC",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = CosmosTextSecondary
                            )
                            if (isFiltered) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = activeFilter.accentColor().copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, activeFilter.accentColor().copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "1 Active",
                                        color = activeFilter.accentColor(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { isTopicGridExpanded = !isTopicGridExpanded }
                                .testTag("home_category_grid_toggle"),
                            shape = RoundedCornerShape(99.dp),
                            color = CosmosSurface,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (isTopicGridExpanded) "Compact" else "All Topics",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    imageVector = if (isTopicGridExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = if (isTopicGridExpanded) "Collapse topics grid" else "Expand topics grid",
                                    tint = CosmosPrimaryLight,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Horizontal Scrollable Filter Chips
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("categories_row"),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(categoryFilters, key = { it.id }) { filter ->
                            val isSelected = filter.id.equals(homeCategory, ignoreCase = true)
                            val count = categoryCounts[filter.id] ?: 0
                            CategoryFilterChip(
                                filter = filter,
                                count = count,
                                isSelected = isSelected,
                                onSelected = {
                                    if (isSelected && filter != HomeCategoryFilter.ALL) {
                                        viewModel.clearHomeCategoryFilter()
                                    } else {
                                        viewModel.setHomeCategory(filter.id)
                                    }
                                }
                            )
                        }
                    }

                    // Expandable 2-Column Visual Topic Selector Grid
                    AnimatedVisibility(
                        visible = isTopicGridExpanded,
                        enter = expandVertically(animationSpec = spring()) + fadeIn(),
                        exit = shrinkVertically(animationSpec = spring()) + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .testTag("home_category_topic_grid"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val gridFilters = remember {
                                categoryFilters.filter { it != HomeCategoryFilter.ALL }
                            }
                            gridFilters.chunked(2).forEach { rowPair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowPair.forEach { filter ->
                                        val isSelected = filter.id.equals(homeCategory, ignoreCase = true)
                                        val count = categoryCounts[filter.id] ?: 0
                                        TopicGridCard(
                                            filter = filter,
                                            count = count,
                                            isSelected = isSelected,
                                            onClick = {
                                                viewModel.setHomeCategory(filter.id)
                                                isTopicGridExpanded = false
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowPair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Active Category Spotlight Banner (when browsing a specific topic)
            item {
                AnimatedVisibility(
                    visible = isFiltered,
                    enter = expandVertically(animationSpec = spring()) + fadeIn(),
                    exit = shrinkVertically(animationSpec = spring()) + fadeOut()
                ) {
                    ActiveCategoryBanner(
                        filter = activeFilter,
                        resultCount = filteredArticles.size,
                        onClearFilter = { viewModel.clearHomeCategoryFilter() }
                    )
                }
            }

            // 4. Featured Section (shown on default "All" feed when not searching)
            if (!isFiltered && homeSearchQuery.isBlank()) {
                featuredArticle?.let { article ->
                    item {
                        FeaturedSection(
                            article = article,
                            onReadNowClick = {
                                viewModel.setActiveArticle(article.id)
                                onNavigateToArticle(article.id)
                            },
                            onFavoriteClick = {
                                viewModel.toggleSaveArticle(article.id, article.isSaved)
                            }
                        )
                    }
                }
            }

            // 5. Feed Section Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            homeSearchQuery.isNotBlank() -> "SEARCH RESULTS (${filteredArticles.size})"
                            isFiltered -> "${activeFilter.displayName.uppercase()} (${filteredArticles.size})"
                            else -> "LATEST MYSTERIES"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = CosmosTextSecondary
                    )
                    Text(
                        text = "Full Search Screen →",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = CosmosPrimaryLight,
                        modifier = Modifier
                            .clickable { onNavigateToSearch(homeSearchQuery.ifBlank { null }) }
                            .testTag("home_full_search_link")
                    )
                }
            }

            // 6. List of Filtered Mysteries
            if (filteredArticles.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                            .testTag("home_empty_filter_state"),
                        shape = RoundedCornerShape(20.dp),
                        color = CosmosSurface,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(activeFilter.accentColor().copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = activeFilter.icon(),
                                    contentDescription = null,
                                    tint = activeFilter.accentColor(),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text(
                                text = if (homeSearchQuery.isBlank()) {
                                    "No articles in ${activeFilter.displayName} yet"
                                } else {
                                    "No mysteries match '$homeSearchQuery'"
                                },
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Try exploring another topic or reset your filter to view the full archive.",
                                color = CosmosTextSecondary,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    viewModel.clearHomeCategoryFilter()
                                    if (homeSearchQuery.isNotBlank()) {
                                        viewModel.setHomeSearchQuery("")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CosmosPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("home_empty_filter_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Show All Topics",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                items(filteredArticles, key = { it.id }) { article ->
                    LatestDiscoveryCard(
                        article = article,
                        onCardClick = {
                            viewModel.setActiveArticle(article.id)
                            onNavigateToArticle(article.id)
                        },
                        onFavoriteClick = {
                            viewModel.toggleSaveArticle(article.id, article.isSaved)
                        }
                    )
                }
            }
        }
    }
}

private fun HomeCategoryFilter.icon(): ImageVector = when (this) {
    HomeCategoryFilter.ALL -> Icons.AutoMirrored.Filled.List
    HomeCategoryFilter.HISTORICAL_MYSTERIES -> Icons.Default.DateRange
    HomeCategoryFilter.SCIENTIFIC_BREAKTHROUGHS -> Icons.Default.Build
    HomeCategoryFilter.PARANORMAL -> Icons.Default.Warning
    HomeCategoryFilter.SPACE_COSMOS -> Icons.Default.Star
    HomeCategoryFilter.ARCHAEOLOGY_ARTIFACTS -> Icons.Default.Place
}

private fun HomeCategoryFilter.accentColor(): Color = when (this) {
    HomeCategoryFilter.ALL -> CosmosPrimaryLight
    HomeCategoryFilter.HISTORICAL_MYSTERIES -> AccentOrange
    HomeCategoryFilter.SCIENTIFIC_BREAKTHROUGHS -> AccentBlue
    HomeCategoryFilter.PARANORMAL -> AccentPurple
    HomeCategoryFilter.SPACE_COSMOS -> AccentTeal
    HomeCategoryFilter.ARCHAEOLOGY_ARTIFACTS -> CosmosPrimaryLight
}

@Composable
private fun CategoryFilterChip(
    filter: HomeCategoryFilter,
    count: Int,
    isSelected: Boolean,
    onSelected: () -> Unit
) {
    val accent = filter.accentColor()
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onSelected() }
            .testTag("home_category_chip_${filter.id}"),
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) accent else CosmosSurface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) accent else Color.White.copy(alpha = 0.08f)
        ),
        tonalElevation = if (isSelected) 4.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = filter.icon(),
                contentDescription = null,
                tint = if (isSelected) Color.White else accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = filter.displayName,
                color = if (isSelected) Color.White else CosmosTextPrimary,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = if (isSelected) Color.Black.copy(alpha = 0.25f) else CosmosSurfaceVariant
            ) {
                Text(
                    text = count.toString(),
                    color = if (isSelected) Color.White else CosmosTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun TopicGridCard(
    filter: HomeCategoryFilter,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = filter.accentColor()
    Surface(
        modifier = modifier
            .heightIn(min = 108.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .testTag("home_topic_grid_card_${filter.id}"),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) accent.copy(alpha = 0.16f) else CosmosSurface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) accent else Color.White.copy(alpha = 0.07f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = filter.icon(),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "$count ${if (count == 1) "file" else "files"}",
                    color = if (isSelected) Color.White else CosmosTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = filter.displayName,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = filter.tagline,
                color = CosmosTextSecondary,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActiveCategoryBanner(
    filter: HomeCategoryFilter,
    resultCount: Int,
    onClearFilter: () -> Unit
) {
    val accent = filter.accentColor()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_active_filter_banner"),
        shape = RoundedCornerShape(18.dp),
        color = CosmosSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.20f),
                            CosmosSurface
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = filter.icon(),
                            contentDescription = filter.displayName,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = filter.displayName,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = filter.tagline,
                            color = CosmosTextSecondary,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 16.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Surface(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onClearFilter() }
                        .testTag("home_clear_category_filter_button"),
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear category filter",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Clear",
                            color = Color.White,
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
fun FeaturedSection(
    article: Article,
    onReadNowClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val categoryAccent = remember(article.category) {
        HomeCategoryFilter.resolveFilterForArticle(article).accentColor()
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onReadNowClick() }
            .testTag("home_featured_card"),
        shape = RoundedCornerShape(20.dp),
        color = CosmosSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                AsyncImage(
                    model = article.imageUrl,
                    contentDescription = article.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Featured Tag overlay on top left
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    shape = RoundedCornerShape(99.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, categoryAccent.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "FEATURED STORY",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                // Favorite Button overlay on top right
                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .background(Color.Black.copy(alpha = 0.5f), shape = RoundedCornerShape(99.dp))
                        .size(36.dp)
                        .testTag("favorite_button_featured_${article.id}")
                ) {
                    Icon(
                        imageVector = if (article.isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (article.isSaved) "Remove from favorites" else "Add to favorites",
                        tint = if (article.isSaved) CosmosPrimary else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = article.category.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = categoryAccent,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = article.title,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                lineHeight = 24.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = article.excerpt,
                style = MaterialTheme.typography.bodyMedium,
                color = CosmosTextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${article.publishDate} • ${article.readTime}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CosmosTextSecondary,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable { onFavoriteClick() }
                ) {
                    Icon(
                        imageVector = if (article.isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (article.isSaved) "Bookmarked" else "Bookmark",
                        tint = if (article.isSaved) CosmosPrimary else CosmosTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (article.isSaved) "In Favorites" else "Save Offline",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (article.isSaved) CosmosPrimary else CosmosTextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun LatestDiscoveryCard(
    article: Article,
    onCardClick: () -> Unit,
    onFavoriteClick: () -> Unit
) {
    val categoryAccent = remember(article.category) {
        HomeCategoryFilter.resolveFilterForArticle(article).accentColor()
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() }
            .testTag("discovery_card_${article.id}"),
        shape = RoundedCornerShape(16.dp),
        color = CosmosSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = article.imageUrl,
                contentDescription = article.title,
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(categoryAccent)
                        )
                        Text(
                            text = article.category.uppercase(),
                            color = categoryAccent,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = article.title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${article.publishDate} • ${article.readTime}",
                        color = CosmosTextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )

                    IconButton(
                        onClick = onFavoriteClick,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("home_favorite_button_${article.id}")
                    ) {
                        Icon(
                            imageVector = if (article.isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (article.isSaved) "Remove from favorites" else "Add to favorites",
                            tint = if (article.isSaved) CosmosPrimary else CosmosTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
