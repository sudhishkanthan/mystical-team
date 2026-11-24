package com.example.data.model

enum class HomeCategoryFilter(
    val id: String,
    val displayName: String,
    val tagline: String,
    val matchedCategories: Set<String>
) {
    ALL(
        id = "All",
        displayName = "All",
        tagline = "Every mystery, discovery & breakthrough",
        matchedCategories = emptySet()
    ),
    HISTORICAL_MYSTERIES(
        id = "Historical Mysteries",
        displayName = "Historical Mysteries",
        tagline = "Lost civilizations, ancient devices & forgotten codices",
        matchedCategories = setOf(
            "historical mysteries",
            "history",
            "archaeology",
            "manuscripts",
            "art history"
        )
    ),
    SCIENTIFIC_BREAKTHROUGHS(
        id = "Scientific Breakthroughs",
        displayName = "Scientific Breakthroughs",
        tagline = "Quantum computing, physics frontiers & disruptive tech",
        matchedCategories = setOf(
            "scientific breakthroughs",
            "science",
            "technology",
            "physics"
        )
    ),
    PARANORMAL(
        id = "Paranormal",
        displayName = "Paranormal",
        tagline = "Unexplained sightings, high strangeness & acoustic phenomena",
        matchedCategories = setOf("paranormal")
    ),
    SPACE_COSMOS(
        id = "Space & Cosmos",
        displayName = "Space & Cosmos",
        tagline = "Deep-field telescopes, cosmic dawn & exoplanet enigmas",
        matchedCategories = setOf(
            "space & cosmos",
            "space exploration",
            "space"
        )
    ),
    ARCHAEOLOGY_ARTIFACTS(
        id = "Archaeology & Artifacts",
        displayName = "Archaeology & Artifacts",
        tagline = "Jungle LiDAR ruins, ciphered manuscripts & ancient relics",
        matchedCategories = setOf(
            "archaeology & artifacts",
            "archaeology",
            "manuscripts"
        )
    );

    fun matchesArticle(article: Article): Boolean {
        if (this == ALL) return true
        val normalized = article.category.trim().lowercase()
        return normalized == id.lowercase() || normalized in matchedCategories
    }

    companion object {
        fun fromId(categoryId: String): HomeCategoryFilter? {
            val normalized = categoryId.trim().lowercase()
            return entries.find {
                it.id.lowercase() == normalized || it.displayName.lowercase() == normalized
            }
        }

        fun matches(article: Article, selectedCategory: String): Boolean {
            val trimmed = selectedCategory.trim()
            if (trimmed.isBlank() || trimmed.equals(ALL.id, ignoreCase = true)) {
                return true
            }
            val filter = fromId(trimmed)
            return if (filter != null) {
                filter.matchesArticle(article)
            } else {
                article.category.trim().equals(trimmed, ignoreCase = true)
            }
        }

        fun resolveFilterForArticle(article: Article): HomeCategoryFilter {
            val normalized = article.category.trim().lowercase()
            return when {
                normalized in PARANORMAL.matchedCategories -> PARANORMAL
                normalized in SPACE_COSMOS.matchedCategories -> SPACE_COSMOS
                normalized in SCIENTIFIC_BREAKTHROUGHS.matchedCategories -> SCIENTIFIC_BREAKTHROUGHS
                normalized in ARCHAEOLOGY_ARTIFACTS.matchedCategories -> ARCHAEOLOGY_ARTIFACTS
                normalized in HISTORICAL_MYSTERIES.matchedCategories -> HISTORICAL_MYSTERIES
                else -> ALL
            }
        }
    }
}
