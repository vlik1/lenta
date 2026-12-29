package ua.news.lenta

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

val defaultSources = listOf(
    Source("https://www.pravda.com.ua/rss/", "Укр. правда", "Главное", "uk"),
    Source("https://www.epravda.com.ua/rss/", "Экон. правда", "Бизнес", "uk"),
    Source("https://dou.ua/feed/", "DOU", "Технологии", "uk"),
    Source("https://www.eurointegration.com.ua/rss/", "Европ. правда", "Мир", "uk"),
    Source("https://feeds.bbci.co.uk/ukrainian/rss.xml", "BBC Україна", "Мир", "uk"),
    Source("https://www.pravda.com.ua/rus/rss/", "Укр. правда (рус)", "Главное", "ru"),
    Source("https://feeds.bbci.co.uk/russian/rss.xml", "BBC Русская служба", "Мир", "ru"),
    Source("https://itc.ua/feed/", "ITC.ua", "Технологии", "ru"),
    Source("https://rss.unian.net/site/news_ukr.rss", "УНІАН", "Главное", "uk"),
    Source("https://unn.ua/rss/news_uk.xml", "УНН", "Главное", "uk"),
    Source("https://zn.ua/rss/full.rss", "ZN.UA", "Главное", "uk"),
    Source("https://fakty.ua/rss_feed/all", "Факты", "Главное", "uk"),
    Source("https://focus.ua/modules/rss.php", "Фокус", "Главное", "uk"),
    Source("https://www.radiosvoboda.org/api/zrqitl-vomx-tpeoumq", "Радіо Свобода", "Главное", "uk"),
    Source("https://www.radiosvoboda.org/api/zoqiql-vomx-tpepumi", "Радіо Свобода: світ", "Мир", "uk"),
    Source("https://www.radiosvoboda.org/api/zvpk_l-vomx-tpeujjv", "Радіо Свобода: економіка", "Бизнес", "uk"),
    Source("https://rss.dw.com/xml/rss-ukr-all", "DW українською", "Мир", "uk"),
    Source("https://ain.ua/feed/", "AIN.UA", "Технологии", "uk"),
    Source("https://rss.unian.net/site/news_rus.rss", "УНИАН", "Главное", "ru"),
    Source("https://rss.dw.com/xml/rss-ru-all", "DW на русском", "Мир", "ru"),
    Source("https://meduza.io/rss/all", "Meduza", "Мир", "ru")
)

val categories = listOf("Главное", "Мир", "Бизнес", "Технологии", "Другое")

/** Кэш ленты, избранное и свои источники — в JSON-файлах. */
class Store(private val context: Context) {
    private fun read(name: String): List<JSONObject> = runCatching {
        val a = JSONArray(File(context.filesDir, name).readText())
        List(a.length()) { a.getJSONObject(it) }
    }.getOrDefault(emptyList())

    private fun write(name: String, items: List<JSONObject>) {
        runCatching {
            val tmp = File(context.filesDir, "$name.tmp")
            tmp.writeText(JSONArray(items).toString())
            tmp.renameTo(File(context.filesDir, name))
        }
    }

    fun articles(name: String) = read(name).map {
        Article(
            it.getString("link"), it.getString("title"), it.getString("summary"),
            it.optString("image").ifEmpty { null }, it.getLong("time"),
            it.getString("source"), it.getString("category")
        )
    }

    fun saveArticles(name: String, list: List<Article>) = write(name, list.map {
        JSONObject().put("link", it.link).put("title", it.title).put("summary", it.summary)
            .put("image", it.image ?: "").put("time", it.time)
            .put("source", it.source).put("category", it.category)
    })

    fun sources() = read("sources.json").map {
        Source(it.getString("url"), it.getString("name"), it.getString("category"), it.getString("lang"))
    }

    fun saveSources(list: List<Source>) = write("sources.json", list.map {
        JSONObject().put("url", it.url).put("name", it.name)
            .put("category", it.category).put("lang", it.lang)
    })

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    var disabled: Set<String>
        get() = prefs.getStringSet("disabled", emptySet())!!.toSet()
        set(value) = prefs.edit().putStringSet("disabled", value).apply()

    var languages: Set<String>
        get() = prefs.getStringSet("languages", setOf("uk", "ru"))!!.toSet()
        set(value) = prefs.edit().putStringSet("languages", value).apply()
}
