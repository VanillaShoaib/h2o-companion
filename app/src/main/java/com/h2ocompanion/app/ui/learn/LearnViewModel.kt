package com.h2ocompanion.app.ui.learn

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.h2ocompanion.app.data.Article
import com.h2ocompanion.app.data.ContentRepository
import com.h2ocompanion.app.data.prefs.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class LearnUiState(
    val loading: Boolean = true,
    val articles: List<Article> = emptyList(),
    val allArticles: List<Article> = emptyList(),
    val categories: List<String> = emptyList(),
    val selectedCategory: String? = null,
    val readIds: Set<String> = emptySet(),
    val featured: Article? = null,
)

class LearnViewModel(
    private val contentRepository: ContentRepository,
    private val preferences: UserPreferences,
) : ViewModel() {
    private val loaded = MutableStateFlow<List<Article>>(emptyList())
    private val selectedCategory = MutableStateFlow<String?>(null)

    val uiState: StateFlow<LearnUiState> = combine(
        loaded,
        selectedCategory,
        preferences.settings,
    ) { articles, category, settings ->
        val categories = listOf("All") + articles.map { it.category }.distinct().sorted()
        val filtered = if (category == null) articles else articles.filter { it.category == category }
        val featured = articles.takeIf { it.isNotEmpty() }?.let { list ->
            list[Math.floorMod(LocalDate.now().toEpochDay(), list.size.toLong()).toInt()]
        }
        LearnUiState(
            loading = articles.isEmpty(),
            articles = filtered,
            allArticles = articles,
            categories = categories,
            selectedCategory = category,
            readIds = settings.readArticleIds,
            featured = featured,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LearnUiState(),
    )

    init {
        viewModelScope.launch {
            loaded.value = contentRepository.articles()
        }
    }

    fun selectCategory(category: String?) {
        selectedCategory.value = category
    }

    fun markRead(articleId: String) {
        viewModelScope.launch { preferences.markArticleRead(articleId) }
    }
}
