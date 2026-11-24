package com.example.data.repository

import com.example.data.dao.AppDao
import com.example.data.firebase.AUTHORIZED_ADMIN_EMAIL
import com.example.data.firebase.FirestoreMysticalRepository
import com.example.data.model.Article
import com.example.data.model.UserProfile
import com.example.data.model.InterestTag
import com.example.data.model.ReadingHistoryItem
import com.example.data.model.DefaultNewsData
import com.example.data.network.NewsSyncApi
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class AppRepository(
    private val appDao: AppDao,
    private val newsSyncApi: NewsSyncApi = NewsSyncApi.create(),
    private val firestoreRepository: FirestoreMysticalRepository? = null
) {
    private fun currentFirebaseUser() = try {
        Firebase.auth.currentUser
    } catch (e: Exception) {
        null
    }

    private fun isCurrentUserAuthorizedAdmin(): Boolean {
        val email = currentFirebaseUser()?.email ?: return false
        return email.trim().equals(AUTHORIZED_ADMIN_EMAIL, ignoreCase = true)
    }

    // Article flows
    val allArticles: Flow<List<Article>> = appDao.getAllArticles()
    val savedArticles: Flow<List<Article>> = appDao.getSavedArticles()
    val featuredArticle: Flow<Article?> = appDao.getFeaturedArticle()
    val recentDiscoveries: Flow<List<Article>> = appDao.getRecentDiscoveries()
    val topicArticles: Flow<List<Article>> = appDao.getTopicArticles()

    fun searchArticles(query: String, category: String = "All"): Flow<List<Article>> {
        val cleanQuery = query.trim().removePrefix("#")
        return if (category.isBlank() || category.equals("All", ignoreCase = true)) {
            appDao.searchArticlesInDb(cleanQuery)
        } else {
            appDao.searchArticlesByCategoryInDb(cleanQuery, category)
        }
    }

    fun getArticleByIdFlow(id: String): Flow<Article?> = appDao.getArticleByIdFlow(id)

    suspend fun getArticleById(id: String): Article? = appDao.getArticleById(id)

    suspend fun toggleSavedStatus(id: String, isCurrentlySaved: Boolean) {
        val nextSaved = !isCurrentlySaved
        appDao.updateSavedStatus(id, if (nextSaved) 1 else 0)

        // If user is signed in with Google, sync bookmark state to Firestore
        if (currentFirebaseUser() != null && firestoreRepository != null) {
            if (nextSaved) {
                val article = appDao.getArticleById(id)
                if (article != null) {
                    firestoreRepository.addBookmark(article.id, article.title, article.category)
                }
            } else {
                firestoreRepository.removeBookmark(id)
            }
        }
    }

    suspend fun setBookmarkStatus(id: String, isSaved: Boolean) {
        appDao.updateSavedStatus(id, if (isSaved) 1 else 0)
    }

    suspend fun clearAllBookmarks() {
        val currentlySaved = try {
            appDao.getSavedArticles().first()
        } catch (e: Exception) {
            emptyList()
        }
        appDao.clearAllSavedArticles()

        if (currentFirebaseUser() != null && firestoreRepository != null) {
            currentlySaved.forEach { saved ->
                firestoreRepository.removeBookmark(saved.id)
            }
        }
    }

    suspend fun ensureLocalSeedData() {
        // Insert default articles & paranormal mysteries with IGNORE conflict strategy
        // so offline data is immediately available and existing user bookmarks (isSaved = true) are never overwritten.
        appDao.insertArticlesIgnoreConflict(DefaultNewsData.getDefaultArticles())
    }

    suspend fun syncCloudDataForAuthenticatedUser(
        uid: String,
        email: String?,
        displayName: String?,
        photoUrl: String?
    ) {
        val fsRepo = firestoreRepository ?: return
        ensureLocalSeedData()

        val isAdmin = email?.trim()?.equals(AUTHORIZED_ADMIN_EMAIL, ignoreCase = true) == true
        val localProfile = appDao.getProfileById("current_user") ?: UserProfile()
        val resolvedName = displayName?.takeIf { it.isNotBlank() } ?: localProfile.name
        val resolvedBadge = if (isAdmin) "Chief Curator & Administrator" else localProfile.titleBadge
        val resolvedAvatar = photoUrl?.takeIf { it.isNotBlank() } ?: localProfile.avatarUrl

        fsRepo.saveUserProfile(
            displayName = resolvedName,
            titleBadge = resolvedBadge,
            email = email,
            avatarUrl = resolvedAvatar
        )

        // Pull published cloud articles into local Room
        val cloudArticlesResult = fsRepo.getPublishedArticles()
        cloudArticlesResult.getOrNull()?.let { cloudArticles ->
            if (cloudArticles.isNotEmpty()) {
                val merged = cloudArticles.map { cloudDoc ->
                    val localMatch = appDao.getArticleById(cloudDoc.id)
                    cloudDoc.toLocalArticle(isSavedLocally = localMatch?.isSaved ?: false)
                }
                appDao.insertArticles(merged)
            }
        }

        // Sync bookmarks between local Room and Firestore
        val cloudBookmarksResult = fsRepo.getUserBookmarks(uid)
        cloudBookmarksResult.getOrNull()?.forEach { cloudBookmark ->
            appDao.updateSavedStatus(cloudBookmark.articleId, 1)
        }

        val localSaved = try {
            appDao.getSavedArticles().first()
        } catch (e: Exception) {
            emptyList()
        }
        localSaved.forEach { savedArticle ->
            fsRepo.addBookmark(savedArticle.id, savedArticle.title, savedArticle.category)
        }
    }

    // Live news synchronization flows
    suspend fun syncArticles() {
        // Always ensure local Room database has the baseline offline articles & paranormal mysteries
        ensureLocalSeedData()

        // If authenticated with Firebase, also pull published Firestore articles
        val firebaseUser = currentFirebaseUser()
        if (firebaseUser != null && firestoreRepository != null) {
            syncCloudDataForAuthenticatedUser(
                uid = firebaseUser.uid,
                email = firebaseUser.email,
                displayName = firebaseUser.displayName,
                photoUrl = firebaseUser.photoUrl?.toString()
            )
        }

        try {
            val remoteArticles = newsSyncApi.getArticles()
            if (remoteArticles.isNotEmpty()) {
                // Map over articles and preserve user saved bookmark flags from local db matches
                val processedArticles = remoteArticles.map { remote ->
                    val localMatch = appDao.getArticleById(remote.id)
                    if (localMatch != null) {
                        remote.copy(isSaved = localMatch.isSaved)
                    } else {
                        remote
                    }
                }
                appDao.insertArticles(processedArticles)
            }
        } catch (e: retrofit2.HttpException) {
            if (e.code() == 404) {
                val defaults = DefaultNewsData.getDefaultArticles()
                try {
                    newsSyncApi.uploadArticles(defaults)
                    appDao.insertArticlesIgnoreConflict(defaults)
                } catch (ex: Exception) {
                    ex.printStackTrace()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun uploadNewArticle(article: Article) {
        if (article.isFeatured) {
            appDao.clearFeaturedExcept(article.id)
        }
        appDao.insertArticle(article)

        // Sync to Firestore when signed in as the authorized admin (sudhishkenth@gmail.com)
        if (isCurrentUserAuthorizedAdmin() && firestoreRepository != null) {
            firestoreRepository.createOrUpdateCloudArticle(article)
        }

        try {
            var remoteList = try {
                newsSyncApi.getArticles()
            } catch (e: Exception) {
                emptyList()
            }

            if (remoteList.isEmpty()) {
                remoteList = DefaultNewsData.getDefaultArticles()
            }

            val mergedList = listOf(article) + remoteList.filter { it.id != article.id }
            newsSyncApi.uploadArticles(mergedList)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun updateArticle(article: Article) {
        val existing = appDao.getArticleById(article.id)
        val preservedSaved = existing?.isSaved ?: article.isSaved
        val finalArticle = article.copy(isSaved = preservedSaved)

        if (finalArticle.isFeatured) {
            appDao.clearFeaturedExcept(finalArticle.id)
        }
        appDao.insertArticle(finalArticle)

        if (isCurrentUserAuthorizedAdmin() && firestoreRepository != null) {
            firestoreRepository.createOrUpdateCloudArticle(finalArticle)
        }

        try {
            val remoteList = newsSyncApi.getArticles()
            if (remoteList.isNotEmpty()) {
                val updatedRemote = remoteList.map { if (it.id == finalArticle.id) finalArticle else it }
                newsSyncApi.uploadArticles(updatedRemote)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun deleteArticle(id: String) {
        appDao.deleteArticleById(id)

        if (isCurrentUserAuthorizedAdmin() && firestoreRepository != null) {
            firestoreRepository.deleteCloudArticle(id)
        }

        try {
            val remoteList = newsSyncApi.getArticles()
            if (remoteList.isNotEmpty()) {
                newsSyncApi.uploadArticles(remoteList.filter { it.id != id })
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun updateArticlePlacements(
        id: String,
        isFeatured: Boolean,
        isRecentDiscovery: Boolean,
        isTopic: Boolean
    ) {
        if (isFeatured) {
            appDao.clearFeaturedExcept(id)
        }
        appDao.updateArticlePlacements(
            id = id,
            isFeatured = if (isFeatured) 1 else 0,
            isRecentDiscovery = if (isRecentDiscovery) 1 else 0,
            isTopic = if (isTopic) 1 else 0
        )
        if (isCurrentUserAuthorizedAdmin() && firestoreRepository != null) {
            val updatedLocal = appDao.getArticleById(id)
            if (updatedLocal != null) {
                firestoreRepository.createOrUpdateCloudArticle(updatedLocal)
            }
        }
    }

    // User Profile & Admin Profile Switching
    val userProfile: Flow<UserProfile?> = appDao.getUserProfile()

    suspend fun updateProfile(profile: UserProfile) {
        val activeProfile = profile.copy(id = "current_user")
        appDao.saveUserProfile(activeProfile)
        val isAdmin = activeProfile.name.equals("Admin", ignoreCase = true) ||
            activeProfile.titleBadge.contains("Admin", ignoreCase = true)
        val slotId = if (isAdmin) "admin_profile" else "explorer_profile"
        appDao.saveUserProfile(activeProfile.copy(id = slotId))

        if (currentFirebaseUser() != null && firestoreRepository != null) {
            firestoreRepository.saveUserProfile(
                displayName = activeProfile.name,
                titleBadge = activeProfile.titleBadge,
                avatarUrl = activeProfile.avatarUrl
            )
        }
    }

    suspend fun switchProfileMode(toAdmin: Boolean): UserProfile {
        val current = appDao.getProfileById("current_user") ?: UserProfile()
        val isCurrentlyAdmin = current.name.equals("Admin", ignoreCase = true) ||
            current.titleBadge.contains("Admin", ignoreCase = true)

        // Save current state into its slot before switching
        val currentSlotId = if (isCurrentlyAdmin) "admin_profile" else "explorer_profile"
        appDao.saveUserProfile(current.copy(id = currentSlotId))

        val targetProfile = if (toAdmin) {
            appDao.getProfileById("admin_profile") ?: UserProfile(
                id = "admin_profile",
                name = "Admin",
                titleBadge = "Chief Curator & Administrator",
                articlesCount = 148,
                level = 99,
                points = "99.9k",
                subscriptionPlan = "Admin Command Center • Full CMS",
                isSubscriptionActive = true,
                avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&q=80&w=256"
            )
        } else {
            val savedExplorer = appDao.getProfileById("explorer_profile")
            if (savedExplorer != null && !savedExplorer.name.equals("Admin", ignoreCase = true)) {
                savedExplorer
            } else {
                UserProfile(id = "explorer_profile")
            }
        }

        val activeTarget = targetProfile.copy(id = "current_user")
        appDao.saveUserProfile(activeTarget)
        return activeTarget
    }

    // Interests list
    val userInterests: Flow<List<InterestTag>> = appDao.getInterests()

    suspend fun addInterest(tag: InterestTag) {
        appDao.insertInterest(tag)
    }

    suspend fun removeInterest(tag: InterestTag) {
        appDao.deleteInterest(tag)
    }

    // Reading History
    val readingHistory: Flow<List<ReadingHistoryItem>> = appDao.getReadingHistory()

    suspend fun recordReading(articleId: String, title: String, category: String) {
        appDao.insertHistoryItem(ReadingHistoryItem(articleId = articleId, articleTitle = title, articleCategory = category))
    }

    suspend fun clearHistory() {
        appDao.clearHistory()
    }
}
