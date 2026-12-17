package com.h2ocompanion.app.data

import android.content.Context
import com.h2ocompanion.app.domain.DailyTips
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
data class ArticleSection(
    val heading: String,
    val body: String,
)

@Serializable
data class ArticleSource(
    val title: String,
    val publisher: String,
    val url: String,
)

@Serializable
data class Article(
    val id: String,
    val title: String,
    val category: String,
    val readMinutes: Int,
    val summary: String,
    val sections: List<ArticleSection>,
    val takeaways: List<String>,
    val sources: List<ArticleSource>,
)

class ContentRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    @Volatile
    private var cache: List<Article>? = null

    suspend fun articles(): List<Article> = withContext(Dispatchers.IO) {
        cache ?: mutex.withLock {
            cache ?: loadArticles().also { cache = it }
        }
    }

    suspend fun article(id: String): Article? = articles().firstOrNull { it.id == id }

    fun tipFor(date: LocalDate): String = DailyTips.forDate(date)

    private fun loadArticles(): List<Article> {
        val text = context.assets.open("articles.json").bufferedReader().use { it.readText() }
        return json.decodeFromString<List<Article>>(text).sortedBy { it.id }
    }
}
