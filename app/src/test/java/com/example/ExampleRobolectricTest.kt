package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.repository.AppRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: AppRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AppRepository(database.appDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Mystical Team", appName)
    }

    @Test
    fun `bookmarking articles and paranormal mysteries persists in Room offline`() = runTest {
        // Seed local offline data
        repository.ensureLocalSeedData()

        val allArticles = repository.allArticles.first()
        assertTrue("Offline database should contain seeded mysteries", allArticles.isNotEmpty())
        assertTrue("Should include Paranormal mysteries", allArticles.any { it.category == "Paranormal" })

        // Initially no bookmarks
        assertTrue(repository.savedArticles.first().isEmpty())

        // Bookmark a paranormal mystery ("dyatlov_pass") and a history article ("antikythera")
        repository.toggleSavedStatus("dyatlov_pass", isCurrentlySaved = false)
        repository.toggleSavedStatus("antikythera", isCurrentlySaved = false)

        val savedAfterBookmark = repository.savedArticles.first()
        assertEquals(2, savedAfterBookmark.size)
        assertTrue(savedAfterBookmark.any { it.id == "dyatlov_pass" && it.isSaved })
        assertTrue(savedAfterBookmark.any { it.id == "antikythera" && it.isSaved })

        // Re-seeding local data must NOT overwrite user's saved bookmarks
        repository.ensureLocalSeedData()
        val savedAfterReseed = repository.savedArticles.first()
        assertEquals(2, savedAfterReseed.size)

        // Unbookmark one item
        repository.toggleSavedStatus("antikythera", isCurrentlySaved = true)
        val savedAfterRemove = repository.savedArticles.first()
        assertEquals(1, savedAfterRemove.size)
        assertEquals("dyatlov_pass", savedAfterRemove.first().id)

        // Clear all bookmarks
        repository.clearAllBookmarks()
        assertFalse(repository.allArticles.first().any { it.isSaved })
    }

    @Test
    fun `admin profile switch and post news creation editing and management persist in Room`() = runTest {
        repository.ensureLocalSeedData()

        // 1. Switch to Admin profile
        val adminProfile = repository.switchProfileMode(toAdmin = true)
        assertEquals("Admin", adminProfile.name)
        assertEquals("Chief Curator & Administrator", adminProfile.titleBadge)
        assertEquals("Admin", repository.userProfile.first()?.name)

        // 2. Create a new post/news with full editing fields as Admin
        val newPost = com.example.data.model.Article(
            id = "admin_post_1",
            title = "The Black Knight Satellite: Orbital Telemetry Decoded",
            excerpt = "New radar cross-section analysis of the polar-orbiting anomaly.",
            content = "First paragraph with drop cap.\n\nSecond paragraph with telemetry details.",
            author = "Admin",
            authorAvatar = "https://images.unsplash.com/photo-1534528741775-53994a69daeb",
            publishDate = "Just now",
            readTime = "6 min read",
            category = "Paranormal",
            imageUrl = "https://images.unsplash.com/photo-1451187580459-43490279c0fa",
            inlineImageUrl = "https://images.unsplash.com/photo-1462331940025-496dfbfc7564",
            inlineImageCaption = "Orbital inclination plot",
            quote = "The object's albedo does not match standard space debris.",
            quoteAuthor = "Admin Curator",
            isSaved = false,
            isFeatured = true,
            isRecentDiscovery = true,
            isTopic = false
        )
        repository.uploadNewArticle(newPost)

        val featured = repository.featuredArticle.first()
        assertEquals("admin_post_1", featured?.id)
        assertEquals("The Black Knight Satellite: Orbital Telemetry Decoded", featured?.title)

        // 3. Edit the post/news
        val editedPost = newPost.copy(
            title = "The Black Knight Satellite: Updated Dossier",
            readTime = "8 min read",
            isTopic = true
        )
        repository.updateArticle(editedPost)

        val fetchedAfterEdit = repository.getArticleById("admin_post_1")
        assertEquals("The Black Knight Satellite: Updated Dossier", fetchedAfterEdit?.title)
        assertEquals("8 min read", fetchedAfterEdit?.readTime)
        assertTrue(fetchedAfterEdit?.isTopic == true)

        // 4. Delete the post/news
        repository.deleteArticle("admin_post_1")
        assertEquals(null, repository.getArticleById("admin_post_1"))

        // 5. Switch back to Explorer profile
        val explorerProfile = repository.switchProfileMode(toAdmin = false)
        assertEquals("Alex Chronos", explorerProfile.name)
    }

    @Test
    fun `searchArticles filters local Room database for paranormal articles and historical mysteries`() = runTest {
        repository.ensureLocalSeedData()

        // 1. Search for a Paranormal mystery by title keyword ("Dyatlov")
        val dyatlovResults = repository.searchArticles("Dyatlov").first()
        assertTrue(dyatlovResults.isNotEmpty())
        assertTrue(dyatlovResults.any { it.id == "dyatlov_pass" && it.category == "Paranormal" })

        // 2. Search for a Historical mystery by content/title keyword ("Antikythera")
        val antikytheraResults = repository.searchArticles("Antikythera").first()
        assertTrue(antikytheraResults.isNotEmpty())
        assertTrue(antikytheraResults.any { it.id == "antikythera" && it.category == "History" })

        // 3. Filter specifically by category ("Paranormal") with blank query
        val allParanormal = repository.searchArticles(query = "", category = "Paranormal").first()
        assertTrue(allParanormal.isNotEmpty())
        assertTrue(allParanormal.all { it.category.equals("Paranormal", ignoreCase = true) })

        // 4. Filter by both query ("Skinwalker") and category ("Paranormal")
        val skinwalkerParanormal = repository.searchArticles(query = "Skinwalker", category = "Paranormal").first()
        assertEquals(1, skinwalkerParanormal.size)
        assertEquals("skinwalker_ranch", skinwalkerParanormal.first().id)

        // 5. Mismatched category filter returns empty list
        val skinwalkerInHistory = repository.searchArticles(query = "Skinwalker", category = "History").first()
        assertTrue(skinwalkerInHistory.isEmpty())
    }

    @Test
    fun `home category filter matches curated topics across seeded articles`() = runTest {
        repository.ensureLocalSeedData()
        val feedArticles = repository.allArticles.first().filter { !it.isTopic }

        val historical = feedArticles.filter {
            com.example.data.model.HomeCategoryFilter.matches(it, "Historical Mysteries")
        }
        assertTrue(historical.any { it.id == "antikythera" })
        assertTrue(historical.any { it.id == "atlantis" })
        assertTrue(historical.any { it.id == "voynich" })
        assertFalse(historical.any { it.id == "dyatlov_pass" })

        val scientific = feedArticles.filter {
            com.example.data.model.HomeCategoryFilter.matches(it, "Scientific Breakthroughs")
        }
        assertTrue(scientific.any { it.id == "quantum" })
        assertTrue(scientific.any { it.id == "dark_matter" })
        assertTrue(scientific.any { it.id == "quantum_breakthrough" })
        assertFalse(scientific.any { it.id == "antikythera" })

        val paranormal = feedArticles.filter {
            com.example.data.model.HomeCategoryFilter.matches(it, "Paranormal")
        }
        assertEquals(3, paranormal.size)
        assertTrue(paranormal.any { it.id == "dyatlov_pass" })
        assertTrue(paranormal.any { it.id == "skinwalker_ranch" })
        assertTrue(paranormal.any { it.id == "taos_hum" })

        val space = feedArticles.filter {
            com.example.data.model.HomeCategoryFilter.matches(it, "Space & Cosmos")
        }
        assertTrue(space.any { it.id == "jwst" })
    }
}
