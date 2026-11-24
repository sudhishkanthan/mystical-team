package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AUTHORIZED_ADMIN_EMAIL
import com.example.data.model.Article
import com.example.data.model.HomeCategoryFilter
import com.example.data.model.UserProfile
import com.example.data.model.InterestTag
import com.example.data.model.ReadingHistoryItem
import com.example.data.repository.AppRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MysticalViewModel(private val repository: AppRepository) : ViewModel() {

    // --- Firebase Auth State (Optional Sign-In + Strict Admin Email Gate) ---
    private val _isSignedInWithGoogle = MutableStateFlow(false)
    val isSignedInWithGoogle: StateFlow<Boolean> = _isSignedInWithGoogle.asStateFlow()

    private val _authUserEmail = MutableStateFlow<String?>(null)
    val authUserEmail: StateFlow<String?> = _authUserEmail.asStateFlow()

    private val _authUserName = MutableStateFlow<String?>(null)
    val authUserName: StateFlow<String?> = _authUserName.asStateFlow()

    private val _authUserPhotoUrl = MutableStateFlow<String?>(null)
    val authUserPhotoUrl: StateFlow<String?> = _authUserPhotoUrl.asStateFlow()

    val isAuthorizedAdmin: StateFlow<Boolean> = _authUserEmail.map { email ->
        email?.trim()?.equals(AUTHORIZED_ADMIN_EMAIL, ignoreCase = true) == true
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private var authStateListener: FirebaseAuth.AuthStateListener? = null

    // --- Live syncing state ---
    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    init {
        setupFirebaseAuthObserver()
        syncNews()
    }

    private fun setupFirebaseAuthObserver() {
        try {
            val firebaseAuth = Firebase.auth
            val listener = FirebaseAuth.AuthStateListener { auth ->
                val user = auth.currentUser
                _isSignedInWithGoogle.value = user != null
                _authUserEmail.value = user?.email
                _authUserName.value = user?.displayName
                _authUserPhotoUrl.value = user?.photoUrl?.toString()

                val isAdminEmail = user?.email?.trim()?.equals(AUTHORIZED_ADMIN_EMAIL, ignoreCase = true) == true
                if (user != null) {
                    viewModelScope.launch {
                        repository.syncCloudDataForAuthenticatedUser(
                            uid = user.uid,
                            email = user.email,
                            displayName = user.displayName,
                            photoUrl = user.photoUrl?.toString()
                        )
                        if (isAdminEmail) {
                            repository.switchProfileMode(toAdmin = true)
                        } else {
                            // Ensure non-admin signed-in users are strictly in Explorer mode
                            repository.switchProfileMode(toAdmin = false)
                        }
                    }
                } else {
                    // Signed out: ensure profile reverts to Explorer mode
                    viewModelScope.launch {
                        repository.switchProfileMode(toAdmin = false)
                    }
                }
            }
            authStateListener = listener
            firebaseAuth.addAuthStateListener(listener)
        } catch (e: Exception) {
            // FirebaseApp not initialized (e.g. local Room-only unit test environment)
            _isSignedInWithGoogle.value = false
            _authUserEmail.value = null
        }
    }

    fun refreshAuthState() {
        try {
            val user = Firebase.auth.currentUser
            _isSignedInWithGoogle.value = user != null
            _authUserEmail.value = user?.email
            _authUserName.value = user?.displayName
            _authUserPhotoUrl.value = user?.photoUrl?.toString()
            val isAdminEmail = user?.email?.trim()?.equals(AUTHORIZED_ADMIN_EMAIL, ignoreCase = true) == true
            if (user != null) {
                viewModelScope.launch {
                    repository.syncCloudDataForAuthenticatedUser(
                        uid = user.uid,
                        email = user.email,
                        displayName = user.displayName,
                        photoUrl = user.photoUrl?.toString()
                    )
                    if (isAdminEmail) {
                        repository.switchProfileMode(toAdmin = true)
                    } else {
                        repository.switchProfileMode(toAdmin = false)
                    }
                }
            } else {
                viewModelScope.launch {
                    repository.switchProfileMode(toAdmin = false)
                }
            }
        } catch (e: Exception) {
            // Ignore in headless unit tests
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            authStateListener?.let { Firebase.auth.removeAuthStateListener(it) }
        } catch (e: Exception) {
            // Ignore if FirebaseAuth not initialized
        }
    }

    fun syncNews() {
        viewModelScope.launch {
            _isSyncing.value = true
            _syncError.value = null
            try {
                repository.syncArticles()
            } catch (e: Exception) {
                _syncError.value = e.localizedMessage ?: "Sync failed"
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun uploadArticle(article: Article, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (!isAuthorizedAdmin.value) {
            onError("Admin Portal write restricted to $AUTHORIZED_ADMIN_EMAIL")
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            _syncError.value = null
            try {
                repository.uploadNewArticle(article)
                onSuccess()
            } catch (e: Exception) {
                val errorMsg = e.localizedMessage ?: "Upload failed"
                _syncError.value = errorMsg
                onError(errorMsg)
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun updateExistingArticle(article: Article, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (!isAuthorizedAdmin.value) {
            onError("Admin Portal edit restricted to $AUTHORIZED_ADMIN_EMAIL")
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            _syncError.value = null
            try {
                repository.updateArticle(article)
                onSuccess()
            } catch (e: Exception) {
                val errorMsg = e.localizedMessage ?: "Update failed"
                _syncError.value = errorMsg
                onError(errorMsg)
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun deleteArticle(articleId: String, onSuccess: () -> Unit = {}) {
        if (!isAuthorizedAdmin.value) return
        viewModelScope.launch {
            repository.deleteArticle(articleId)
            onSuccess()
        }
    }

    fun updateArticlePlacements(
        article: Article,
        isFeatured: Boolean = article.isFeatured,
        isRecentDiscovery: Boolean = article.isRecentDiscovery,
        isTopic: Boolean = article.isTopic
    ) {
        if (!isAuthorizedAdmin.value) return
        viewModelScope.launch {
            repository.updateArticlePlacements(
                id = article.id,
                isFeatured = isFeatured,
                isRecentDiscovery = isRecentDiscovery,
                isTopic = isTopic
            )
        }
    }

    fun restoreDefaultSeedArticles() {
        if (!isAuthorizedAdmin.value) return
        viewModelScope.launch {
            repository.ensureLocalSeedData()
        }
    }

    // Admin Portal navigation state (0 = Manage Posts, 1 = Create/Edit Studio, 2 = Live Preview)
    private val _adminActiveTab = MutableStateFlow(0)
    val adminActiveTab: StateFlow<Int> = _adminActiveTab.asStateFlow()

    private val _adminEditingArticleId = MutableStateFlow<String?>(null)
    val adminEditingArticleId: StateFlow<String?> = _adminEditingArticleId.asStateFlow()

    fun setAdminTab(tabIndex: Int, editingArticleId: String? = _adminEditingArticleId.value) {
        _adminActiveTab.value = tabIndex
        _adminEditingArticleId.value = editingArticleId
    }

    // Home Screen Category filter
    private val _homeCategory = MutableStateFlow("All")
    val homeCategory: StateFlow<String> = _homeCategory.asStateFlow()

    // Saved / Favorites Screen Category filter
    private val _savedFilter = MutableStateFlow("All")
    val savedFilter: StateFlow<String> = _savedFilter.asStateFlow()

    // Saved / Favorites Screen Search query
    private val _savedSearchQuery = MutableStateFlow("")
    val savedSearchQuery: StateFlow<String> = _savedSearchQuery.asStateFlow()

    // Saved / Favorites Screen Search expanded state
    private val _isSavedSearchExpanded = MutableStateFlow(false)
    val isSavedSearchExpanded: StateFlow<Boolean> = _isSavedSearchExpanded.asStateFlow()

    // Saved / Favorites Screen Sort Order ("Recent", "Title", "Category")
    private val _savedSortOrder = MutableStateFlow("Recent")
    val savedSortOrder: StateFlow<String> = _savedSortOrder.asStateFlow()

    // Search query on Explore Screen
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Search query on Home Screen
    private val _homeSearchQuery = MutableStateFlow("")
    val homeSearchQuery: StateFlow<String> = _homeSearchQuery.asStateFlow()

    // Search expanded state on Home Screen
    private val _isHomeSearchExpanded = MutableStateFlow(false)
    val isHomeSearchExpanded: StateFlow<Boolean> = _isHomeSearchExpanded.asStateFlow()

    // Dedicated Search Results Screen query & category filter (backed by Room SQLite)
    private val _searchResultsQuery = MutableStateFlow("")
    val searchResultsQuery: StateFlow<String> = _searchResultsQuery.asStateFlow()

    private val _searchResultsCategoryFilter = MutableStateFlow("All")
    val searchResultsCategoryFilter: StateFlow<String> = _searchResultsCategoryFilter.asStateFlow()

    private val _recentSearchQueries = MutableStateFlow(
        listOf("Dyatlov Pass", "Antikythera", "Paranormal", "Voynich", "Skinwalker", "Göbekli Tepe")
    )
    val recentSearchQueries: StateFlow<List<String>> = _recentSearchQueries.asStateFlow()

    // Active reading article ID for deep views
    private val _activeArticleId = MutableStateFlow<String?>(null)
    val activeArticleId: StateFlow<String?> = _activeArticleId.asStateFlow()

    // Dynamic Comments sheet for active article
    private val _commentsCountMap = MutableStateFlow<Map<String, Int>>(
        mapOf("antikythera" to 12, "atlantis" to 8, "quantum" to 15, "voynich" to 22, "dyatlov_pass" to 19, "skinwalker_ranch" to 31)
    )
    val commentsCountMap: StateFlow<Map<String, Int>> = _commentsCountMap.asStateFlow()

    private val _commentsListMap = MutableStateFlow<Map<String, List<Pair<String, String>>>>(
        mapOf(
            "antikythera" to listOf(
                "Alex" to "Unbelievable technology for that age! It completely rewrites history.",
                "Michael" to "X-ray imaging has revealed so much. Excellent summary!",
                "Sarah" to "Who originally modeled those gears? Archimedes?"
            ),
            "dyatlov_pass" to listOf(
                "Elena" to "The infrasound and katabatic wind research is fascinating, yet questions remain.",
                "Viktor" to "Saved this to my offline Favorites for our mountain expedition!"
            )
        )
    )
    val commentsListMap: StateFlow<Map<String, List<Pair<String, String>>>> = _commentsListMap.asStateFlow()

    // Live Flow objects from DB
    val allArticles: StateFlow<List<Article>> = repository.allArticles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedArticles: StateFlow<List<Article>> = repository.savedArticles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val featuredArticle: StateFlow<Article?> = repository.featuredArticle
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val recentDiscoveries: StateFlow<List<Article>> = repository.recentDiscoveries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topicArticles: StateFlow<List<Article>> = repository.topicArticles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userProfile: StateFlow<UserProfile?> = repository.userProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Admin Profile is only active when BOTH the profile slot is Admin AND the signed-in Google email is sudhishkenth@gmail.com
    val isAdminProfile: StateFlow<Boolean> = combine(userProfile, isAuthorizedAdmin) { profile, authorizedAdmin ->
        authorizedAdmin && profile != null && (
            profile.name.equals("Admin", ignoreCase = true) ||
            profile.titleBadge.contains("Admin", ignoreCase = true)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val userInterests: StateFlow<List<InterestTag>> = repository.userInterests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val readingHistory: StateFlow<List<ReadingHistoryItem>> = repository.readingHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Derived filtered flows ---
    
    val homeCategoryCounts: StateFlow<Map<String, Int>> = allArticles.map { list ->
        val feedArticles = list.filter { !it.isTopic }
        HomeCategoryFilter.entries.associate { filter ->
            val count = if (filter == HomeCategoryFilter.ALL) {
                feedArticles.size
            } else {
                feedArticles.count { filter.matchesArticle(it) }
            }
            filter.id to count
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val homeFilteredArticles: StateFlow<List<Article>> = combine(allArticles, homeCategory, homeSearchQuery) { list, category, query ->
        val isDefaultAllFeed = category.equals(HomeCategoryFilter.ALL.id, ignoreCase = true) && query.isBlank()
        val baseArticles = if (isDefaultAllFeed) {
            // Featured article is displayed in its dedicated Hero card above the feed
            list.filter { !it.isTopic && !it.isFeatured }
        } else {
            // Include featured articles when browsing a specific category or searching
            list.filter { !it.isTopic }
        }

        val categoryFiltered = baseArticles.filter { HomeCategoryFilter.matches(it, category) }
        
        if (query.isBlank()) {
            categoryFiltered
        } else {
            categoryFiltered.filter {
                it.title.contains(query, ignoreCase = true) ||
                it.category.contains(query, ignoreCase = true) ||
                it.excerpt.contains(query, ignoreCase = true) ||
                it.content.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedFilteredArticles: StateFlow<List<Article>> = combine(
        savedArticles,
        savedFilter,
        savedSearchQuery,
        savedSortOrder
    ) { list, filter, query, sortOrder ->
        val categoryFiltered = if (filter == "All") {
            list
        } else {
            list.filter { it.category.equals(filter, ignoreCase = true) }
        }

        val queryFiltered = if (query.isBlank()) {
            categoryFiltered
        } else {
            categoryFiltered.filter {
                it.title.contains(query, ignoreCase = true) ||
                it.category.contains(query, ignoreCase = true) ||
                it.excerpt.contains(query, ignoreCase = true) ||
                it.content.contains(query, ignoreCase = true)
            }
        }

        when (sortOrder) {
            "Title" -> queryFiltered.sortedBy { it.title.lowercase() }
            "Category" -> queryFiltered.sortedWith(compareBy({ it.category.lowercase() }, { -it.timestamp }))
            else -> queryFiltered.sortedByDescending { it.timestamp }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exploreFilteredDiscoveries: StateFlow<List<Article>> = combine(recentDiscoveries, searchQuery) { list, query ->
        if (query.isBlank()) {
            list
        } else {
            val cleanQuery = query.removePrefix("#")
            list.filter { 
                it.title.contains(cleanQuery, ignoreCase = true) || 
                it.category.contains(cleanQuery, ignoreCase = true) ||
                it.excerpt.contains(cleanQuery, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val roomSearchResults: StateFlow<List<Article>> = combine(
        _searchResultsQuery,
        _searchResultsCategoryFilter
    ) { query, category ->
        query to category
    }.flatMapLatest { (query, category) ->
        repository.searchArticles(query = query, category = category)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Actions ---

    fun setHomeCategory(category: String) {
        _homeCategory.value = category
    }

    fun clearHomeCategoryFilter() {
        _homeCategory.value = HomeCategoryFilter.ALL.id
    }

    fun setSavedFilter(filter: String) {
        _savedFilter.value = filter
    }

    fun setSavedSearchQuery(query: String) {
        _savedSearchQuery.value = query
    }

    fun setSavedSearchExpanded(expanded: Boolean) {
        _isSavedSearchExpanded.value = expanded
    }

    fun setSavedSortOrder(order: String) {
        _savedSortOrder.value = order
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setHomeSearchQuery(query: String) {
        _homeSearchQuery.value = query
    }

    fun setHomeSearchExpanded(expanded: Boolean) {
        _isHomeSearchExpanded.value = expanded
    }

    fun setSearchResultsQuery(query: String) {
        _searchResultsQuery.value = query
    }

    fun setSearchResultsCategoryFilter(category: String) {
        _searchResultsCategoryFilter.value = category
    }

    fun recordRecentSearch(query: String) {
        val trimmed = query.trim().removePrefix("#")
        if (trimmed.length < 2) return
        val updated = (listOf(trimmed) + _recentSearchQueries.value.filterNot { it.equals(trimmed, ignoreCase = true) }).take(8)
        _recentSearchQueries.value = updated
    }

    fun clearRecentSearches() {
        _recentSearchQueries.value = emptyList()
    }

    fun setActiveArticle(id: String?) {
        _activeArticleId.value = id
        // Record as read
        if (id != null) {
            viewModelScope.launch {
                val article = repository.getArticleById(id)
                if (article != null) {
                    repository.recordReading(article.id, article.title, article.category)
                }
            }
        }
    }

    fun toggleSaveArticle(id: String, isCurrentlySaved: Boolean) {
        viewModelScope.launch {
            repository.toggleSavedStatus(id, isCurrentlySaved)
        }
    }

    fun clearAllBookmarks() {
        viewModelScope.launch {
            repository.clearAllBookmarks()
        }
    }

    fun addInterest(name: String, iconName: String) {
        viewModelScope.launch {
            repository.addInterest(InterestTag(name, iconName))
        }
    }

    fun removeInterest(name: String) {
        viewModelScope.launch {
            repository.removeInterest(InterestTag(name, ""))
        }
    }

    fun updateProfile(name: String, titleBadge: String) {
        val sanitizedName = if (!isAuthorizedAdmin.value && name.trim().equals("Admin", ignoreCase = true)) {
            "Alex Chronos"
        } else {
            name.trim()
        }
        val sanitizedBadge = if (!isAuthorizedAdmin.value && titleBadge.contains("Admin", ignoreCase = true)) {
            "Quantum Explorer"
        } else {
            titleBadge.trim()
        }
        viewModelScope.launch {
            val current = userProfile.value ?: UserProfile()
            repository.updateProfile(current.copy(name = sanitizedName, titleBadge = sanitizedBadge))
        }
    }

    fun switchProfileMode(toAdmin: Boolean) {
        if (toAdmin && !isAuthorizedAdmin.value) {
            return
        }
        viewModelScope.launch {
            repository.switchProfileMode(toAdmin)
        }
    }

    fun addComment(articleId: String, author: String, text: String) {
        if (text.isBlank()) return
        val currentComments = _commentsListMap.value[articleId] ?: emptyList()
        val updatedComments = currentComments + (author to text)
        
        val updatedMap = _commentsListMap.value.toMutableMap()
        updatedMap[articleId] = updatedComments
        _commentsListMap.value = updatedMap

        val countMap = _commentsCountMap.value.toMutableMap()
        countMap[articleId] = updatedComments.size
        _commentsCountMap.value = countMap
    }

    fun clearReadingHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }
}

class MysticalViewModelFactory(private val repository: AppRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MysticalViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MysticalViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
