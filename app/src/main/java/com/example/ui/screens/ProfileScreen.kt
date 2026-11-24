package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.firebase.AUTHORIZED_ADMIN_EMAIL
import com.example.data.model.UserProfile
import com.example.ui.auth.FirebaseAccountStatusCard
import com.example.ui.auth.GoogleSignInButton
import com.example.ui.theme.*
import com.example.ui.viewmodel.MysticalViewModel

@Composable
fun ProfileScreen(
    viewModel: MysticalViewModel,
    onNavigateToArticle: (String) -> Unit,
    onNavigateToAdmin: () -> Unit,
    onNavigateToLogin: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val userProfileState by viewModel.userProfile.collectAsState()
    val isAdminProfile by viewModel.isAdminProfile.collectAsState()
    val isSignedInWithGoogle by viewModel.isSignedInWithGoogle.collectAsState()
    val authUserEmail by viewModel.authUserEmail.collectAsState()
    val authUserName by viewModel.authUserName.collectAsState()
    val authUserPhotoUrl by viewModel.authUserPhotoUrl.collectAsState()
    val isAuthorizedAdmin by viewModel.isAuthorizedAdmin.collectAsState()
    val allArticles by viewModel.allArticles.collectAsState()
    val featuredArticle by viewModel.featuredArticle.collectAsState()
    val recentDiscoveries by viewModel.recentDiscoveries.collectAsState()
    val topicArticles by viewModel.topicArticles.collectAsState()
    val interests by viewModel.userInterests.collectAsState()
    val readingHistory by viewModel.readingHistory.collectAsState()

    val rawProfile = userProfileState ?: UserProfile()
    val safeName = if (!isAuthorizedAdmin && rawProfile.name.equals("Admin", ignoreCase = true)) {
        authUserName?.takeIf { it.isNotBlank() } ?: "Alex Chronos"
    } else if (isSignedInWithGoogle && !isAdminProfile && !authUserName.isNullOrBlank() && rawProfile.name == "Alex Chronos") {
        authUserName!!
    } else {
        rawProfile.name
    }
    val safeBadge = if (!isAuthorizedAdmin && rawProfile.titleBadge.contains("Admin", ignoreCase = true)) {
        "Quantum Explorer"
    } else {
        rawProfile.titleBadge
    }
    val safeAvatar = if (isSignedInWithGoogle && !authUserPhotoUrl.isNullOrBlank()) {
        authUserPhotoUrl!!
    } else {
        rawProfile.avatarUrl
    }
    val userProfile = rawProfile.copy(name = safeName, titleBadge = safeBadge, avatarUrl = safeAvatar)

    // Dialog state controllers
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var inputName by remember(userProfile.name) { mutableStateOf(userProfile.name) }
    var inputBadge by remember(userProfile.titleBadge) { mutableStateOf(userProfile.titleBadge) }

    var showHistoryDialog by remember { mutableStateOf(false) }
    var showAddInterestDialog by remember { mutableStateOf(false) }
    var newInterestName by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CosmosBackground)
            .testTag("profile_screen_container")
    ) {
        // Sticky Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isAdminProfile) "Admin Profile" else "Profile",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                if (isAdminProfile) {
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
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            IconButton(
                onClick = {
                    inputName = userProfile.name
                    inputBadge = userProfile.titleBadge
                    showEditProfileDialog = true
                },
                modifier = Modifier.testTag("profile_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = Color.White
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            // Optional Google Sign-In & Cloud Sync Card
            item {
                FirebaseAccountStatusCard(
                    isSignedIn = isSignedInWithGoogle,
                    userEmail = authUserEmail,
                    userName = authUserName,
                    isAuthorizedAdmin = isAuthorizedAdmin,
                    onSignInSuccess = {
                        viewModel.refreshAuthState()
                        Toast.makeText(context, "Signed in with Google!", Toast.LENGTH_SHORT).show()
                    },
                    onSignInError = { err ->
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    },
                    onSignOut = {
                        viewModel.refreshAuthState()
                        Toast.makeText(context, "Signed out of Google", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
            }

            // Dual Profile Switcher Bar: ONLY visible to the authorized admin email (sudhishkenth@gmail.com)
            if (isAuthorizedAdmin) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                            .testTag("profile_switcher_bar"),
                        shape = RoundedCornerShape(16.dp),
                        color = CosmosSurface,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Switch Active Profile",
                                    color = CosmosTextSecondary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isAdminProfile) "CMS Mode Active" else "Reader Mode Active",
                                    color = CosmosPrimary,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Explorer Profile Pill
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable {
                                            if (isAdminProfile) {
                                                viewModel.switchProfileMode(toAdmin = false)
                                                Toast.makeText(context, "Switched to Explorer Profile", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        .testTag("switch_to_explorer_profile"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (!isAdminProfile) CosmosPrimary.copy(alpha = 0.18f) else CosmosBackground,
                                    border = BorderStroke(
                                        width = if (!isAdminProfile) 1.5.dp else 1.dp,
                                        color = if (!isAdminProfile) CosmosPrimary else Color.White.copy(alpha = 0.08f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = "Explorer Profile",
                                            tint = if (!isAdminProfile) CosmosPrimary else CosmosTextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Explorer",
                                            color = if (!isAdminProfile) Color.White else CosmosTextSecondary,
                                            fontWeight = if (!isAdminProfile) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 13.sp
                                        )
                                    }
                                }

                                // Admin Profile Pill (Visible & unlocked exclusively for sudhishkenth@gmail.com)
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable {
                                            if (!isAdminProfile) {
                                                viewModel.switchProfileMode(toAdmin = true)
                                                Toast.makeText(context, "Switched to Admin Profile", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        .testTag("switch_to_admin_profile"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isAdminProfile) CosmosPrimary.copy(alpha = 0.18f) else CosmosBackground,
                                    border = BorderStroke(
                                        width = if (isAdminProfile) 1.5.dp else 1.dp,
                                        color = if (isAdminProfile) CosmosPrimary else Color.White.copy(alpha = 0.08f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Admin Profile",
                                            tint = if (isAdminProfile) CosmosPrimary else CosmosTextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Admin",
                                            color = if (isAdminProfile) Color.White else CosmosTextSecondary,
                                            fontWeight = if (isAdminProfile) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Profile Hero Section (Avatar, Name, Title Designation Badge)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .testTag("profile_avatar_box")
                    ) {
                        AsyncImage(
                            model = userProfile.avatarUrl,
                            contentDescription = userProfile.name,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(99.dp))
                                .border(
                                    width = if (isAdminProfile) 2.5.dp else 1.dp,
                                    color = if (isAdminProfile) CosmosPrimary else Color.White.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(99.dp)
                                ),
                            contentScale = ContentScale.Crop
                        )

                        // Editable badge on bottom overlapping circular container
                        IconButton(
                            onClick = {
                                inputName = userProfile.name
                                inputBadge = userProfile.titleBadge
                                showEditProfileDialog = true
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(36.dp)
                                .background(CosmosPrimary, RoundedCornerShape(99.dp))
                                .border(2.dp, CosmosBackground, RoundedCornerShape(99.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Profile",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = userProfile.name,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.testTag("profile_display_name")
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = CosmosSurface,
                        border = BorderStroke(1.dp, if (isAdminProfile) CosmosPrimary.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.05f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isAdminProfile) Icons.Default.CheckCircle else Icons.Default.Info,
                                contentDescription = "Designation badge",
                                tint = CosmosPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = userProfile.titleBadge,
                                color = CosmosPrimary,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Admin Command Center Section (Strictly displayed ONLY when authorized admin is in Admin Profile)
            item {
                AnimatedVisibility(visible = isAdminProfile && isAuthorizedAdmin) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                            .testTag("admin_command_center_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = CosmosSurface,
                        border = BorderStroke(1.5.dp, CosmosPrimary.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Admin Post & News Control",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Create, edit, delete & manage feed placements",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CosmosTextSecondary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = CosmosPrimary.copy(alpha = 0.15f),
                                    border = BorderStroke(1.dp, CosmosPrimary.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = "${allArticles.size} POSTS",
                                        color = CosmosPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            // Live CMS Telemetry Pills
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AdminStatPill(
                                    label = "Featured",
                                    value = if (featuredArticle != null) "1 Active" else "None",
                                    modifier = Modifier.weight(1f)
                                )
                                AdminStatPill(
                                    label = "Discoveries",
                                    value = "${recentDiscoveries.size} Posts",
                                    modifier = Modifier.weight(1f)
                                )
                                AdminStatPill(
                                    label = "Topics",
                                    value = "${topicArticles.size} Cards",
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Primary Admin Action Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.setAdminTab(tabIndex = 1, editingArticleId = null)
                                        onNavigateToAdmin()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CosmosPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_create_post_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Create Post",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Create Post",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        viewModel.setAdminTab(tabIndex = 0, editingArticleId = null)
                                        onNavigateToAdmin()
                                    },
                                    border = BorderStroke(1.dp, CosmosPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_manage_posts_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Manage Posts",
                                        tint = CosmosPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Manage All",
                                        color = CosmosPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }

                            // Quick Edit Recent Posts List inside Admin Profile
                            if (allArticles.isNotEmpty()) {
                                Divider(color = Color.White.copy(alpha = 0.08f))
                                Text(
                                    text = "Quick Edit Latest Posts / News",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                allArticles.take(3).forEach { post ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = CosmosBackground,
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.setAdminTab(tabIndex = 1, editingArticleId = post.id)
                                                onNavigateToAdmin()
                                            }
                                            .testTag("quick_edit_post_${post.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = post.title,
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${post.category} • ${post.author} • ${post.publishDate}",
                                                    color = CosmosTextSecondary,
                                                    fontSize = 11.sp,
                                                    maxLines = 1
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Edit",
                                                color = CosmosPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            // Future Firebase & Cloudflare readiness indicator
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CosmosBackground.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Storage status",
                                        tint = CosmosPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Firebase Firestore & Local Room CMS Active • Admin: $AUTHORIZED_ADMIN_EMAIL",
                                        color = CosmosTextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Statistics Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Articles Count
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isAdminProfile) allArticles.size.toString() else userProfile.articlesCount.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isAdminProfile) "Published" else "Articles",
                            style = MaterialTheme.typography.bodySmall,
                            color = CosmosTextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(36.dp))
                    Divider(color = Color.White.copy(alpha = 0.15f), modifier = Modifier.height(30.dp).width(1.dp))
                    Spacer(modifier = Modifier.width(36.dp))

                    // Rank Level
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isAdminProfile) "Admin" else "Level ${userProfile.level}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isAdminProfile) "Role" else "Rank",
                            style = MaterialTheme.typography.bodySmall,
                            color = CosmosTextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(36.dp))
                    Divider(color = Color.White.copy(alpha = 0.15f), modifier = Modifier.height(30.dp).width(1.dp))
                    Spacer(modifier = Modifier.width(36.dp))

                    // Points
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = userProfile.points,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Points",
                            style = MaterialTheme.typography.bodySmall,
                            color = CosmosTextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Menu Options (Reading History, Subscription, Achievements)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Reading History
                    ProfileMenuItem(
                        icon = Icons.Default.Info,
                        title = "Reading History",
                        subtitle = "View your past journey (${readingHistory.size} items)",
                        iconContainerColor = Color(0xFFE3F2FD),
                        iconTint = Color(0xFF1E88E5),
                        onClick = { showHistoryDialog = true },
                        modifier = Modifier.testTag("menu_reading_history")
                    )

                    // Subscription Plan
                    ProfileMenuItem(
                        icon = Icons.Default.Star,
                        title = if (isAdminProfile) "Access Privileges" else "Subscription Plan",
                        subtitle = userProfile.subscriptionPlan,
                        iconContainerColor = Color(0xFFF3E5F5),
                        iconTint = CosmosPrimary,
                        suffix = {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = CosmosGreenActive.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, CosmosGreenActive.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = if (isAdminProfile) "FULL CMS" else "ACTIVE",
                                    color = CosmosGreenActive,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        },
                        onClick = {
                            Toast.makeText(context, userProfile.subscriptionPlan, Toast.LENGTH_SHORT).show()
                        }
                    )

                    // Achievements
                    ProfileMenuItem(
                        icon = Icons.Default.CheckCircle,
                        title = "Achievements",
                        subtitle = if (isAdminProfile) "All Curator Badges Unlocked" else "12 of 50 unlocked",
                        iconContainerColor = Color(0xFFFFF3E0),
                        iconTint = Color(0xFFFB8C00),
                        onClick = {
                            Toast.makeText(context, "Unravel achievements list", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            // Your Interests Section
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Your Interests",
                            style = MaterialTheme.typography.titleLarge,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Edit",
                            color = CosmosPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { showAddInterestDialog = true }
                                .testTag("edit_interests_trigger")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Horizontal tags mapping
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        interests.forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CosmosSurface,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
                                modifier = Modifier.clickable {
                                    viewModel.removeInterest(tag.name)
                                    Toast.makeText(context, "Removed interest: ${tag.name}", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = when (tag.iconName.lowercase()) {
                                            "science" -> Icons.Default.Info
                                            "house" -> Icons.Default.Home
                                            "account_balance" -> Icons.Default.AccountBox
                                            else -> Icons.Default.Favorite
                                        },
                                        contentDescription = tag.name,
                                        tint = CosmosPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tag.name,
                                        color = Color.White,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        // Add chip (+)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .clickable { showAddInterestDialog = true }
                                .size(40.dp),
                            contentColor = CosmosTextSecondary
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add tag"
                                )
                            }
                        }
                    }
                }
            }

            // Secondary Options (App Settings, Help, Account Login, and Admin Portal ONLY for authorized admin)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Only show Admin Portal entry when signed in as the configured admin email (sudhishkenth@gmail.com)
                    if (isAuthorizedAdmin) {
                        UtilitySettingsRow(
                            icon = Icons.Default.Edit,
                            label = "Admin Portal (Manage & Create Posts/News)",
                            labelColor = CosmosPrimary
                        ) {
                            viewModel.setAdminTab(tabIndex = 0, editingArticleId = null)
                            onNavigateToAdmin()
                        }
                    }
                    if (!isSignedInWithGoogle) {
                        UtilitySettingsRow(
                            icon = Icons.Default.AccountCircle,
                            label = "Sign In / Account Login",
                            labelColor = CosmosPrimary
                        ) {
                            onNavigateToLogin()
                        }
                    }
                    UtilitySettingsRow(icon = Icons.Default.Settings, label = "App Settings") {
                        Toast.makeText(context, "Explore App settings screen", Toast.LENGTH_SHORT).show()
                    }
                    UtilitySettingsRow(icon = Icons.Default.Info, label = "Help & Support") {
                        Toast.makeText(context, "Support and documentation center loaded", Toast.LENGTH_SHORT).show()
                    }
                    if (isAdminProfile && isAuthorizedAdmin) {
                        UtilitySettingsRow(
                            icon = Icons.Default.ExitToApp,
                            label = "Exit Admin Profile",
                            labelColor = Color(0xFFEF5350)
                        ) {
                            viewModel.switchProfileMode(toAdmin = false)
                            Toast.makeText(context, "Returned to Explorer Profile", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    // Settings Profile dialog overlay
    if (showEditProfileDialog) {
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Unveil New Identity", color = Color.White) },
            text = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextField(
                        value = inputName,
                        onValueChange = { inputName = it },
                        label = { Text("Profile Name") },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = CosmosBackground,
                            unfocusedContainerColor = CosmosBackground,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    TextField(
                        value = inputBadge,
                        onValueChange = { inputBadge = it },
                        label = { Text("Designation Badge") },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = CosmosBackground,
                            unfocusedContainerColor = CosmosBackground,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (inputName.isNotBlank() && inputBadge.isNotBlank()) {
                            viewModel.updateProfile(inputName, inputBadge)
                            showEditProfileDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CosmosPrimary)
                ) {
                    Text("Assemble Details")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Close", color = Color.White)
                }
            },
            containerColor = CosmosSurface
        )
    }

    // Interests Config dialog
    if (showAddInterestDialog) {
        AlertDialog(
            onDismissRequest = { showAddInterestDialog = false },
            title = { Text("Align New Interest", color = Color.White) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TextField(
                        value = newInterestName,
                        onValueChange = { newInterestName = it },
                        placeholder = { Text("E.g., Xenobiology, Cold War, Mars...", color = CosmosTextSecondary) },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = CosmosBackground,
                            unfocusedContainerColor = CosmosBackground,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newInterestName.isNotBlank()) {
                            viewModel.addInterest(newInterestName, "favorite")
                            newInterestName = ""
                            showAddInterestDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CosmosPrimary)
                ) {
                    Text("Add tag")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddInterestDialog = false }) {
                    Text("Close", color = Color.White)
                }
            },
            containerColor = CosmosSurface
        )
    }

    // Reading History dialog
    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("My Reading Chronicles", color = Color.White, style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { viewModel.clearReadingHistory() }) {
                        Text("Clear All", color = Color(0xFFEF5350))
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (readingHistory.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("No stars explored. Tap any article!", color = CosmosTextSecondary, textAlign = TextAlign.Center)
                                }
                            }
                        } else {
                            items(readingHistory) { item ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = CosmosBackground),
                                    modifier = Modifier.clickable {
                                        viewModel.setActiveArticle(item.articleId)
                                        showHistoryDialog = false
                                        onNavigateToArticle(item.articleId)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(text = item.articleTitle, color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                                            Text(text = item.articleCategory, color = CosmosTextSecondary, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Enter link", tint = CosmosPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) {
                    Text("Close Panel", color = Color.White)
                }
            },
            containerColor = CosmosSurface
        )
    }
}

@Composable
private fun AdminStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = CosmosBackground,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1
            )
            Text(
                text = label,
                color = CosmosTextSecondary,
                fontSize = 10.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ProfileMenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    iconContainerColor: Color,
    iconTint: Color,
    suffix: @Composable (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = CosmosSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(iconContainerColor.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = title,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        color = CosmosTextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (suffix != null) {
                suffix()
            } else {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = "Arrow details",
                    tint = CosmosTextSecondary
                )
            }
        }
    }
}

@Composable
fun UtilitySettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    labelColor: Color = CosmosTextSecondary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = labelColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            color = labelColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement
    ) {
        content()
    }
}
