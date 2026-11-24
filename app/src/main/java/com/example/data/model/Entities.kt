package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "articles")
data class Article(
    @PrimaryKey val id: String,
    val title: String,
    val excerpt: String,
    val content: String,
    val author: String,
    val authorAvatar: String,
    val publishDate: String,
    val readTime: String,
    val category: String,
    val imageUrl: String,
    val inlineImageUrl: String?,
    val inlineImageCaption: String?,
    val quote: String?,
    val quoteAuthor: String?,
    val isSaved: Boolean = false,
    val isFeatured: Boolean = false,
    val isRecentDiscovery: Boolean = false,
    val isTopic: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: String = "current_user",
    val name: String = "Alex Chronos",
    val titleBadge: String = "Master Historian",
    val articlesCount: Int = 142,
    val level: Int = 12,
    val points: String = "2.4k",
    val subscriptionPlan: String = "Mystic Pro Active",
    val isSubscriptionActive: Boolean = true,
    val avatarUrl: String = "https://lh3.googleusercontent.com/aida-public/AB6AXuAln0n5EzyCznayykWVsrqCwg7qhtIHzkCF4SOGAWQZlNfgabYW9n_6tNBaQamWochKp7UXDcT_c2SWxa3hlTEW_H7z77OUuj2Nj8s0hUm_OMC0zrNtEck7y9DQMmaIsYo4hFjPsFa8VpyefZa7wAbj6rFeuagu6ztFGcbx-YAtGQ1ej4vtATZQQ4aC0Q1mbVLVvqcPuFDsoJUrvAewMzEixuBLM9NdBQPe-Jttps8_GUYdYG0gmDVJW4UgjFFVZtg8akPH5Qhf8Q"
)

@Entity(tableName = "interests")
data class InterestTag(
    @PrimaryKey val name: String,
    val iconName: String
)

@Entity(tableName = "reading_history")
data class ReadingHistoryItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val articleId: String,
    val articleTitle: String,
    val articleCategory: String,
    val timestamp: Long = System.currentTimeMillis()
)
