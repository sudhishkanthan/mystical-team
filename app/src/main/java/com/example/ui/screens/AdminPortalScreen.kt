package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.firebase.AUTHORIZED_ADMIN_EMAIL
import com.example.data.model.Article
import com.example.ui.auth.GoogleSignInButton
import com.example.ui.theme.*
import com.example.ui.viewmodel.MysticalViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPortalScreen(
    viewModel: MysticalViewModel,
    onBackClick: () -> Unit,
    onNavigateToArticle: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    val context = LocalContext.current
    val isAuthorizedAdmin by viewModel.isAuthorizedAdmin.collectAsState()
    val isSignedInWithGoogle by viewModel.isSignedInWithGoogle.collectAsState()
    val authUserEmail by viewModel.authUserEmail.collectAsState()

    // Strict Admin Gate: Only the manually configured admin email can view or control the Admin Portal
    if (!isAuthorizedAdmin) {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .background(CosmosBackground)
                .testTag("admin_restricted_screen"),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            "Access Restricted",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("admin_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = CosmosSurface)
                )
            },
            containerColor = CosmosBackground
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = CosmosSurface,
                    border = BorderStroke(1.5.dp, CosmosPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked",
                            tint = CosmosPrimary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Private Section",
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "You do not have permission to view this section.",
                            color = CosmosTextSecondary,
                            fontSize = 13.sp
                        )
                        if (!isSignedInWithGoogle) {
                            GoogleSignInButton(
                                onAuthSuccess = {
                                    viewModel.refreshAuthState()
                                    Toast.makeText(context, "Signed in with Google", Toast.LENGTH_SHORT).show()
                                },
                                onAuthError = { err ->
                                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedButton(
                            onClick = onBackClick,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Go Back", color = Color.White)
                        }
                    }
                }
            }
        }
        return
    }

    val isSyncing by viewModel.isSyncing.collectAsState()
    val syncError by viewModel.syncError.collectAsState()
    val allArticles by viewModel.allArticles.collectAsState()
    val activeTab by viewModel.adminActiveTab.collectAsState()
    val editingArticleId by viewModel.adminEditingArticleId.collectAsState()

    // Manage Tab search & filter states
    var manageSearchQuery by remember { mutableStateOf("") }
    var manageFilter by remember { mutableStateOf("All") }
    var articlePendingDelete by remember { mutableStateOf<Article?>(null) }

    // Form inputs state for Create / Edit Post Studio
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Paranormal") }
    var excerpt by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("Admin") }
    var publishDate by remember { mutableStateOf("Just now") }
    var authorAvatar by remember { mutableStateOf("https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&q=80&w=256") }
    var imageUrl by remember { mutableStateOf("https://images.unsplash.com/photo-1451187580459-43490279c0fa?auto=format&fit=crop&q=80&w=1080") }
    var inlineImageUrl by remember { mutableStateOf("") }
    var inlineImageCaption by remember { mutableStateOf("") }
    var readTime by remember { mutableStateOf("5 min read") }
    var quote by remember { mutableStateOf("") }
    var quoteAuthor by remember { mutableStateOf("") }

    // Placement Flags
    var isFeatured by remember { mutableStateOf(false) }
    var isRecentDiscovery by remember { mutableStateOf(true) }
    var isTopic by remember { mutableStateOf(false) }

    var lastSavedArticleId by remember { mutableStateOf<String?>(null) }
    var wasEditingExisting by remember { mutableStateOf(false) }
    var uploadSuccess by remember { mutableStateOf(false) }

    // Helper to reset form to blank new post
    val resetFormToNew = {
        title = ""
        category = "Paranormal"
        excerpt = ""
        content = ""
        author = "Admin"
        publishDate = "Just now"
        authorAvatar = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&q=80&w=256"
        imageUrl = "https://images.unsplash.com/photo-1451187580459-43490279c0fa?auto=format&fit=crop&q=80&w=1080"
        inlineImageUrl = ""
        inlineImageCaption = ""
        readTime = "5 min read"
        quote = ""
        quoteAuthor = ""
        isFeatured = false
        isRecentDiscovery = true
        isTopic = false
        uploadSuccess = false
    }

    // Populate form fields whenever editingArticleId changes
    LaunchedEffect(editingArticleId, allArticles) {
        if (editingArticleId != null) {
            val target = allArticles.find { it.id == editingArticleId }
            if (target != null) {
                title = target.title
                category = target.category
                excerpt = target.excerpt
                content = target.content
                author = target.author
                publishDate = target.publishDate
                authorAvatar = target.authorAvatar
                imageUrl = target.imageUrl
                inlineImageUrl = target.inlineImageUrl ?: ""
                inlineImageCaption = target.inlineImageCaption ?: ""
                readTime = target.readTime
                quote = target.quote ?: ""
                quoteAuthor = target.quoteAuthor ?: ""
                isFeatured = target.isFeatured
                isRecentDiscovery = target.isRecentDiscovery
                isTopic = target.isTopic
                uploadSuccess = false
            }
        }
    }

    val categories = listOf(
        "Paranormal",
        "Historical Mysteries",
        "Scientific Breakthroughs",
        "Space & Cosmos",
        "Archaeology & Artifacts",
        "History",
        "Science",
        "Space",
        "Physics",
        "Archaeology",
        "Space Exploration",
        "Technology",
        "Art History",
        "Manuscripts"
    )
    var expandedCategoryDropdown by remember { mutableStateOf(false) }

    val imagePresets = listOf(
        "Cosmic Nebula" to "https://images.unsplash.com/photo-1451187580459-43490279c0fa?auto=format&fit=crop&q=80&w=1080",
        "Paranormal Mist" to "https://images.unsplash.com/photo-1509198397868-475647b2a1e5?auto=format&fit=crop&q=80&w=1080",
        "Ancient Ruins" to "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?auto=format&fit=crop&q=80&w=1080",
        "Quantum Anomaly" to "https://images.unsplash.com/photo-1635070041078-e363dbe005cb?auto=format&fit=crop&q=80&w=1080",
        "Deep Space" to "https://images.unsplash.com/photo-1462331940025-496dfbfc7564?auto=format&fit=crop&q=80&w=1080"
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(CosmosBackground),
        topBar = {
            Column(modifier = Modifier.background(CosmosSurface)) {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Admin Control Center",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = CosmosPrimary.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, CosmosPrimary)
                            ) {
                                Text(
                                    text = "ADMIN",
                                    color = CosmosPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("admin_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                    },
                    actions = {
                        if (activeTab != 1 || editingArticleId != null) {
                            TextButton(
                                onClick = {
                                    resetFormToNew()
                                    viewModel.setAdminTab(1, null)
                                },
                                modifier = Modifier.testTag("admin_top_new_post_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "New Post",
                                    tint = CosmosPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Post", color = CosmosPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = CosmosSurface,
                        titleContentColor = Color.White
                    )
                )

                // Segmented CMS Mode Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminTabPill(
                        title = "Manage (${allArticles.size})",
                        isSelected = activeTab == 0,
                        onClick = {
                            uploadSuccess = false
                            viewModel.setAdminTab(0, editingArticleId)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_tab_manage")
                    )
                    AdminTabPill(
                        title = if (editingArticleId != null) "Edit Post" else "Create Post",
                        isSelected = activeTab == 1,
                        onClick = {
                            uploadSuccess = false
                            viewModel.setAdminTab(1, editingArticleId)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_tab_editor")
                    )
                    AdminTabPill(
                        title = "Live Preview",
                        isSelected = activeTab == 2,
                        onClick = {
                            uploadSuccess = false
                            viewModel.setAdminTab(2, editingArticleId)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_tab_preview")
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(CosmosBackground)
        ) {
            if (uploadSuccess) {
                // Success State View overlay
                Card(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                        .fillMaxWidth()
                        .testTag("upload_success_card"),
                    colors = CardDefaults.cardColors(containerColor = CosmosSurface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CosmosPrimary.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .padding(24.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(64.dp),
                            shape = RoundedCornerShape(32.dp),
                            color = CosmosPrimary.copy(alpha = 0.2f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Success",
                                    tint = CosmosPrimary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }

                        Text(
                            if (wasEditingExisting) "Post Updated Successfully!" else "Article Transmitted Successfully!",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Text(
                            if (wasEditingExisting) {
                                "Your edits to \"$title\" have been saved in the local Room database and updated across all app feeds."
                            } else {
                                "Your new post \"$title\" has been saved and published live across the app feeds. Ready for Firebase & Cloudflare sync."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = CosmosTextSecondary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    uploadSuccess = false
                                    viewModel.setAdminTab(0, null)
                                },
                                border = BorderStroke(1.dp, CosmosPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("success_manage_posts_button")
                            ) {
                                Text("Manage Posts", color = CosmosPrimary, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    resetFormToNew()
                                    viewModel.setAdminTab(1, null)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CosmosPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reset_form_button")
                            ) {
                                Text("Create Another", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (lastSavedArticleId != null) {
                            TextButton(
                                onClick = { onNavigateToArticle(lastSavedArticleId!!) },
                                modifier = Modifier.testTag("view_published_article_button")
                            ) {
                                Text("Open Live Article in Reader", color = CosmosPrimary, fontWeight = FontWeight.Bold)
                            }
                        }

                        TextButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("admin_portal_exit_button")
                        ) {
                            Text("Go back to Profile", color = CosmosTextSecondary)
                        }
                    }
                }
            } else {
                when (activeTab) {
                    0 -> {
                        // TAB 0: MANAGE & CONTROL POSTS / NEWS
                        val filterOptions = listOf("All", "Featured", "Discoveries", "Topics", "Paranormal", "History", "Science", "Space", "Archaeology", "Physics")
                        val filteredManageList = remember(allArticles, manageSearchQuery, manageFilter) {
                            val byCategory = when (manageFilter) {
                                "All" -> allArticles
                                "Featured" -> allArticles.filter { it.isFeatured }
                                "Discoveries" -> allArticles.filter { it.isRecentDiscovery }
                                "Topics" -> allArticles.filter { it.isTopic }
                                else -> allArticles.filter { it.category.equals(manageFilter, ignoreCase = true) }
                            }
                            if (manageSearchQuery.isBlank()) {
                                byCategory
                            } else {
                                byCategory.filter {
                                    it.title.contains(manageSearchQuery, ignoreCase = true) ||
                                        it.category.contains(manageSearchQuery, ignoreCase = true) ||
                                        it.author.contains(manageSearchQuery, ignoreCase = true) ||
                                        it.excerpt.contains(manageSearchQuery, ignoreCase = true)
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("admin_manage_posts_list"),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Search & Quick Action Header
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Control & Manage Posts / News",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "Tap any post to edit content, placements, or delete",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = CosmosTextSecondary
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                viewModel.restoreDefaultSeedArticles()
                                                Toast.makeText(context, "Verified default mysteries in database", Toast.LENGTH_SHORT).show()
                                            }
                                        ) {
                                            Text("Restore Seeds", color = CosmosPrimary, fontSize = 12.sp)
                                        }
                                    }

                                    OutlinedTextField(
                                        value = manageSearchQuery,
                                        onValueChange = { manageSearchQuery = it },
                                        placeholder = { Text("Search posts by title, category, or author...", color = CosmosTextSecondary, fontSize = 13.sp) },
                                        leadingIcon = {
                                            Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = CosmosTextSecondary)
                                        },
                                        trailingIcon = {
                                            if (manageSearchQuery.isNotEmpty()) {
                                                IconButton(onClick = { manageSearchQuery = "" }) {
                                                    Icon(imageVector = Icons.Default.Close, contentDescription = "Clear", tint = CosmosTextSecondary)
                                                }
                                            }
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CosmosPrimary,
                                            unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                                            focusedContainerColor = CosmosSurface,
                                            unfocusedContainerColor = CosmosSurface,
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_manage_search_input")
                                    )

                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(filterOptions) { option ->
                                            val selected = manageFilter == option
                                            Surface(
                                                shape = RoundedCornerShape(99.dp),
                                                color = if (selected) CosmosPrimary else CosmosSurface,
                                                border = BorderStroke(1.dp, if (selected) CosmosPrimary else Color.White.copy(alpha = 0.1f)),
                                                modifier = Modifier.clickable { manageFilter = option }
                                            ) {
                                                Text(
                                                    text = option,
                                                    color = if (selected) Color.White else CosmosTextSecondary,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (filteredManageList.isEmpty()) {
                                item {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 24.dp),
                                        shape = RoundedCornerShape(16.dp),
                                        color = CosmosSurface,
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text("No matching posts found", color = Color.White, fontWeight = FontWeight.Bold)
                                            Text("Create a new post or adjust your filter.", color = CosmosTextSecondary, fontSize = 13.sp)
                                            Button(
                                                onClick = {
                                                    resetFormToNew()
                                                    viewModel.setAdminTab(1, null)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = CosmosPrimary)
                                            ) {
                                                Text("Create New Post / News", color = Color.White)
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(filteredManageList, key = { it.id }) { article ->
                                    AdminPostControlCard(
                                        article = article,
                                        onEditClick = {
                                            viewModel.setAdminTab(1, article.id)
                                        },
                                        onViewClick = {
                                            onNavigateToArticle(article.id)
                                        },
                                        onDeleteClick = {
                                            articlePendingDelete = article
                                        },
                                        onToggleFeatured = {
                                            val next = !article.isFeatured
                                            viewModel.updateArticlePlacements(article, isFeatured = next)
                                            Toast.makeText(
                                                context,
                                                if (next) "Promoted to Main Featured Banner" else "Removed from Featured Banner",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        onToggleDiscovery = {
                                            val next = !article.isRecentDiscovery
                                            viewModel.updateArticlePlacements(article, isRecentDiscovery = next)
                                        },
                                        onToggleTopic = {
                                            val next = !article.isTopic
                                            viewModel.updateArticlePlacements(article, isTopic = next)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        // TAB 1: FULL POST / NEWS EDITOR & CREATOR STUDIO
                        val wordCount = remember(content) {
                            val trimmed = content.trim()
                            if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\s+")).size
                        }
                        val paragraphCount = remember(content) {
                            val trimmed = content.trim()
                            if (trimmed.isEmpty()) 0 else trimmed.split("\n\n").count { it.isNotBlank() }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Studio Mode Banner
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CosmosSurface,
                                border = BorderStroke(1.dp, CosmosPrimary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (editingArticleId != null) "Editing Existing Post / News" else "Create New Post / News",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = CosmosPrimary
                                        )
                                        Text(
                                            text = if (editingArticleId != null) {
                                                "Post ID: $editingArticleId • Changes update live across all tabs"
                                            } else {
                                                "Full editorial studio with hero images, drop-cap body, quotes & feed routing"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CosmosTextSecondary
                                        )
                                    }
                                    if (editingArticleId != null) {
                                        TextButton(
                                            onClick = {
                                                resetFormToNew()
                                                viewModel.setAdminTab(1, null)
                                            }
                                        ) {
                                            Text("New Post", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }

                            // 1. Article Title
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = { Text("Article / News Title") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_title"),
                                colors = adminTextFieldColors()
                            )

                            // 2. Category Selection (Dropdown + Quick Chips)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = category,
                                        onValueChange = { category = it },
                                        label = { Text("Category") },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("input_category_trigger"),
                                        trailingIcon = {
                                            TextButton(onClick = { expandedCategoryDropdown = true }) {
                                                Text("Presets", color = CosmosPrimary)
                                            }
                                        },
                                        colors = adminTextFieldColors()
                                    )

                                    DropdownMenu(
                                        expanded = expandedCategoryDropdown,
                                        onDismissRequest = { expandedCategoryDropdown = false },
                                        modifier = Modifier.background(CosmosSurface)
                                    ) {
                                        categories.forEach { cat ->
                                            DropdownMenuItem(
                                                text = { Text(cat, color = Color.White) },
                                                onClick = {
                                                    category = cat
                                                    expandedCategoryDropdown = false
                                                }
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    categories.forEach { cat ->
                                        val isSelected = category.equals(cat, ignoreCase = true)
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = if (isSelected) CosmosPrimary else CosmosSurface,
                                            border = BorderStroke(1.dp, if (isSelected) CosmosPrimary else Color.White.copy(alpha = 0.12f)),
                                            modifier = Modifier.clickable { category = cat }
                                        ) {
                                            Text(
                                                text = cat,
                                                color = if (isSelected) Color.White else CosmosTextSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // 3. Excerpt / Brief Summary
                            OutlinedTextField(
                                value = excerpt,
                                onValueChange = { excerpt = it },
                                label = { Text("Brief Excerpt Summary (Feed Subtitle)") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_excerpt"),
                                colors = adminTextFieldColors()
                            )

                            // 4. Author, Publish Date & Read Time
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = author,
                                    onValueChange = { author = it },
                                    label = { Text("Author Name") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("input_author"),
                                    colors = adminTextFieldColors()
                                )

                                OutlinedTextField(
                                    value = publishDate,
                                    onValueChange = { publishDate = it },
                                    label = { Text("Publish Date") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("input_publish_date"),
                                    colors = adminTextFieldColors()
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = readTime,
                                    onValueChange = { readTime = it },
                                    label = { Text("Read Time") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("input_read_time"),
                                    colors = adminTextFieldColors()
                                )

                                OutlinedButton(
                                    onClick = {
                                        val mins = (wordCount / 180).coerceAtLeast(2)
                                        readTime = "$mins min read"
                                    },
                                    border = BorderStroke(1.dp, CosmosPrimary.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(54.dp)
                                ) {
                                    Text("Auto Calc", color = CosmosPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }

                            // Author Avatar URL
                            OutlinedTextField(
                                value = authorAvatar,
                                onValueChange = { authorAvatar = it },
                                label = { Text("Author Avatar URL") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_author_avatar"),
                                colors = adminTextFieldColors()
                            )

                            // 5. Hero Banner Image URL + Presets + Live Thumbnail Preview
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = imageUrl,
                                    onValueChange = { imageUrl = it },
                                    label = { Text("Hero Image URL") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_image_url"),
                                    colors = adminTextFieldColors()
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    imagePresets.forEach { (label, presetUrl) ->
                                        val selected = imageUrl == presetUrl
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (selected) CosmosPrimary.copy(alpha = 0.2f) else CosmosSurface,
                                            border = BorderStroke(1.dp, if (selected) CosmosPrimary else Color.White.copy(alpha = 0.1f)),
                                            modifier = Modifier.clickable { imageUrl = presetUrl }
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (selected) CosmosPrimary else CosmosTextSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }

                                if (imageUrl.isNotBlank()) {
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = CosmosSurface)
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            AsyncImage(
                                                model = imageUrl,
                                                contentDescription = "Hero image preview",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color.Black.copy(alpha = 0.65f),
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(8.dp)
                                            ) {
                                                Text(
                                                    text = "Hero Banner Preview",
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 6. Rich Article Body Editor + Formatting & Template Toolbar
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CosmosSurface,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Editorial Formatting & Templates",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "$wordCount words • $paragraphCount paragraphs",
                                            color = CosmosPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    // Formatting helper chips
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        EditorFormatChip("+ Paragraph Break") {
                                            content = if (content.isBlank()) "" else "$content\n\n"
                                        }
                                        EditorFormatChip("+ Section Header") {
                                            val suffix = "II. KEY OBSERVATIONS & EVIDENCE\n\n"
                                            content = if (content.isBlank()) suffix else "$content\n\n$suffix"
                                        }
                                        EditorFormatChip("+ Bullet Points") {
                                            val bullets = "• Primary anomaly verified by independent sensors\n• Archival records cross-referenced with satellite telemetry\n• Further field expedition scheduled"
                                            content = if (content.isBlank()) bullets else "$content\n\n$bullets"
                                        }
                                        EditorFormatChip("+ Mystery Dossier Template") {
                                            if (title.isBlank()) title = "The Unexplained Signal of Sector 7"
                                            if (excerpt.isBlank()) excerpt = "Declassified observatory logs reveal an acoustic and electromagnetic anomaly that defies conventional atmospheric models."
                                            content = "Deep within the restricted archives of the northern observatory, researchers uncovered a sequence of high-frequency recordings captured during the winter solstice. Initial analysis suggested natural magnetospheric interference, yet the signal repeated in prime-number intervals.\n\nSubsequent expeditions to the coordinates revealed vitrified stone formations and localized magnetic compass deviations exceeding forty degrees. Witnesses from nearby research outposts reported luminous atmospheric pillars hours before the instruments went silent.\n\nModern spectroscopic re-evaluation confirms trace isotopes rarely found on the planetary surface, prompting a renewed investigation by our field research team."
                                            if (quote.isBlank()) {
                                                quote = "The pattern is neither random nor geological; it carries the unmistakable signature of deliberate modulation."
                                                quoteAuthor = "Dr. Aris Thorne, Lead Signal Analyst"
                                            }
                                        }
                                        EditorFormatChip("+ Daily News Update Template") {
                                            if (title.isBlank()) title = "Daily Mystical Briefing: New Archaeological & Cosmic Findings"
                                            if (excerpt.isBlank()) excerpt = "Today's curated dispatch from our research team covering newly decoded manuscripts and deep-space telescope observations."
                                            publishDate = "Today • Daily Dispatch"
                                            content = "Welcome to today's official dispatch from the Mystical Team editorial desk. Over the past twenty-four hours, international research consortia have released three major updates across archaeology and astrophysics.\n\nFirst, ground-penetrating radar surveys beneath the eastern temple complex have mapped an unrecorded subterranean chamber measuring twelve meters across. Preliminary acoustic scans indicate intact stone columns.\n\nMeanwhile, high-altitude atmospheric monitors logged an unusual aurora-like emission at mid-latitudes, sparking widespread discussion among astronomers and anomalous-phenomena investigators alike."
                                        }
                                    }

                                    OutlinedTextField(
                                        value = content,
                                        onValueChange = { content = it },
                                        label = { Text("Article Content Body (Separate paragraphs with blank line)") },
                                        minLines = 7,
                                        maxLines = 18,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("input_content"),
                                        colors = adminTextFieldColors()
                                    )

                                    Text(
                                        text = "Tip: The first letter of Paragraph 1 automatically renders as a large Serif Drop-Cap in the article reader.",
                                        color = CosmosTextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            // 7. Featured Blockquote Section
                            Text(
                                "Featured Quote Callout (Optional)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.85f)
                            )

                            OutlinedTextField(
                                value = quote,
                                onValueChange = { quote = it },
                                label = { Text("Quote Text") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_quote"),
                                colors = adminTextFieldColors()
                            )

                            OutlinedTextField(
                                value = quoteAuthor,
                                onValueChange = { quoteAuthor = it },
                                label = { Text("Quote Attribution Author") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_quote_author"),
                                colors = adminTextFieldColors()
                            )

                            // 8. Inline Article Illustration & Caption (Optional)
                            Text(
                                "Inline Article Illustration & Caption (Optional)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.85f)
                            )

                            OutlinedTextField(
                                value = inlineImageUrl,
                                onValueChange = { inlineImageUrl = it },
                                label = { Text("Inline Image URL (Displayed inside article body)") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_inline_image_url"),
                                colors = adminTextFieldColors()
                            )

                            OutlinedTextField(
                                value = inlineImageCaption,
                                onValueChange = { inlineImageCaption = it },
                                label = { Text("Inline Image Caption") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_inline_image_caption"),
                                colors = adminTextFieldColors()
                            )

                            // 9. Destination Categorization & Placement Toggles
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = CosmosSurface),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "Configure Placement Locations",
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = isRecentDiscovery,
                                            onCheckedChange = { isRecentDiscovery = it },
                                            colors = CheckboxDefaults.colors(checkedColor = CosmosPrimary)
                                        )
                                        Text("Add to Discoveries Feed", color = Color.White, fontSize = 14.sp)
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = isFeatured,
                                            onCheckedChange = { isFeatured = it },
                                            colors = CheckboxDefaults.colors(checkedColor = CosmosPrimary)
                                        )
                                        Text("Feature as Main Banner Article (Replaces current)", color = Color.White, fontSize = 14.sp)
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = isTopic,
                                            onCheckedChange = { isTopic = it },
                                            colors = CheckboxDefaults.colors(checkedColor = CosmosPrimary)
                                        )
                                        Text("Add as General Study Topic card", color = Color.White, fontSize = 14.sp)
                                    }
                                }
                            }

                            // Display Sync Error if any
                            AnimatedVisibility(visible = syncError != null) {
                                Text(
                                    text = syncError ?: "",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }

                            // Action Row: Live Preview + Publish/Save Button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.setAdminTab(2, editingArticleId) },
                                    border = BorderStroke(1.dp, CosmosPrimary),
                                    modifier = Modifier
                                        .weight(0.42f)
                                        .height(50.dp)
                                        .testTag("admin_preview_toggle_button")
                                ) {
                                    Text("Preview", color = CosmosPrimary, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        if (title.isBlank()) {
                                            Toast.makeText(context, "Title is mandatory", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }
                                        if (excerpt.isBlank()) {
                                            Toast.makeText(context, "Excerpt summary is mandatory", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }
                                        if (content.isBlank()) {
                                            Toast.makeText(context, "Body text content is mandatory", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }

                                        val isEditing = editingArticleId != null
                                        val targetId = editingArticleId ?: ("user_" + System.currentTimeMillis().toString().takeLast(8))
                                        val article = Article(
                                            id = targetId,
                                            title = title.trim(),
                                            excerpt = excerpt.trim(),
                                            content = content.trim(),
                                            author = author.ifBlank { "Admin" }.trim(),
                                            authorAvatar = authorAvatar.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&q=80&w=256" }.trim(),
                                            publishDate = publishDate.ifBlank { "Just now" }.trim(),
                                            readTime = readTime.ifBlank { "4 min read" }.trim(),
                                            category = category.ifBlank { "Paranormal" }.trim(),
                                            imageUrl = imageUrl.ifBlank { "https://images.unsplash.com/photo-1451187580459-43490279c0fa" }.trim(),
                                            inlineImageUrl = inlineImageUrl.takeIf { it.isNotBlank() }?.trim(),
                                            inlineImageCaption = inlineImageCaption.takeIf { it.isNotBlank() }?.trim(),
                                            quote = quote.takeIf { it.isNotBlank() }?.trim(),
                                            quoteAuthor = quoteAuthor.takeIf { it.isNotBlank() }?.trim(),
                                            isSaved = false,
                                            isFeatured = isFeatured,
                                            isRecentDiscovery = isRecentDiscovery,
                                            isTopic = isTopic,
                                            timestamp = System.currentTimeMillis()
                                        )

                                        wasEditingExisting = isEditing
                                        lastSavedArticleId = targetId

                                        if (isEditing) {
                                            viewModel.updateExistingArticle(
                                                article = article,
                                                onSuccess = {
                                                    uploadSuccess = true
                                                    Toast.makeText(context, "Post changes saved!", Toast.LENGTH_SHORT).show()
                                                },
                                                onError = { err ->
                                                    Toast.makeText(context, "Update Error: $err", Toast.LENGTH_LONG).show()
                                                }
                                            )
                                        } else {
                                            viewModel.uploadArticle(
                                                article = article,
                                                onSuccess = {
                                                    uploadSuccess = true
                                                    Toast.makeText(context, "Broadcast uploaded live!", Toast.LENGTH_SHORT).show()
                                                },
                                                onError = { err ->
                                                    Toast.makeText(context, "Sync Error: $err", Toast.LENGTH_LONG).show()
                                                }
                                            )
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CosmosPrimary),
                                    modifier = Modifier
                                        .weight(0.58f)
                                        .height(50.dp)
                                        .testTag("upload_article_button"),
                                    enabled = !isSyncing
                                ) {
                                    if (isSyncing) {
                                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                                    } else {
                                        Icon(
                                            imageVector = if (editingArticleId != null) Icons.Default.Check else Icons.Default.Send,
                                            contentDescription = "Publish Live",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (editingArticleId != null) "Save Edited Post" else "Publish Article Live",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }

                    2 -> {
                        // TAB 2: LIVE ARTICLE READER & FEED CARD PREVIEW
                        val previewTitle = title.ifBlank { "Untitled Mystery Dispatch" }
                        val previewExcerpt = excerpt.ifBlank { "Your brief summary excerpt will appear here on the Home and Discover feeds." }
                        val previewContent = content.ifBlank { "Start writing your article body in the Create/Edit tab to see how paragraphs and the signature Serif Drop-Cap render live." }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            // Preview Banner Header
                            Surface(
                                color = CosmosSurface,
                                border = BorderStroke(1.dp, CosmosPrimary.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Live Reader & Feed Preview",
                                            color = CosmosPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "Exact rendering of your post in Mystical Team",
                                            color = CosmosTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Button(
                                        onClick = { viewModel.setAdminTab(1, editingArticleId) },
                                        colors = ButtonDefaults.buttonColors(containerColor = CosmosPrimary),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("Back to Editor", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Full Reader Preview Container
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(240.dp)
                                ) {
                                    AsyncImage(
                                        model = imageUrl,
                                        contentDescription = previewTitle,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.Black.copy(alpha = 0.4f),
                                                        Color.Transparent,
                                                        CosmosBackground
                                                    )
                                                )
                                            )
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = CosmosPrimary
                                    ) {
                                        Text(
                                            text = category.uppercase(),
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = previewTitle,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = previewExcerpt,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CosmosTextSecondary
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            AsyncImage(
                                                model = authorAvatar,
                                                contentDescription = author,
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(99.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(text = author, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                Text(text = publishDate, color = CosmosTextSecondary, fontSize = 11.sp)
                                            }
                                        }
                                        Text(text = readTime, color = CosmosPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Divider(
                                        color = Color.White.copy(alpha = 0.08f),
                                        modifier = Modifier.padding(vertical = 14.dp)
                                    )

                                    // Drop-cap + Paragraphs preview
                                    val paragraphs = previewContent.split("\n\n").filter { it.isNotBlank() }
                                    if (paragraphs.isNotEmpty()) {
                                        val firstPara = paragraphs[0]
                                        if (firstPara.length > 1) {
                                            Row(modifier = Modifier.fillMaxWidth()) {
                                                Text(
                                                    text = firstPara.substring(0, 1),
                                                    fontFamily = FontFamily.Serif,
                                                    fontSize = 46.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = CosmosPrimary,
                                                    modifier = Modifier.padding(end = 8.dp)
                                                )
                                                Text(
                                                    text = firstPara.substring(1),
                                                    fontSize = 15.sp,
                                                    lineHeight = 23.sp,
                                                    color = CosmosTextSecondary
                                                )
                                            }
                                        } else {
                                            Text(text = firstPara, fontSize = 15.sp, color = CosmosTextSecondary)
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        paragraphs.drop(1).forEach { para ->
                                            Text(
                                                text = para,
                                                fontSize = 15.sp,
                                                lineHeight = 23.sp,
                                                color = CosmosTextSecondary
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                        }
                                    }

                                    if (quote.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = CosmosSurface,
                                            border = BorderStroke(1.dp, CosmosPrimary.copy(alpha = 0.4f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 8.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(16.dp)) {
                                                Text(
                                                    text = "“$quote”",
                                                    fontFamily = FontFamily.Serif,
                                                    fontStyle = FontStyle.Italic,
                                                    color = Color.White,
                                                    fontSize = 15.sp
                                                )
                                                if (quoteAuthor.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Text(
                                                        text = "— $quoteAuthor",
                                                        color = CosmosPrimary,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (inlineImageUrl.isNotBlank()) {
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 10.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(containerColor = CosmosSurface)
                                        ) {
                                            Column {
                                                AsyncImage(
                                                    model = inlineImageUrl,
                                                    contentDescription = "Inline illustration",
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(170.dp),
                                                    contentScale = ContentScale.Crop
                                                )
                                                if (inlineImageCaption.isNotBlank()) {
                                                    Text(
                                                        text = inlineImageCaption,
                                                        color = CosmosTextSecondary,
                                                        fontSize = 12.sp,
                                                        modifier = Modifier.padding(10.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Delete Post Confirmation Dialog
    if (articlePendingDelete != null) {
        val target = articlePendingDelete!!
        AlertDialog(
            onDismissRequest = { articlePendingDelete = null },
            title = { Text("Delete Post / News?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Are you sure you want to permanently remove \"${target.title}\" from the application?",
                    color = CosmosTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteArticle(target.id) {
                            if (editingArticleId == target.id) {
                                resetFormToNew()
                                viewModel.setAdminTab(0, null)
                            }
                        }
                        articlePendingDelete = null
                        Toast.makeText(context, "Post deleted", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF5350)),
                    modifier = Modifier.testTag("confirm_delete_post_button")
                ) {
                    Text("Delete Permanently", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { articlePendingDelete = null }) {
                    Text("Cancel", color = Color.White)
                }
            },
            containerColor = CosmosSurface
        )
    }
}

@Composable
private fun AdminTabPill(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(40.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) CosmosPrimary else CosmosBackground,
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) CosmosPrimary else Color.White.copy(alpha = 0.1f)
        )
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
                text = title,
                color = if (isSelected) Color.White else CosmosTextSecondary,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AdminPostControlCard(
    article: Article,
    onEditClick: () -> Unit,
    onViewClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onToggleFeatured: () -> Unit,
    onToggleDiscovery: () -> Unit,
    onToggleTopic: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_post_card_${article.id}"),
        shape = RoundedCornerShape(16.dp),
        color = CosmosSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (article.isFeatured) CosmosPrimary.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.08f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = article.imageUrl,
                    contentDescription = article.title,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CosmosPrimary.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = article.category.uppercase(),
                                color = CosmosPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "${article.readTime} • ${article.publishDate}",
                            color = CosmosTextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }

                    Text(
                        text = article.title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = "By ${article.author}",
                        color = CosmosTextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }

            // Interactive Placement Control Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlacementToggleChip(
                    label = "Hero Banner",
                    active = article.isFeatured,
                    onClick = onToggleFeatured,
                    modifier = Modifier.testTag("toggle_featured_${article.id}")
                )
                PlacementToggleChip(
                    label = "Discoveries",
                    active = article.isRecentDiscovery,
                    onClick = onToggleDiscovery,
                    modifier = Modifier.testTag("toggle_discovery_${article.id}")
                )
                PlacementToggleChip(
                    label = "Topic Card",
                    active = article.isTopic,
                    onClick = onToggleTopic,
                    modifier = Modifier.testTag("toggle_topic_${article.id}")
                )
            }

            Divider(color = Color.White.copy(alpha = 0.06f))

            // Post Control Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onEditClick,
                        colors = ButtonDefaults.buttonColors(containerColor = CosmosPrimary),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("admin_edit_post_${article.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Post",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Post", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onViewClick,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("admin_view_post_${article.id}")
                    ) {
                        Text("View Reader", color = Color.White, fontSize = 12.sp)
                    }
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("admin_delete_post_${article.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Post",
                        tint = Color(0xFFEF5350),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PlacementToggleChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        color = if (active) CosmosPrimary.copy(alpha = 0.18f) else CosmosBackground,
        border = BorderStroke(
            width = 1.dp,
            color = if (active) CosmosPrimary else Color.White.copy(alpha = 0.1f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (active) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = CosmosPrimary,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                color = if (active) Color.White else CosmosTextSecondary,
                fontSize = 11.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun EditorFormatChip(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = CosmosBackground,
        border = BorderStroke(1.dp, CosmosPrimary.copy(alpha = 0.35f)),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            color = CosmosPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun adminTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CosmosPrimary,
    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
    focusedLabelColor = CosmosPrimary,
    unfocusedLabelColor = CosmosTextSecondary,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White
)
