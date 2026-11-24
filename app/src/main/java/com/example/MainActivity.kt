package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.CosmosBackground
import com.example.ui.theme.CosmosPrimary
import com.example.ui.theme.CosmosSurface
import com.example.ui.theme.CosmosTextSecondary
import com.example.ui.viewmodel.MysticalViewModel
import com.example.ui.viewmodel.MysticalViewModelFactory
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {

    private val viewModel: MysticalViewModel by viewModels {
        val app = application as MysticalApplication
        MysticalViewModelFactory(app.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Let the app bleed edge-to-edge behind the notch and navigation bar
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                val savedArticles by viewModel.savedArticles.collectAsState()
                val isSignedInWithGoogle by viewModel.isSignedInWithGoogle.collectAsState()
                val context = androidx.compose.ui.platform.LocalContext.current
                val coroutineScope = rememberCoroutineScope()

                val authPrefs = remember(context) {
                    context.getSharedPreferences("mystical_auth_prefs", android.content.Context.MODE_PRIVATE)
                }
                val startRoute = remember {
                    val alreadyPrompted = authPrefs.getBoolean("has_completed_initial_login_prompt", false)
                    val alreadySignedIn = try {
                        com.google.firebase.Firebase.auth.currentUser != null
                    } catch (e: Exception) {
                        false
                    }
                    if (alreadySignedIn || alreadyPrompted) "home" else "login"
                }

                LaunchedEffect(Unit) {
                    val credentialManager = androidx.credentials.CredentialManager.create(context)
                    com.example.ui.auth.attemptAutoSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            authPrefs.edit().putBoolean("has_completed_initial_login_prompt", true).apply()
                            viewModel.refreshAuthState()
                            if (navController.currentDestination?.route == "login") {
                                navController.navigate("home") {
                                    popUpTo("login") { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        },
                        onUnauthenticated = { /* First-time user stays on login screen or guest stays on home */ },
                        scope = coroutineScope
                    )
                }

                // Navigation tabs mapping bottom menu options
                val bottomBarItems = listOf(
                    BottomNavItem("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
                    BottomNavItem("explore", "Discover", Icons.Filled.Star, Icons.Outlined.Star),
                    BottomNavItem("saved", "Favorites", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, badgeCount = savedArticles.size),
                    BottomNavItem("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
                )

                // Only show bottom navigation on top-level root destinations
                val showBottomBar = currentDestination?.route in listOf("home", "explore", "saved", "profile")

                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CosmosBackground),
                    contentWindowInsets = WindowInsets.safeDrawing, // support notch and edge boundaries in scaffold
                    bottomBar = {
                        if (showBottomBar) {
                            CustomBottomBar(
                                navController = navController,
                                currentDestination = currentDestination,
                                items = bottomBarItems,
                                onItemClick = { item ->
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = startRoute,
                        modifier = Modifier.padding(
                            top = if (showBottomBar) innerPadding.calculateTopPadding() else 0.dp,
                            bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp
                        )
                    ) {
                        composable("login") {
                            LoginScreen(
                                onSignInSuccess = {
                                    authPrefs.edit().putBoolean("has_completed_initial_login_prompt", true).apply()
                                    viewModel.refreshAuthState()
                                    navController.navigate("home") {
                                        popUpTo("login") { inclusive = true }
                                        launchSingleTop = true
                                    }
                                },
                                onSkipLogin = {
                                    authPrefs.edit().putBoolean("has_completed_initial_login_prompt", true).apply()
                                    navController.navigate("home") {
                                        popUpTo("login") { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                        composable("home") {
                            HomeScreen(
                                viewModel = viewModel,
                                onNavigateToArticle = { id ->
                                    navController.navigate("article/$id")
                                },
                                onNavigateToProfile = {
                                    navController.navigate("profile") {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onNavigateToSearch = { query ->
                                    if (query != null) {
                                        viewModel.setSearchResultsQuery(query)
                                    }
                                    navController.navigate("search")
                                }
                            )
                        }
                        composable("explore") {
                            ExploreScreen(
                                viewModel = viewModel,
                                onNavigateToArticle = { id ->
                                    navController.navigate("article/$id")
                                },
                                onNavigateToSearch = { query ->
                                    if (query != null) {
                                        viewModel.setSearchResultsQuery(query)
                                    }
                                    navController.navigate("search")
                                }
                            )
                        }
                        composable("search") {
                            SearchResultsScreen(
                                viewModel = viewModel,
                                onBackClick = {
                                    navController.popBackStack()
                                },
                                onNavigateToArticle = { id ->
                                    navController.navigate("article/$id")
                                }
                            )
                        }
                        composable("saved") {
                            SavedArticlesScreen(
                                viewModel = viewModel,
                                onNavigateToArticle = { id ->
                                    navController.navigate("article/$id")
                                },
                                onNavigateToExplore = {
                                    navController.navigate("home") {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                        composable("profile") {
                            ProfileScreen(
                                viewModel = viewModel,
                                onNavigateToArticle = { id ->
                                    navController.navigate("article/$id")
                                },
                                onNavigateToAdmin = {
                                    navController.navigate("admin")
                                },
                                onNavigateToLogin = {
                                    navController.navigate("login")
                                }
                            )
                        }
                        composable("admin") {
                            AdminPortalScreen(
                                viewModel = viewModel,
                                onBackClick = {
                                    navController.popBackStack()
                                },
                                onNavigateToArticle = { id ->
                                    navController.navigate("article/$id")
                                }
                            )
                        }
                        composable("article/{articleId}") { backStackEntry ->
                            val articleId = backStackEntry.arguments?.getString("articleId") ?: "antikythera"
                            ArticleDetailsScreen(
                                viewModel = viewModel,
                                articleId = articleId,
                                onBackClick = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// Custom Navigation layout structure helper
data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val badgeCount: Int = 0
)

// Curved Top Shape for beautiful bottom navigation
class BottomBarCurvedShape(val curveHeight: androidx.compose.ui.unit.Dp) : Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val curveHeightPx = with(density) { curveHeight.toPx() }
        val path = Path().apply {
            moveTo(0f, curveHeightPx)
            // Beautiful quadratic Bezier curve to create an arched top edge
            quadraticTo(size.width / 2f, 0f, size.width, curveHeightPx)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun CustomBottomBar(
    navController: NavController,
    currentDestination: NavDestination?,
    items: List<BottomNavItem>,
    onItemClick: (BottomNavItem) -> Unit
) {
    val selectedIndex = items.indexOfFirst { currentDestination?.hierarchy?.any { dest -> dest.route == it.route } == true }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding() // avoid overlapping system navigation bar
            .height(84.dp)
            .graphicsLayer {
                shape = BottomBarCurvedShape(16.dp)
                clip = true
            }
            .background(CosmosSurface) // same dark grey (0xFF151518)
            .drawBehind {
                val curveHeightPx = 16.dp.toPx()
                
                // Draw the top curved path
                val path = Path().apply {
                    moveTo(0f, curveHeightPx)
                    quadraticTo(size.width / 2f, 0f, size.width, curveHeightPx)
                }

                // Global gentle glowing green/primary line at top of bottom bar
                drawPath(
                    path = path,
                    color = CosmosPrimary.copy(alpha = 0.15f),
                    style = Stroke(width = 6f)
                )
                drawPath(
                    path = path,
                    color = CosmosPrimary.copy(alpha = 0.35f),
                    style = Stroke(width = 3f)
                )
                drawPath(
                    path = path,
                    color = CosmosPrimary.copy(alpha = 0.7f),
                    style = Stroke(width = 1.5f)
                )

                // Draw an active concentrated green glow around the selected index's X position
                if (selectedIndex != -1 && items.isNotEmpty()) {
                    val itemCount = items.size
                    val itemWidth = size.width / itemCount
                    val selectedCenterX = (selectedIndex + 0.5f) * itemWidth
                    
                    // Radial gradient centered on the selected item's top edge
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(
                            CosmosPrimary.copy(alpha = 0.85f),
                            CosmosPrimary.copy(alpha = 0.4f),
                            Color.Transparent
                        ),
                        center = androidx.compose.ui.geometry.Offset(selectedCenterX, curveHeightPx / 2f),
                        radius = itemWidth * 0.5f
                    )
                    
                    drawCircle(
                        brush = glowBrush,
                        radius = itemWidth * 0.5f,
                        center = androidx.compose.ui.geometry.Offset(selectedCenterX, curveHeightPx / 2f),
                        blendMode = androidx.compose.ui.graphics.BlendMode.Screen
                    )
                }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 16.dp), // keep text & icons below curved top
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onItemClick(item) }
                        .testTag("nav_item_${item.route}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(36.dp)
                        ) {
                            if (isSelected) {
                                // Dynamic radial green glow halo behind selected icon
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .drawBehind {
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        CosmosPrimary.copy(alpha = 0.35f),
                                                        Color.Transparent
                                                    )
                                                ),
                                                radius = size.width / 2
                                            )
                                        }
                                )
                            }
                            
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = if (isSelected) CosmosPrimary else CosmosTextSecondary,
                                modifier = Modifier.size(24.dp)
                            )

                            if (item.badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(16.dp)
                                        .background(CosmosPrimary, RoundedCornerShape(99.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (item.badgeCount > 99) "99+" else item.badgeCount.toString(),
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(2.dp))
                        
                        Text(
                            text = item.label,
                            color = if (isSelected) Color.White else CosmosTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
