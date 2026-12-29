package ua.news.lenta

import net.dankito.readability4j.Readability4J
import org.jsoup.Jsoup
import java.io.File
import java.security.MessageDigest

/** Достаёт полный текст статьи со страницы и хранит его для чтения офлайн. */
object FullText {
    fun load(dir: File, link: String): String? = runCatching {
        val folder = File(dir, "texts").apply { mkdirs() }
        val name = MessageDigest.getInstance("MD5").digest(link.toByteArray())
            .joinToString("") { "%02x".format(it) }
        val file = File(folder, name)
        if (file.exists()) return@runCatching file.readText()

        val page = Jsoup.connect(link)
            .userAgent("Mozilla/5.0 (Linux; Android 10) Lenta/1.0")
            .timeout(15_000)
            .get()
        val content = Readability4J(link, page.outerHtml()).parse().articleContent
            ?: return@runCatching null
        val text = content.select("p, h2, h3, h4, li, blockquote")
            .filter { el -> el.parents().none { it.tagName() == "li" || it.tagName() == "blockquote" } }
            .map { it.text().trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n\n")
        if (text.isNotEmpty()) file.writeText(text)
        text.ifEmpty { null }
    }.getOrNull()
}
