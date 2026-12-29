package ua.news.lenta

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

class NewsViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)

    var feed by mutableStateOf(store.articles("feed.json")); private set
    var saved by mutableStateOf(store.articles("saved.json")); private set
    var custom by mutableStateOf(store.sources()); private set
    var languages by mutableStateOf(store.languages); private set
    var disabled by mutableStateOf(store.disabled); private set
    var loading by mutableStateOf(false); private set
    var message by mutableStateOf<String?>(null); private set
    private var job: Job? = null

    init { refresh() }

    /** Источники выбранных языков и свои — то, что можно включать и выключать. */
    fun availableSources() = defaultSources.filter { it.lang in languages } + custom

    private fun activeSources() = availableSources().filter { it.url !in disabled }

    fun refresh() {
        job?.cancel()
        job = viewModelScope.launch {
            loading = true
            message = null
            val sources = activeSources()
            val results = withContext(Dispatchers.IO) {
                coroutineScope { sources.map { s -> async { runCatching { load(s) } } }.awaitAll() }
            }
            ensureActive()
            val failed = sources.indices.filter { results[it].isFailure }.map { sources[it] }
            // Для недоступных источников оставляем то, что было в кэше
            val old = feed.filter { a -> failed.any { it.name == a.source } }
            feed = (results.flatMap { it.getOrDefault(emptyList()) } + old)
                .distinctBy { it.link }.sortedByDescending { it.time }.take(400)
            store.saveArticles("feed.json", feed)
            if (failed.isNotEmpty()) message = "Не загрузились: " + failed.joinToString { it.name }
            loading = false
        }
    }

    private fun load(source: Source): List<Article> {
        val c = URL(source.url).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 10_000
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) Lenta/1.0")
        try {
            check(c.responseCode == 200)
            return FeedParser.parse(c.inputStream.use { it.readBytes() }, source).take(50)
        } finally {
            c.disconnect()
        }
    }

    fun toggleSaved(a: Article) {
        saved = if (saved.any { it.link == a.link }) saved.filter { it.link != a.link }
        else listOf(a) + saved
        store.saveArticles("saved.json", saved)
    }

    fun toggleLanguage(lang: String) {
        languages = if (lang in languages) languages - lang else languages + lang
        store.languages = languages
        applySelection()
    }

    fun toggleSource(s: Source) {
        updateDisabled(if (s.url in disabled) disabled - s.url else disabled + s.url)
    }

    fun selectAll(on: Boolean) {
        val urls = availableSources().map { it.url }.toSet()
        updateDisabled(if (on) disabled - urls else disabled + urls)
    }

    private fun updateDisabled(value: Set<String>) {
        disabled = value
        store.disabled = value
        applySelection()
    }

    private fun applySelection() {
        val names = activeSources().map { it.name }.toSet()
        feed = feed.filter { it.source in names }
        refresh()
    }

    fun addSource(name: String, url: String, category: String) {
        val address = url.trim().removePrefix("http://").removePrefix("https://")
        if (name.isBlank() || address.isBlank()) return
        val full = "https://$address"
        if ((defaultSources + custom).any { it.url == full || it.name == name.trim() }) {
            message = "Такой источник уже есть"
            return
        }
        custom = custom + Source(full, name.trim(), category, "custom")
        store.saveSources(custom)
        refresh()
    }

    fun removeSource(s: Source) {
        custom = custom - s
        store.saveSources(custom)
        disabled = disabled - s.url
        store.disabled = disabled
        feed = feed.filter { it.source != s.name }
        refresh()
    }
}
