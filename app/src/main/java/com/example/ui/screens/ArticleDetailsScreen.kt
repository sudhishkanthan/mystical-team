package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Article
import com.example.ui.theme.*
import com.example.ui.viewmodel.MysticalViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleDetailsScreen(
    viewModel: MysticalViewModel,
    articleId: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val articles by viewModel.allArticles.collectAsState()
    val commentsCountMap by viewModel.commentsCountMap.collectAsState()
    val commentsListMap by viewModel.commentsListMap.collectAsState()

    val article = articles.find { it.id == articleId }

    // Adjustable text scale state
    var textScale by remember { mutableStateOf(1.0f) }
    val baseFontSize = 16.sp
    val baseLineHeight = 24.sp

    // Comments bottom sheet/dialog visible state
    var showCommentsSheet by remember { mutableStateOf(false) }
    var commentText by remember { mutableStateOf("") }

    if (article == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CosmosBackground),
            contentAlignment = Alignment.Center
        ) {
            Text("Mystery lost in space-time...", color = Color.White)
        }
        return
    }

    val commentsCount = commentsCountMap[articleId] ?: 0
    val commentsList = commentsListMap[articleId] ?: emptyList()

    val listState = rememberLazyListState()
    val paragraphs = remember(article.content) {
        article.content.split("\n\n").filter { it.isNotBlank() }
    }

    // Calculate continuous scroll progress (0f..1f) across the mystery/historical account
    val rawScrollProgress by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            if (totalItems == 0) {
                0f
            } else if (!listState.canScrollForward &&
                (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0)
            ) {
                1f
            } else if (!listState.canScrollBackward) {
                0f
            } else {
                val visibleItems = layoutInfo.visibleItemsInfo
                if (visibleItems.isEmpty()) {
                    0f
                } else {
                    val avgItemSize = visibleItems.map { it.size }.average().toFloat().coerceAtLeast(1f)
                    val estimatedTotalHeight = avgItemSize * totalItems
                    val viewportHeight = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).toFloat()
                    val maxScrollableDistance = (estimatedTotalHeight - viewportHeight).coerceAtLeast(1f)
                    val currentScrollDistance =
                        (listState.firstVisibleItemIndex * avgItemSize) + listState.firstVisibleItemScrollOffset
                    (currentScrollDistance / maxScrollableDistance).coerceIn(0f, 1f)
                }
            }
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = rawScrollProgress,
        label = "article_reading_progress_animation"
    )
    val progressPercentage = (animatedProgress * 100).roundToInt().coerceIn(0, 100)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CosmosBackground)
            .testTag("article_details_container")
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 90.dp) // Space for floating bottom bar
                .testTag("article_scroll_list"),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Header Hero Banner Image
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                ) {
                    AsyncImage(
                        model = article.imageUrl,
                        contentDescription = article.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    // Overlay top and bottom gradients
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.5f),
                                        Color.Transparent,
                                        CosmosBackground
                                    ),
                                    startY = 0f
                                )
                            )
                    )

                    // Transluncent Back button
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .padding(top = 48.dp, start = 16.dp)
                            .size(40.dp)
                            .align(Alignment.TopStart)
                            .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(99.dp))
                            .testTag("article_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }

                    // Translucent Bookmark toggle button
                    IconButton(
                        onClick = {
                            viewModel.toggleSaveArticle(article.id, article.isSaved)
                            val statusMsg = if (article.isSaved) "Mystery removed from Favorites." else "Mystery saved to Favorites for offline reading."
                            Toast.makeText(context, statusMsg, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .padding(top = 48.dp, end = 16.dp)
                            .size(40.dp)
                            .align(Alignment.TopEnd)
                            .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(99.dp))
                            .testTag("article_detail_bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (article.isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Toggle Bookmark",
                            tint = if (article.isSaved) CosmosPrimary else Color.White
                        )
                    }
                }
            }

            // Article Meta Header & Subtitles
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    // Category & Exclusive badges
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = CosmosPrimary
                        ) {
                            Text(
                                text = article.category.uppercase(),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                        ) {
                            Text(
                                text = "Exclusive",
                                color = CosmosTextSecondary,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Title
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        lineHeight = 36.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Author meta block and schedule timer bubble
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = article.authorAvatar,
                                contentDescription = article.author,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(99.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = article.author,
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = article.publishDate,
                                    color = CosmosTextSecondary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CosmosSurface,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info, // scheduled read representative
                                    contentDescription = "Read hours",
                                    tint = CosmosPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = article.readTime,
                                    color = CosmosTextSecondary,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Divider(color = Color.White.copy(alpha = 0.08f), thickness = 1.dp)
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // Body content paragraphs (each paragraph as an item for granular scroll progress)
            itemsIndexed(paragraphs) { index, para ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    if (index == 0 && para.length > 1) {
                        val dropCap = para.substring(0, 1)
                        val remainingText = para.substring(1)

                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = dropCap,
                                fontFamily = FontFamily.Serif,
                                fontSize = (52 * textScale).sp,
                                fontWeight = FontWeight.Bold,
                                color = CosmosPrimary,
                                modifier = Modifier.padding(end = 8.dp, bottom = 4.dp)
                            )
                            Text(
                                text = remainingText,
                                fontSize = (baseFontSize.value * textScale).sp,
                                lineHeight = (baseLineHeight.value * textScale).sp,
                                color = CosmosTextSecondary,
                                fontStyle = FontStyle.Normal,
                                fontWeight = FontWeight.Light
                            )
                        }
                    } else {
                        Text(
                            text = para,
                            fontSize = (baseFontSize.value * textScale).sp,
                            lineHeight = (baseLineHeight.value * textScale).sp,
                            color = CosmosTextSecondary,
                            fontWeight = FontWeight.Light
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // Block Quote section
            article.quote?.let { quoteText ->
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .background(Color.White.copy(alpha = 0.02f), RoundedCornerShape(4.dp))
                            .drawBehindLinearBorder(CosmosPrimary, 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(start = 24.dp, top = 16.dp, bottom = 16.dp, end = 16.dp)
                        ) {
                            Text(
                                text = "“",
                                fontSize = 54.sp,
                                fontFamily = FontFamily.Serif,
                                color = CosmosPrimary.copy(alpha = 0.25f),
                                modifier = Modifier.offset(y = (-20).dp)
                            )
                            Text(
                                text = quoteText,
                                style = MaterialTheme.typography.bodyLarge,
                                fontFamily = FontFamily.Serif,
                                fontStyle = FontStyle.Italic,
                                color = Color.White,
                                lineHeight = 28.sp,
                                modifier = Modifier.offset(y = (-26).dp)
                            )
                            article.quoteAuthor?.let { author ->
                                Text(
                                    text = "— $author",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CosmosTextSecondary,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.offset(y = (-14).dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            // Inline image section
            article.inlineImageUrl?.let { inlineUrl ->
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = CosmosSurface)
                    ) {
                        Column {
                            AsyncImage(
                                model = inlineUrl,
                                contentDescription = "Inline illustration graph",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f),
                                contentScale = ContentScale.Crop
                            )
                            article.inlineImageCaption?.let { caption ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(alpha = 0.4f))
                                        .padding(10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = caption,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CosmosTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pinned Top Visual Reading Progress Indicator
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .testTag("article_reading_progress_container"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Edge Linear Progress Bar with Cosmic Accent
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .semantics {
                        contentDescription = "Reading progress $progressPercentage percent"
                    }
                    .testTag("article_reading_progress_bar"),
                color = CosmosPrimary,
                trackColor = CosmosSurfaceVariant.copy(alpha = 0.7f),
                strokeCap = StrokeCap.Round
            )

            // Floating Reading Status Pill
            Surface(
                modifier = Modifier
                    .padding(top = 48.dp)
                    .testTag("article_reading_progress_badge"),
                shape = RoundedCornerShape(99.dp),
                color = CosmosSurface.copy(alpha = 0.88f),
                tonalElevation = 4.dp,
                border = BorderStroke(
                    1.dp,
                    if (progressPercentage >= 100) CosmosPrimary.copy(alpha = 0.6f)
                    else Color.White.copy(alpha = 0.12f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                color = if (progressPercentage >= 100) Color(0xFF34D399) else CosmosPrimary,
                                shape = CircleShape
                            )
                    )
                    Text(
                        text = if (progressPercentage >= 100) "MYSTERY COMPLETED • 100%" else "$progressPercentage% READ",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("article_reading_progress_text")
                    )
                }
            }
        }

        // Floating Bottom Row Action Bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(CosmosBackground)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .testTag("floating_action_bar"),
            shape = RoundedCornerShape(20.dp),
            color = CosmosSurface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Resize fonts scale button
                IconButton(
                    onClick = {
                        textScale = if (textScale >= 1.3f) 0.9f else textScale + 0.15f
                    },
                    modifier = Modifier.testTag("action_text_scale")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Menu, // font scale rep
                            contentDescription = "Font Scale",
                            tint = CosmosTextSecondary
                        )
                        Text(
                            text = "Text",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 8.sp,
                            color = CosmosTextSecondary
                        )
                    }
                }

                Divider(
                    color = Color.White.copy(alpha = 0.15f),
                    modifier = Modifier
                        .height(24.dp)
                        .width(1.dp)
                )

                // Save action
                IconButton(
                    onClick = {
                        viewModel.toggleSaveArticle(article.id, article.isSaved)
                        val msg = if (article.isSaved) "Unsaved" else "Saved"
                        Toast.makeText(context, "$msg bookmarked", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("action_bookmark_toggle")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (article.isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Save mystery",
                            tint = if (article.isSaved) CosmosPrimary else CosmosTextSecondary
                        )
                        Text(
                            text = if (article.isSaved) "Saved" else "Save",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 8.sp,
                            color = CosmosTextSecondary
                        )
                    }
                }

                // Comment action
                IconButton(
                    onClick = { showCommentsSheet = true },
                    modifier = Modifier.testTag("action_comment_trigger")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BadgedBox(
                            badge = {
                                Badge(containerColor = CosmosPrimary, contentColor = Color.White) {
                                    Text(text = commentsCount.toString())
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.MailOutline, // Speech/Comments alternative
                                contentDescription = "Comments board",
                                tint = CosmosTextSecondary
                            )
                        }
                        Text(
                            text = "Comment",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 8.sp,
                            color = CosmosTextSecondary
                        )
                    }
                }

                // Share Primary Action Button
                Button(
                    onClick = {
                        val shareIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, "Unravel this mystery with me: ${article.title} - ${article.excerpt}")
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Mystery"))
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CosmosPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("action_share_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Share",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Animated dialog simulating comments board
        if (showCommentsSheet) {
            AlertDialog(
                onDismissRequest = { showCommentsSheet = false },
                title = {
                    Text(
                        text = "Hypotheses ($commentsCount)",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                    ) {
                        // Comments Feed List
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (commentsList.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("No hypotheses yet. Submit yours!", color = CosmosTextSecondary)
                                    }
                                }
                            } else {
                                items(commentsList) { comment ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = CosmosSurfaceVariant),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .background(CosmosPrimary, RoundedCornerShape(99.dp))
                                                )
                                                Text(
                                                    text = comment.first,
                                                    color = Color.White,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = comment.second,
                                                color = CosmosTextSecondary,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Input Field
                        TextField(
                            value = commentText,
                            onValueChange = { commentText = it },
                            placeholder = { Text("Ask a question, post a theory...", color = CosmosTextSecondary) },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = CosmosSurface,
                                unfocusedContainerColor = CosmosBackground,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedIndicatorColor = CosmosPrimary
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                if (commentText.isNotBlank()) {
                                    viewModel.addComment(articleId, "Explorer", commentText)
                                    commentText = ""
                                }
                            }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("comment_input_box")
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (commentText.isNotBlank()) {
                                viewModel.addComment(articleId, "Explorer", commentText)
                                commentText = ""
                            }
                        }
                    ) {
                        Text("Post Theories", color = CosmosPrimaryList)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCommentsSheet = false }) {
                        Text("Close", color = Color.White)
                    }
                },
                containerColor = CosmosSurface
            )
        }
    }
}

// Sideborder helper definition matching custom CSS
@Composable
fun Modifier.drawBehindLinearBorder(color: Color, width: androidx.compose.ui.unit.Dp): Modifier {
    return this.drawBehind {
        val strokeWidth = width.toPx()
        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(0f, 0f),
            end = androidx.compose.ui.geometry.Offset(0f, size.height),
            strokeWidth = strokeWidth
        )
    }
}
