package com.example.data.firebase

import com.example.data.model.Article
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val AUTHORIZED_ADMIN_EMAIL = "sudhishkenth@gmail.com"

@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val titleBadge: String = "Explorer",
    val avatarUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FirestoreBookmark(
    @DocumentId val id: String = "",
    val articleId: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FirestoreArticle(
    @DocumentId val id: String = "",
    val title: String = "",
    val excerpt: String = "",
    val content: String = "",
    val author: String = "Admin",
    val authorEmail: String = AUTHORIZED_ADMIN_EMAIL,
    val authorId: String = "",
    val authorAvatar: String = "",
    val publishDate: String = "Just now",
    val readTime: String = "5 min read",
    val category: String = "Paranormal",
    val imageUrl: String = "",
    val inlineImageUrl: String? = null,
    val inlineImageCaption: String? = null,
    val quote: String? = null,
    val quoteAuthor: String? = null,
    val isFeatured: Boolean = false,
    val isRecentDiscovery: Boolean = true,
    val isTopic: Boolean = false,
    val visibility: String = "published",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toLocalArticle(isSavedLocally: Boolean = false): Article {
        val ts = (updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis()
        return Article(
            id = id.ifBlank { "cloud_post_$ts" },
            title = title,
            excerpt = excerpt,
            content = content,
            author = author,
            authorAvatar = authorAvatar,
            publishDate = publishDate,
            readTime = readTime,
            category = category,
            imageUrl = imageUrl,
            inlineImageUrl = inlineImageUrl?.takeIf { it.isNotBlank() },
            inlineImageCaption = inlineImageCaption?.takeIf { it.isNotBlank() },
            quote = quote?.takeIf { it.isNotBlank() },
            quoteAuthor = quoteAuthor?.takeIf { it.isNotBlank() },
            isSaved = isSavedLocally,
            isFeatured = isFeatured,
            isRecentDiscovery = isRecentDiscovery,
            isTopic = isTopic,
            timestamp = ts
        )
    }

    companion object {
        fun toCreateMap(article: Article, authorUid: String, authorEmail: String): Map<String, Any> {
            return mapOf(
                "title" to article.title.take(300),
                "excerpt" to article.excerpt.take(1000),
                "content" to article.content.take(20000),
                "author" to article.author.take(100),
                "authorEmail" to authorEmail,
                "authorId" to authorUid,
                "authorAvatar" to article.authorAvatar.take(1000),
                "publishDate" to article.publishDate.take(100),
                "readTime" to article.readTime.take(50),
                "category" to article.category.take(100),
                "imageUrl" to article.imageUrl.take(1000),
                "inlineImageUrl" to article.inlineImageUrl?.takeIf { it.isNotBlank() }?.take(1000),
                "inlineImageCaption" to article.inlineImageCaption?.takeIf { it.isNotBlank() }?.take(500),
                "quote" to article.quote?.takeIf { it.isNotBlank() }?.take(1000),
                "quoteAuthor" to article.quoteAuthor?.takeIf { it.isNotBlank() }?.take(200),
                "isFeatured" to article.isFeatured,
                "isRecentDiscovery" to article.isRecentDiscovery,
                "isTopic" to article.isTopic,
                "visibility" to "published",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
        }

        fun toUpdateMap(article: Article): Map<String, Any> {
            return mapOf(
                "title" to article.title.take(300),
                "excerpt" to article.excerpt.take(1000),
                "content" to article.content.take(20000),
                "author" to article.author.take(100),
                "authorAvatar" to article.authorAvatar.take(1000),
                "publishDate" to article.publishDate.take(100),
                "readTime" to article.readTime.take(50),
                "category" to article.category.take(100),
                "imageUrl" to article.imageUrl.take(1000),
                "inlineImageUrl" to article.inlineImageUrl?.takeIf { it.isNotBlank() }?.take(1000),
                "inlineImageCaption" to article.inlineImageCaption?.takeIf { it.isNotBlank() }?.take(500),
                "quote" to article.quote?.takeIf { it.isNotBlank() }?.take(1000),
                "quoteAuthor" to article.quoteAuthor?.takeIf { it.isNotBlank() }?.take(200),
                "isFeatured" to article.isFeatured,
                "isRecentDiscovery" to article.isRecentDiscovery,
                "isTopic" to article.isTopic,
                "visibility" to "published",
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
        }
    }
}
