package com.example.data.dao

import androidx.room.*
import com.example.data.model.Article
import com.example.data.model.UserProfile
import com.example.data.model.InterestTag
import com.example.data.model.ReadingHistoryItem
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // Article Queries
    @Query("SELECT * FROM articles ORDER BY timestamp DESC")
    fun getAllArticles(): Flow<List<Article>>

    @Query("SELECT * FROM articles WHERE id = :id LIMIT 1")
    suspend fun getArticleById(id: String): Article?

    @Query("SELECT * FROM articles WHERE id = :id LIMIT 1")
    fun getArticleByIdFlow(id: String): Flow<Article?>

    @Query("SELECT * FROM articles WHERE isSaved = 1 ORDER BY timestamp DESC")
    fun getSavedArticles(): Flow<List<Article>>

    @Query("SELECT * FROM articles WHERE isFeatured = 1 LIMIT 1")
    fun getFeaturedArticle(): Flow<Article?>

    @Query("SELECT * FROM articles WHERE isRecentDiscovery = 1 ORDER BY timestamp DESC")
    fun getRecentDiscoveries(): Flow<List<Article>>

    @Query("SELECT * FROM articles WHERE isTopic = 1 ORDER BY timestamp ASC")
    fun getTopicArticles(): Flow<List<Article>>

    @Query("""
        SELECT * FROM articles 
        WHERE :query = '' 
           OR title LIKE '%' || :query || '%' 
           OR excerpt LIKE '%' || :query || '%' 
           OR content LIKE '%' || :query || '%' 
           OR category LIKE '%' || :query || '%' 
           OR author LIKE '%' || :query || '%' 
           OR quote LIKE '%' || :query || '%'
        ORDER BY timestamp DESC
    """)
    fun searchArticlesInDb(query: String): Flow<List<Article>>

    @Query("""
        SELECT * FROM articles 
        WHERE (:category = 'All' OR LOWER(category) = LOWER(:category))
          AND (
              :query = '' 
              OR title LIKE '%' || :query || '%' 
              OR excerpt LIKE '%' || :query || '%' 
              OR content LIKE '%' || :query || '%' 
              OR category LIKE '%' || :query || '%' 
              OR author LIKE '%' || :query || '%' 
              OR quote LIKE '%' || :query || '%'
          )
        ORDER BY timestamp DESC
    """)
    fun searchArticlesByCategoryInDb(query: String, category: String): Flow<List<Article>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArticles(articles: List<Article>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArticle(article: Article)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertArticlesIgnoreConflict(articles: List<Article>)

    @Query("DELETE FROM articles WHERE id = :id")
    suspend fun deleteArticleById(id: String)

    @Query("UPDATE articles SET isFeatured = 0 WHERE id != :activeId")
    suspend fun clearFeaturedExcept(activeId: String)

    @Query("UPDATE articles SET isFeatured = :isFeatured, isRecentDiscovery = :isRecentDiscovery, isTopic = :isTopic WHERE id = :id")
    suspend fun updateArticlePlacements(
        id: String,
        isFeatured: Int,
        isRecentDiscovery: Int,
        isTopic: Int
    )

    @Query("UPDATE articles SET isSaved = :isSaved WHERE id = :id")
    suspend fun updateSavedStatus(id: String, isSaved: Int)

    @Query("UPDATE articles SET isSaved = 0 WHERE isSaved = 1")
    suspend fun clearAllSavedArticles()

    // User Profile Queries
    @Query("SELECT * FROM user_profile WHERE id = 'current_user' LIMIT 1")
    fun getUserProfile(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profile WHERE id = :profileId LIMIT 1")
    suspend fun getProfileById(profileId: String): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUserProfile(profile: UserProfile)

    // Interest Queries
    @Query("SELECT * FROM interests ORDER BY name ASC")
    fun getInterests(): Flow<List<InterestTag>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInterest(tag: InterestTag)

    @Delete
    suspend fun deleteInterest(tag: InterestTag)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInterests(tags: List<InterestTag>)

    // Reading History Queries
    @Query("SELECT * FROM reading_history ORDER BY timestamp DESC")
    fun getReadingHistory(): Flow<List<ReadingHistoryItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistoryItem(item: ReadingHistoryItem)

    @Query("DELETE FROM reading_history")
    suspend fun clearHistory()
}
