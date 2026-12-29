package ua.news.lenta

import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.helpers.DefaultHandler
import java.io.StringReader
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.time.OffsetDateTime
import java.util.Locale
import javax.xml.parsers.SAXParserFactory

data class Source(val url: String, val name: String, val category: String, val lang: String)

data class Article(
    val link: String, val title: String, val summary: String,
    val image: String?, val time: Long, val source: String, val category: String
)

/** Разбор RSS 2.0 и Atom. Без Android-зависимостей. */
object FeedParser {
    fun decode(bytes: ByteArray): String {
        val head = String(bytes, 0, minOf(bytes.size, 200), Charsets.ISO_8859_1)
        val name = Regex("encoding=[\"']([^\"']+)").find(head)?.groupValues?.get(1)
        val charset = runCatching { Charset.forName(name) }.getOrDefault(Charsets.UTF_8)
        return String(bytes, charset).removePrefix("\uFEFF").trimStart()
    }

    fun parse(bytes: ByteArray, source: Source): List<Article> {
        val result = mutableListOf<Article>()
        val handler = object : DefaultHandler() {
            var inItem = false
            val fields = HashMap<String, String>()
            val text = StringBuilder()

            override fun startElement(uri: String?, local: String?, q: String?, a: Attributes) {
                val tag = q?.ifEmpty { local } ?: local ?: return
                text.setLength(0)
                if (tag == "item" || tag == "entry") { inItem = true; fields.clear(); return }
                if (!inItem) return
                val url = a.getValue("url")
                val type = a.getValue("type") ?: ""
                if ((tag == "enclosure" && type.startsWith("image")) ||
                    tag == "media:content" || tag == "media:thumbnail"
                ) url?.let { fields.putIfAbsent("image", it) }
                if (tag == "link") {
                    val href = a.getValue("href")
                    val rel = a.getValue("rel") ?: "alternate"
                    if (href != null && rel == "alternate") fields["link"] = href
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                text.append(ch, start, length)
            }

            override fun endElement(uri: String?, local: String?, q: String?) {
                val tag = q?.ifEmpty { local } ?: local ?: return
                if (!inItem) return
                if (tag == "item" || tag == "entry") {
                    inItem = false
                    build(fields, source)?.let { result.add(it) }
                    return
                }
                val value = text.toString().trim()
                if (value.isNotEmpty()) fields.putIfAbsent(tag, value)
                text.setLength(0)
            }

            // Не загружаем внешние DTD
            override fun resolveEntity(publicId: String?, systemId: String?) =
                InputSource(StringReader(""))
        }
        SAXParserFactory.newInstance().newSAXParser()
            .parse(InputSource(StringReader(decode(bytes))), handler)
        return result
    }

    private fun build(f: Map<String, String>, s: Source): Article? {
        val link = f["link"]?.takeIf { it.startsWith("http") } ?: return null
        val title = clean(f["title"] ?: return null)
        val html = f["content:encoded"] ?: f["description"] ?: f["summary"] ?: f["content"] ?: ""
        val image = f["image"]
            ?: Regex("<img[^>]+src=[\"']([^\"']+)").find(html)?.groupValues?.get(1)
        val date = f["pubDate"] ?: f["published"] ?: f["updated"] ?: f["dc:date"]
        return Article(
            link, title, clean(html),
            image?.replaceFirst("http://", "https://"),
            parseDate(date), s.name, s.category
        )
    }

    fun clean(html: String): String {
        val named = mapOf(
            "nbsp" to " ", "amp" to "&", "quot" to "\"", "lt" to "<", "gt" to ">",
            "laquo" to "«", "raquo" to "»", "mdash" to "—", "ndash" to "–",
            "apos" to "'", "hellip" to "…", "rsquo" to "’"
        )
        return html
            .replace(Regex("(?i)<br\\s*/?>|</p>"), "\n")
            .replace(Regex("<[^>]*>"), "")
            .replace(Regex("&(#x?[0-9a-fA-F]+|[a-z]+);")) { m ->
                val e = m.groupValues[1]
                val code = when {
                    e.startsWith("#x") -> e.drop(2).toIntOrNull(16)
                    e.startsWith("#") -> e.drop(1).toIntOrNull()
                    else -> null
                }
                if (code != null && Character.isValidCodePoint(code)) String(Character.toChars(code))
                else named[e] ?: m.value
            }
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n\\s*\\n+"), "\n\n")
            .trim()
    }

    fun parseDate(s: String?): Long {
        if (s == null) return 0
        runCatching { return OffsetDateTime.parse(s).toInstant().toEpochMilli() }
        for (p in listOf("EEE, dd MMM yyyy HH:mm:ss Z", "EEE, dd MMM yyyy HH:mm:ss z", "dd MMM yyyy HH:mm:ss Z")) {
            runCatching { return SimpleDateFormat(p, Locale.US).parse(s)!!.time }
        }
        return 0
    }
}
