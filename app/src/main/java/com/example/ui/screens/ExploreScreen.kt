package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Article
import com.example.ui.theme.*
import com.example.ui.viewmodel.MysticalViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    viewModel: MysticalViewModel,
    onNavigateToArticle: (String) -> Unit,
    onNavigateToSearch: (String?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val trendingTags = listOf("#Paranormal", "#AncientEgypt", "#AI_Ethics", "#ColdWar", "#MarsMission")
    val topicArticles by viewModel.topicArticles.collectAsState()
    val filteredDiscoveries by viewModel.exploreFilteredDiscoveries.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CosmosBackground)
            .testTag("explore_screen_container")
    ) {
        // Sticky Search Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Explore",
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Surface(
                    modifier = Modifier
                        .clickable { onNavigateToSearch(searchQuery.ifBlank { null }) }
                        .testTag("explore_open_search_results_button"),
                    shape = RoundedCornerShape(99.dp),
                    color = CosmosPrimary.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, CosmosPrimary.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = CosmosPrimaryList,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Full DB Search",
                            color = CosmosPrimaryList,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Search Input Text Bar
                TextField(
                    value = searchQuery,
                    onValueChange = {
                        viewModel.setSearchQuery(it)
                        viewModel.setSearchResultsQuery(it)
                    },
                    placeholder = {
                        Text(
                            text = "History, paranormal, cosmos...",
                            color = CosmosTextSecondary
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
                        if (searchQuery.isNotEmpty()) {
                            TextButton(
                                onClick = { onNavigateToSearch(searchQuery) },
                                modifier = Modifier.testTag("explore_view_all_results_button")
                            ) {
                                Text(
                                    text = "View All",
                                    color = CosmosPrimaryList,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    },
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
                        .testTag("explore_search_input")
                )

                // Voice Mic dictation button
                IconButton(
                    onClick = {
                        viewModel.setSearchQuery("#Paranormal")
                        viewModel.setSearchResultsQuery("Paranormal")
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = CosmosSurface
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("explore_mic_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu, // Simple Mic alternative representation
                        contentDescription = "Voice search",
                        tint = Color.White
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Trending Now Section
            item {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                    Text(
                        text = "Trending Now",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                    )

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(trendingTags) { tag ->
                            val isActive = searchQuery.contains(tag, ignoreCase = true)
                            Surface(
                                modifier = Modifier
                                    .clickable {
                                        viewModel.setSearchQuery(tag)
                                        viewModel.setSearchResultsQuery(tag.removePrefix("#"))
                                        onNavigateToSearch(tag.removePrefix("#"))
                                    }
                                    .testTag("trending_tag_$tag"),
                                shape = RoundedCornerShape(99.dp),
                                color = if (isActive) CosmosPrimary else CosmosSurface,
                                border = if (isActive) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star, // Spark/Trending signal representation
                                        contentDescription = "Trending icon",
                                        tint = if (isActive) Color.White else CosmosPrimaryList,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tag,
                                        color = if (isActive) Color.White else CosmosTextSecondary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Browse By Topic Section (Vertical / grid matching cards)
            item {
                Text(
                    text = "Browse by Topic",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 12.dp)
                )
            }

            // Grid cards representing Topics
            if (topicArticles.isNotEmpty()) {
                val chunkedTopics = topicArticles.chunked(2)
                items(chunkedTopics) { rowList ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowList.forEach { topic ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(4f / 5f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        viewModel.setActiveArticle(topic.id)
                                        onNavigateToArticle(topic.id)
                                    }
                                    .testTag("topic_card_${topic.id}")
                            ) {
                                AsyncImage(
                                    model = topic.imageUrl,
                                    contentDescription = topic.title,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f)),
                                                startY = 100f
                                            )
                                        )
                                )

                                IconButton(
                                    onClick = {
                                        viewModel.toggleSaveArticle(topic.id, topic.isSaved)
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .size(34.dp)
                                        .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
                                        .testTag("topic_favorite_button_${topic.id}")
                                ) {
                                    Icon(
                                        imageVector = if (topic.isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = if (topic.isSaved) "Remove topic from favorites" else "Save topic to favorites",
                                        tint = if (topic.isSaved) CosmosPrimary else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.BottomStart)
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = topic.title,
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = topic.excerpt,
                                        color = CosmosTextSecondary,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        // Handle odd final items elegantly inside chunks
                        if (rowList.size < 2) {
                            Box(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Recent Discoveries Header Section
            item {
                Text(
                    text = "Recent Discoveries",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(start = 20.dp, top = 22.dp, end = 20.dp, bottom = 12.dp)
                )
            }

            // Recent discover feeds list
            items(filteredDiscoveries, key = { it.id }) { discovery ->
                RecentDiscoveryRow(
                    article = discovery,
                    onClick = {
                        viewModel.setActiveArticle(discovery.id)
                        onNavigateToArticle(discovery.id)
                    },
                    onFavoriteClick = {
                        viewModel.toggleSaveArticle(discovery.id, discovery.isSaved)
                    }
                )
            }
        }
    }
}

@Composable
fun RecentDiscoveryRow(
    article: Article,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .clickable { onClick() }
            .testTag("recent_row_${article.id}"),
        shape = RoundedCornerShape(12.dp),
        color = CosmosSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when(article.category.uppercase()) {
                        "HISTORY" -> Icons.Default.Info
                        "SCIENCE" -> Icons.Default.ThumbUp
                        "ARCHAEOLOGY" -> Icons.Default.Home
                        "PHYSICS" -> Icons.Default.PlayArrow
                        else -> Icons.Default.LocationOn
                    },
                    contentDescription = article.category,
                    tint = CosmosPrimaryList,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = article.title,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${article.category} • ${article.publishDate}",
                    color = CosmosTextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            IconButton(
                onClick = onFavoriteClick,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("explore_favorite_button_${article.id}")
            ) {
                Icon(
                    imageVector = if (article.isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (article.isSaved) "Remove from favorites" else "Add to favorites",
                    tint = if (article.isSaved) CosmosPrimary else CosmosTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = "View detail",
                tint = CosmosTextSecondary
            )
        }
    }
}
