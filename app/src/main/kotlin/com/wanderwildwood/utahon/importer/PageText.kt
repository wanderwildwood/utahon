package com.wanderwildwood.utahon.importer

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

/**
 * Every place on a web page where a song's sheet may be written, whoever made the page: set as
 * preformatted text, carried as data for the page's own scripts, laid out as ordinary lines,
 * or in small boxes, each with a chord over its words.
 * Nothing here knows one site from another.
 */
internal object PageText {

    /** Text found on a page. [about] is the data it was found among, when it was found in data. */
    class Piece(val text: String, val about: JSONObject? = null)

    private val BLOCK = Regex("""(?is)<(pre|textarea|code)\b[^>]*>(.*?)</\1\s*>""")
    private val BREAK = Regex("""(?i)<br\s*/?>""")
    private val TAG = Regex("""<[^>]*>""")
    private val DATA_START = Regex("""JSON\.parse\(\s*(?=["'])|[=(]\s*(?=[\[\{])""")

    // A break and a box's edge are marked first and made line ends after: edges that meet are one line end.
    private const val EDGE = '\u0001'
    private val EDGES = Regex("""(?i)<\s*/?\s*(?:p|div|li|tr|h[1-6]|section|article|ul|ol|table)\b[^>]*>|<[a-z]+\b[^>]*\bdisplay:\s*block\b[^>]*>""")
    private val MEETING = Regex("""\n?[ \t]*\u0001(?:[ \t\r\n\u0001]*[\n\u0001])?""")
    private val UNSEEN = Regex("""[\u200B-\u200D\u2060\uFEFF]""")

    /** The page's blocks of preformatted text. */
    fun preformatted(html: String): List<Piece> =
        BLOCK.findAll(html).map { Piece(plain(it.groupValues[2])) }.toList()

    /** A piece of HTML as text, its line breaks and spaces kept as they stand. */
    fun plain(html: String): String = tidy(Html.decode(
        html.replace(EDGES, EDGE.toString()).replace(BREAK, "\n").replace(TAG, "").replace(MEETING, "\n"),
    ))

    private fun tidy(s: String) = s.replace("\r\n", "\n").replace('\r', '\n').replace('\u00A0', ' ').replace(UNSEEN, "")

    /** The page as its reader sees it, line by line: once with the line ends its source has, once without. */
    fun visible(html: String): List<Piece> {
        val body = Html.shown(html)
        return listOf(body, body.replace(Regex("""[ \t]*\n\s*"""), " ")).map { Piece(plain(it)) }
    }

    /** All the data a page carries, each read into objects and lists. */
    fun data(html: String): List<Any> {
        val out = ArrayList<Any>()
        for (value in attributes(html)) read(Html.decode(value, passes = 1))?.let { out += it }
        for (script in scripts(html)) {
            val whole = script.trim()
            val first = whole.firstOrNull()
            if (first == '{' || first == '[') {
                read(whole)?.let { out += it; continue }
            }
            for (m in DATA_START.findAll(script).take(MOST_STARTS)) {
                val v = read(script.substring(m.range.last + 1)) ?: continue
                out += if (v is String) read(v) ?: continue else v
            }
        }
        return out.filter { it is JSONObject || it is JSONArray }
    }

    /** The values of attributes that begin as data does. Looked for by hand: one can run to a megabyte, too long for a pattern. */
    private fun attributes(html: String): List<String> {
        val out = ArrayList<String>()
        for (quote in listOf('"', '\'')) {
            val opening = "=$quote"
            var at = html.indexOf(opening)
            while (at >= 0) {
                val from = at + 2
                val to = html.indexOf(quote, from).takeIf { it >= 0 } ?: break
                val first = html[(from until to).firstOrNull { !html[it].isWhitespace() } ?: to]
                val data = to - from >= SHORTEST * 2 && (first == '{' || first == '[' || first == '&')
                if (data) out += html.substring(from, to)
                at = html.indexOf(opening, if (data) to + 1 else from)
            }
        }
        return out
    }

    private fun scripts(html: String): List<String> {
        val out = ArrayList<String>()
        var at = 0
        while (true) {
            val open = html.indexOf("<script", at, ignoreCase = true).takeIf { it >= 0 } ?: break
            val from = html.indexOf('>', open).takeIf { it >= 0 } ?: break
            val to = html.indexOf("</script", from, ignoreCase = true).takeIf { it >= 0 } ?: break
            if (to > from + 1) out += html.substring(from + 1, to)
            at = to + 1
        }
        return out
    }

    /** The first value written in [s], or null when it is not data. */
    private fun read(s: String): Any? = try {
        JSONTokener(s).nextValue().takeIf { it is JSONObject || it is JSONArray || it is String }
    } catch (_: Exception) {
        null
    } catch (_: StackOverflowError) {
        null
    }

    /** Every text of some length in [data], with the object it was found in. */
    fun texts(data: List<Any>): List<Piece> {
        val out = ArrayList<Piece>()
        fun walk(v: Any?, about: JSONObject?, deep: Int) {
            if (deep > DEEPEST) return
            when (v) {
                is JSONObject -> v.keys().forEach { walk(v.opt(it), v, deep + 1) }
                is JSONArray -> for (i in 0 until v.length()) walk(v.opt(i), about, deep + 1)
                is String -> if (v.length >= SHORTEST) {
                    val c = v.trimStart().firstOrNull()
                    val inside = if (c == '{' || c == '[') read(v).takeIf { it is JSONObject || it is JSONArray } else null
                    if (inside is JSONObject || inside is JSONArray && inside.length() > 1) walk(inside, about, deep + 1)
                    out += Piece(if (v.contains("</") || BREAK.containsMatchIn(v)) plain(v) else tidy(v), about)
                }
            }
        }
        data.forEach { walk(it, null, 0) }
        return out
    }

    private const val SHORTEST = 20
    private const val DEEPEST = 40
    private const val MOST_STARTS = 60
}
