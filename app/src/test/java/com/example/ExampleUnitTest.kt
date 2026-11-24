package com.example

import com.example.data.model.DefaultNewsData
import com.example.data.model.HomeCategoryFilter
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun homeCategoryFilter_matchesCuratedTopics() {
    val feedArticles = DefaultNewsData.getDefaultArticles().filter { !it.isTopic }

    val historical = feedArticles.filter { HomeCategoryFilter.matches(it, "Historical Mysteries") }
    assertTrue(historical.any { it.id == "antikythera" })
    assertTrue(historical.any { it.id == "atlantis" })
    assertTrue(historical.any { it.id == "voynich" })
    assertFalse(historical.any { it.id == "dyatlov_pass" })

    val scientific = feedArticles.filter { HomeCategoryFilter.matches(it, "Scientific Breakthroughs") }
    assertTrue(scientific.any { it.id == "quantum" })
    assertTrue(scientific.any { it.id == "dark_matter" })
    assertTrue(scientific.any { it.id == "quantum_breakthrough" })
    assertFalse(scientific.any { it.id == "antikythera" })

    val paranormal = feedArticles.filter { HomeCategoryFilter.matches(it, "Paranormal") }
    assertEquals(3, paranormal.size)
    assertTrue(paranormal.any { it.id == "dyatlov_pass" })
    assertTrue(paranormal.any { it.id == "skinwalker_ranch" })
    assertTrue(paranormal.any { it.id == "taos_hum" })

    val space = feedArticles.filter { HomeCategoryFilter.matches(it, "Space & Cosmos") }
    assertTrue(space.any { it.id == "jwst" })

    val all = feedArticles.filter { HomeCategoryFilter.matches(it, "All") }
    assertEquals(feedArticles.size, all.size)
  }
}
