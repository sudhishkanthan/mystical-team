package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Article
import com.example.ui.theme.*
import com.example.ui.viewmodel.MysticalViewModel
import kotlinx.coroutines.launch

@Composable
fun SavedArticlesScreen(
    viewModel: MysticalViewModel,
    onNavigateToArticle: (String) -> Unit,
    onNavigateToExplore: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val savedFilter by viewModel.savedFilter.collectAsState()
    val savedArticles by viewModel.savedFilteredArticles.collectAsState()
    val allSavedArticles by viewModel.savedArticles.collectAsState()
    val savedSearchQuery by viewModel.savedSearchQuery.collectAsState()
    val isSearchExpanded by viewModel.isSavedSearchExpanded.collectAsState()
    val savedSortOrder by viewModel.savedSortOrder.collectAsState()

    var showOptionsMenu by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val filterChips = listOf(
        "All",
        "Paranormal",
        "History",
        "Science",
        "Manuscripts",
        "Archaeology",
        "Space Exploration"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CosmosBackground)
            .testTag("saved_articles_container")
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Sticky Header App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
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
                                viewModel.setSavedSearchExpanded(false)
                                viewModel.setSavedSearchQuery("")
                            },
                            modifier = Modifier.testTag("saved_search_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Close search",
                                tint = Color.White
                            )
                        }

                        TextField(
                            value = savedSearchQuery,
                            onValueChange = { viewModel.setSavedSearchQuery(it) },
                            placeholder = {
                                Text(
                                    text = "Search offline favorites...",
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
                                if (savedSearchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { viewModel.setSavedSearchQuery("") },
                                        modifier = Modifier.testTag("saved_search_clear_button")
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
                                .testTag("saved_search_input")
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = {
                                viewModel.setSavedFilter("All")
                                viewModel.setSavedSearchQuery("")
                            },
                            modifier = Modifier.testTag("saved_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = "Favorites",
                                tint = CosmosPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "Favorites",
                                style = MaterialTheme.typography.displayLarge,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(CosmosGreenActive, RoundedCornerShape(99.dp))
                                )
                                Text(
                                    text = "${allSavedArticles.size} Saved • Available Offline",
                                    color = CosmosTextSecondary,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { viewModel.setSavedSearchExpanded(true) },
                            modifier = Modifier.testTag("saved_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search Favorites",
                                tint = Color.White
                            )
                        }

                        Box {
                            IconButton(
                                onClick = { showOptionsMenu = true },
                                modifier = Modifier.testTag("saved_options_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Favorites Options",
                                    tint = Color.White
                                )
                            }

                            DropdownMenu(
                                expanded = showOptionsMenu,
                                onDismissRequest = { showOptionsMenu = false },
                                modifier = Modifier.background(CosmosSurface)
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Sort: Recently Added" + if (savedSortOrder == "Recent") " ✓" else "",
                                            color = Color.White
                                        )
                                    },
                                    onClick = {
                                        viewModel.setSavedSortOrder("Recent")
                                        showOptionsMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Sort: Title (A–Z)" + if (savedSortOrder == "Title") " ✓" else "",
                                            color = Color.White
                                        )
                                    },
                                    onClick = {
                                        viewModel.setSavedSortOrder("Title")
                                        showOptionsMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Sort: Category" + if (savedSortOrder == "Category") " ✓" else "",
                                            color = Color.White
                                        )
                                    },
                                    onClick = {
                                        viewModel.setSavedSortOrder("Category")
                                        showOptionsMenu = false
                                    }
                                )
                                if (allSavedArticles.isNotEmpty()) {
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "Clear All Favorites",
                                                color = Color(0xFFEF5350)
                                            )
                                        },
                                        onClick = {
                                            viewModel.clearAllBookmarks()
                                            showOptionsMenu = false
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar("Cleared all saved favorites")
                                            }
                                        },
                                        modifier = Modifier.testTag("clear_all_favorites_menu_item")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bookmark Filter row
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
                    .testTag("saved_filters_row"),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filterChips) { filter ->
                    val isActive = filter.equals(savedFilter, ignoreCase = true)
                    Surface(
                        modifier = Modifier
                            .clickable { viewModel.setSavedFilter(filter) }
                            .testTag("saved_filter_chip_$filter"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (isActive) CosmosPrimary else CosmosSurface,
                        border = if (isActive) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                    ) {
                        Text(
                            text = filter,
                            color = if (isActive) Color.White else CosmosTextSecondary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .testTag("saved_articles_list"),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (savedArticles.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp, vertical = 48.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = CosmosSurface,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                                modifier = Modifier.size(80.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.FavoriteBorder,
                                        contentDescription = "No saved favorites",
                                        tint = CosmosPrimary.copy(alpha = 0.7f),
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (savedFilter == "All" && savedSearchQuery.isBlank()) {
                                    "No Favorites Saved Yet"
                                } else {
                                    "No saved mysteries in this category."
                                },
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Bookmark articles and paranormal mysteries to read them anytime—even when you're offline.",
                                color = CosmosTextSecondary,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = {
                                    if (savedFilter != "All" || savedSearchQuery.isNotBlank()) {
                                        viewModel.setSavedFilter("All")
                                        viewModel.setSavedSearchQuery("")
                                    } else {
                                        onNavigateToExplore()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CosmosPrimary,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("saved_empty_action_button")
                            ) {
                                Text(
                                    text = if (savedFilter != "All" || savedSearchQuery.isNotBlank()) {
                                        "Show All Favorites"
                                    } else {
                                        "Explore Mysteries"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    items(savedArticles, key = { it.id }) { article ->
                        SavedArticleCard(
                            article = article,
                            onCardClick = {
                                viewModel.setActiveArticle(article.id)
                                onNavigateToArticle(article.id)
                            },
                            onRemoveBookmark = {
                                viewModel.toggleSaveArticle(article.id, true)
                                coroutineScope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Removed \"${article.title}\" from Favorites",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.toggleSaveArticle(article.id, false)
                                    }
                                }
                            }
                        )
                    }

                    // End of mysteries visual block
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Offline storage verified",
                                tint = CosmosGreenActive.copy(alpha = 0.6f),
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "You've reached the end of your saved mysteries.",
                                color = CosmosTextSecondary,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "All ${savedArticles.size} bookmarked items are cached locally via Room.",
                                color = CosmosTextSecondary.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }
}

@Composable
fun SavedArticleCard(
    article: Article,
    onCardClick: () -> Unit,
    onRemoveBookmark: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clickable { onCardClick() }
            .testTag("saved_card_${article.id}"),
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
                    .size(96.dp)
                    .clip(RoundedCornerShape(12.dp)),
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = article.category.uppercase(),
                            color = CosmosPrimaryList,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = CosmosGreenActive.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "OFFLINE",
                                color = CosmosGreenActive,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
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
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = article.excerpt,
                        color = CosmosTextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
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
                        onClick = onRemoveBookmark,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("saved_remove_button_${article.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Remove Bookmark",
                            tint = CosmosPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
