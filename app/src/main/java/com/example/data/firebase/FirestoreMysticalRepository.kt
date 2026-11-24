package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.Article
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreMysticalRepository(
    private val db: FirebaseFirestore
) {
    // CRITICAL: Always initialize with R.string.firestore_database_id
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before writing to Firestore.")
    }

    // --- 1. User Profile Operations ---

    suspend fun saveUserProfile(
        displayName: String,
        titleBadge: String,
        email: String? = auth.currentUser?.email,
        avatarUrl: String? = auth.currentUser?.photoUrl?.toString()
    ): Result<String> {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid)
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updateData = mapOf(
                    "displayName" to displayName.take(100),
                    "titleBadge" to titleBadge.take(100),
                    "email" to email?.takeIf { it.isNotBlank() }?.take(254),
                    "avatarUrl" to avatarUrl?.takeIf { it.isNotBlank() }?.take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(updateData).await()
            } else {
                val createData = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.take(100),
                    "titleBadge" to titleBadge.take(100),
                    "email" to email?.takeIf { it.isNotBlank() }?.take(254),
                    "avatarUrl" to avatarUrl?.takeIf { it.isNotBlank() }?.take(1000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(createData).await()
            }
            Result.success(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun getUserProfileById(userId: String): Result<FirestoreUserProfile?> {
        val docRef = db.collection("users").document(userId)
        return try {
            val snapshot = docRef.get().await()
            Result.success(
                snapshot.toObject(
                    FirestoreUserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    // --- 2. User Bookmarks Operations ---

    suspend fun addBookmark(articleId: String, title: String, category: String): Result<String> {
        val uid = requireUserId()
        val safeArticleId = articleId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        val docRef = db.collection("users").document(uid).collection("bookmarks").document(safeArticleId)
        val payload = mapOf(
            "articleId" to safeArticleId,
            "userId" to uid,
            "title" to title.take(300),
            "category" to category.take(100),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).await()
            Result.success(safeArticleId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun removeBookmark(articleId: String): Result<Unit> {
        val uid = requireUserId()
        val safeArticleId = articleId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        val docRef = db.collection("users").document(uid).collection("bookmarks").document(safeArticleId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun getUserBookmarks(userId: String = requireUserId()): Result<List<FirestoreBookmark>> {
        val path = "users/$userId/bookmarks"
        return try {
            val snapshot = db.collection("users").document(userId).collection("bookmarks")
                .whereEqualTo("userId", userId)
                .get()
                .await()
            Result.success(
                snapshot.toObjects(
                    FirestoreBookmark::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeBookmarks(userId: String): Flow<List<FirestoreBookmark>> {
        val path = "users/$userId/bookmarks"
        return db.collection("users").document(userId).collection("bookmarks")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FirestoreBookmark::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                if (error is Exception) {
                    handleFirestoreError(error, OperationType.LIST, path)
                }
                throw error
            }
    }

    // --- 3. Cloud Articles Operations (Admin Write, Authenticated Published Read) ---

    fun observePublishedArticles(): Flow<List<FirestoreArticle>> {
        val path = "articles"
        return db.collection("articles")
            .whereEqualTo("visibility", "published")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FirestoreArticle::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                if (error is Exception) {
                    handleFirestoreError(error, OperationType.LIST, path)
                }
                throw error
            }
    }

    suspend fun getPublishedArticles(): Result<List<FirestoreArticle>> {
        val path = "articles"
        return try {
            val snapshot = db.collection("articles")
                .whereEqualTo("visibility", "published")
                .get()
                .await()
            Result.success(
                snapshot.toObjects(
                    FirestoreArticle::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun createOrUpdateCloudArticle(article: Article): Result<String> {
        val uid = requireUserId()
        val email = auth.currentUser?.email ?: ""
        val safeId = article.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        val docRef = db.collection("articles").document(safeId)
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updatePayload = FirestoreArticle.toUpdateMap(article)
                docRef.update(updatePayload).await()
            } else {
                val createPayload = FirestoreArticle.toCreateMap(article, uid, email)
                docRef.set(createPayload).await()
            }
            Result.success(safeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudArticle(articleId: String): Result<Unit> {
        requireUserId()
        val safeId = articleId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        val docRef = db.collection("articles").document(safeId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }
}
