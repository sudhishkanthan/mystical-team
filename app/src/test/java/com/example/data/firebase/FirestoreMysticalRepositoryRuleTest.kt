package com.example.data.firebase

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.model.Article
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class FirestoreMysticalRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun saveAndGetUserProfile_authenticatedOwner_succeeds() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repository = FirestoreMysticalRepository(firestore)

        val saveResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.saveUserProfile(
                displayName = "Alice Explorer",
                titleBadge = "Paranormal Investigator"
            )
        }
        assertTrue(saveResult.isSuccess)

        val profileResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.getUserProfileById(aliceUid)
        }
        assertTrue(profileResult.isSuccess)
        assertEquals("Alice Explorer", profileResult.getOrNull()?.displayName)
    }

    @Test
    fun getUserProfileById_crossUserAccess_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = FirestoreMysticalRepository(firestore)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.saveUserProfile("Alice Explorer", "Historian").getOrThrow()
        }

        signInTestUser(BOB_EMAIL)
        val bobRepo = FirestoreMysticalRepository(firestore)
        val crossResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            bobRepo.getUserProfileById(aliceUid)
        }
        assertTrue(crossResult.isFailure)
        val fsEx = crossResult.exceptionOrNull()?.unwrapFirestoreException()
        assertNotNull(fsEx)
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsEx?.code)
    }

    @Test
    fun addAndObserveBookmarks_authenticatedOwner_emitsRealtimeUpdates() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repository = FirestoreMysticalRepository(firestore)
        val uniqueArticleId = "mystery_${UUID.randomUUID().toString().replace("-", "").take(12)}"

        val addResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.addBookmark(uniqueArticleId, "The Dyatlov Pass Incident", "Paranormal")
        }
        assertTrue(addResult.isSuccess)

        val emittedBookmarks = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeBookmarks(aliceUid).first { list ->
                list.any { it.articleId == uniqueArticleId }
            }
        }
        assertTrue(emittedBookmarks.any { it.articleId == uniqueArticleId })
    }

    @Test
    fun observeBookmarks_unauthenticatedUser_failsWithPermissionDenied() = runBlocking {
        auth.signOut()
        val repository = FirestoreMysticalRepository(firestore)

        var caughtException: Throwable? = null
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                repository.observeBookmarks("unauth_user_123").first()
            }
        } catch (e: Throwable) {
            caughtException = e
        }
        assertNotNull(caughtException)
        val firestoreException = checkNotNull(caughtException?.unwrapFirestoreException()) {
            "Expected nested FirebaseFirestoreException, got $caughtException"
        }
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreException.code)
    }

    @Test
    fun createOrUpdateCloudArticle_nonAdminUser_failsWithPermissionDenied() = runBlocking {
        signInTestUser(ALICE_EMAIL)
        val repository = FirestoreMysticalRepository(firestore)
        val sampleArticle = Article(
            id = "unauthorized_post_${UUID.randomUUID().toString().take(8)}",
            title = "Unauthorized Article",
            excerpt = "Should be blocked by admin rule",
            content = "Full content",
            author = "Alice",
            authorAvatar = "https://example.com/avatar.png",
            publishDate = "Just now",
            readTime = "4 min read",
            category = "Paranormal",
            imageUrl = "https://example.com/hero.png",
            inlineImageUrl = null,
            inlineImageCaption = null,
            quote = null,
            quoteAuthor = null
        )

        val result = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.createOrUpdateCloudArticle(sampleArticle)
        }
        assertTrue(result.isFailure)
        val fsEx = result.exceptionOrNull()?.unwrapFirestoreException()
        assertNotNull(fsEx)
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsEx?.code)
    }

    private companion object {
        const val ALICE_EMAIL = "alice@test.com"
        const val BOB_EMAIL = "bob@test.com"
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 3000L
    }
}
