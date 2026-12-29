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
    Source("https://meduza.io/rss/all", "Meduza", "Мир", "ru"),
    Source("https://www.rbc.ua/static/rss/all.ukr.rss.xml", "РБК-Україна", "Главное", "uk"),
    Source("https://lb.ua/rss/ukr/news.xml", "LB.ua", "Главное", "uk"),
    Source("https://lb.ua/rss/ukr/world.xml", "LB.ua: світ", "Мир", "uk"),
    Source("https://lb.ua/rss/ukr/economics.xml", "LB.ua: економіка", "Бизнес", "uk"),
    Source("https://www.rbc.ua/static/rss/ukrnet.economic.ukr.rss.xml", "РБК: економіка", "Бизнес", "uk"),
    Source("https://www.rbc.ua/static/rss/ukrnet.sport.ukr.rss.xml", "РБК: спорт", "Спорт", "uk"),
    Source("https://www.rbc.ua/static/rss/ukrnet.culture.ukr.rss.xml", "РБК: культура", "Культура", "uk"),
    Source("https://lb.ua/rss/ukr/culture.xml", "LB.ua: культура", "Культура", "uk"),
    Source("https://www.radiosvoboda.org/api/ztpmmyl-vomx-tpekjymv", "Радіо Свобода: спорт", "Спорт", "uk"),
    Source("https://www.radiosvoboda.org/api/zmqipl-vomx-tpeyum_", "Радіо Свобода: культура", "Культура", "uk"),
    Source("https://news.liga.net/all/rss.xml", "Liga.net", "Главное", "ru"),
    Source("https://news.liga.net/world/rss.xml", "Liga: мир", "Мир", "ru"),
    Source("https://news.liga.net/sport/rss.xml", "Liga: спорт", "Спорт", "ru"),
    Source("https://news.liga.net/culture/rss.xml", "Liga: культура", "Культура", "ru"),
    Source("https://news.liga.net/health/rss.xml", "Liga: здоровье", "Другое", "ru"),
    Source("https://biz.liga.net/all/rss.xml", "Liga: бизнес", "Бизнес", "ru"),
    Source("https://finance.liga.net/export/all/rss.xml", "Liga: финансы", "Бизнес", "ru"),
    Source("https://tech.liga.net/all/rss.xml", "Liga: технологии", "Технологии", "ru"),
    Source("https://www.obozrevatel.com/out/rss/lastnews.xml", "Обозреватель", "Главное", "ru"),
    Source("https://strana.news/xml/rss.xml", "Страна.ua", "Главное", "ru"),
    Source("https://nv.ua/rss/all.xml", "NV", "Главное", "ru"),
    Source("https://nv.ua/rss/2318.xml", "NV: мир", "Мир", "ru"),
    Source("https://nv.ua/rss/2292.xml", "NV: бизнес", "Бизнес", "ru"),
    Source("https://nv.ua/rss/2346.xml", "NV: техно", "Технологии", "ru"),
    Source("https://nv.ua/rss/2371.xml", "NV: спорт", "Спорт", "ru"),
    Source("https://nv.ua/rss/371.xml", "NV: культура", "Культура", "ru"),
    Source("https://ua.today/rss", "UA.Today", "Главное", "uk"),
    Source("https://telegraf.com.ua/rss", "Телеграф", "Главное", "ru"),
    Source("https://habr.com/ru/rss/articles/", "Хабр", "Технологии", "ru"),
    Source("https://overclockers.ru/rss/news.rss", "Overclockers.ru", "Технологии", "ru")
)

val categories = listOf("Главное", "Мир", "Бизнес", "Технологии", "Спорт", "Культура", "Другое")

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
