package com.wanderwildwood.utahon.importer

import com.wanderwildwood.utahon.data.Song
import com.wanderwildwood.utahon.importer.Html.each
import com.wanderwildwood.utahon.music.ChordPro
import com.wanderwildwood.utahon.music.Sheet
import com.wanderwildwood.utahon.music.SheetLine
import org.json.JSONArray
import org.json.JSONObject

/**
 * Finding the song on a page, any page: of all the text it holds ([PageText]), the piece that
 * reads most like a sheet of chords or tablature. What the song is called and who it is by come
 * from what the page says of itself.
 */
object SongPage {

    fun find(html: String, url: String): Song? {
        val data = PageText.data(html)
        val best = best(PageText.preformatted(html) + PageText.texts(data).filter { certain(it.text) })
            ?: best(listOfNotNull(ChordBoxes.read(html)?.let { PageText.Piece(it) }))
            ?: best(PageText.visible(html).mapNotNull { p -> stretch(p.text)?.let { PageText.Piece(it) } })
            ?: return null
        val named = named(data)
        val titled = titled(Html.title(html)) ?: titled(Html.titleTag(html))
        val about = best.about
        return Song(
            id = "",
            title = named?.first ?: titled?.title ?: about?.word(TITLES) ?: Html.title(html).let { t -> t.replace(SITE, "").trim().ifEmpty { t } },
            artist = named?.second ?: titled?.artist ?: about?.word(ARTISTS).orEmpty(),
            text = best.text,
            kind = titled?.kind.orEmpty(),
            capo = (about?.optInt("capo", 0)?.takeIf { it > 0 } ?: CAPO.find(best.text)?.groupValues?.get(1)?.toIntOrNull() ?: 0).coerceIn(0, 24),
            tuning = (about?.opt("tuning") as? String)?.let(::tuning) ?: TUNING.find(best.text)?.groupValues?.get(1)?.let(::tuning).orEmpty(),
            url = url,
        )
    }

    private fun best(pieces: List<PageText.Piece>): PageText.Piece? = pieces
        .map { PageText.Piece(sheetText(it.text), it.about) }
        .filter { looksLikeSheet(it.text) }
        .maxWithOrNull(compareBy({ music(it.text) }, { p -> p.text.count { !it.isWhitespace() } }, { it.about != null }, { -it.text.length }))

    // Marks set round a chord or a system in pairs, "[ch]Am[/ch]": the pair goes, what is inside stays.
    private val CLOSER = Regex("""\[/([a-zA-Z]{1,8})\]""")

    /** A sheet as plain chords over words, from however the page wrote it. */
    fun sheetText(found: String): String {
        var s = found.replace("\r\n", "\n").replace('\r', '\n').replace('\u00A0', ' ')
        val marks = LinkedHashSet<String>()
        CLOSER.each(s) { marks += it.group(1)!! }
        for (mark in marks) s = s.replace("[$mark]", "").replace("[/$mark]", "")
        if (ChordPro.looksLike(s)) ChordPro.read(s).text.let { if (music(it) > music(s)) s = it }
        return english(s.split('\n')).joinToString("\n") { it.trimEnd() }.replace(Regex("\n{3,}"), "\n\n").trim('\n') + "\n"
    }

    private val GERMAN = Regex("""(?<![^\s(|/])([HB])(?![A-Za-z]*[^\sA-Za-z0-9#+()/|,.-])""")
    private val GERMAN_STRING = Regex("""^(\s*)H(?=[|:\-])""")

    /** A sheet that names its notes the German way, where H is B and B is B flat, in the names this app reads. */
    private fun english(lines: List<String>): List<String> {
        fun turned(line: String): String {
            val out = StringBuilder()
            var at = 0
            for (m in GERMAN.findAll(line)) {
                if (m.range.first < at) continue
                out.append(line, at, m.range.first).append(if (m.value == "H") "B" else "Bb")
                at = m.range.last + 1
                if (m.value == "B") {
                    // A letter more: one space less after the chord, so the next one stays over its word.
                    var end = at
                    while (end < line.length && !line[end].isWhitespace()) end++
                    out.append(line, at, end)
                    at = if (line.startsWith("  ", end)) end + 1 else end
                }
            }
            return out.append(line, at, line.length).toString()
        }
        fun chords(line: String) = Sheet.chordLine(line)?.second?.size ?: 0
        val german = lines.any { l -> chords(l) == 0 && 'H' in l && chords(turned(l)) >= 2 }
        return lines.map { l ->
            when {
                GERMAN_STRING.containsMatchIn(l) && Sheet.isTab(GERMAN_STRING.replace(l, "$1B")) -> GERMAN_STRING.replace(l, "$1B")
                german && chords(l) == 0 && 'H' in l -> turned(l).takeIf { chords(it) > 0 } ?: l
                german && chords(l) > 0 -> turned(l)
                else -> l
            }
        }
    }

    /** How many of [text]'s lines are music: chords, or a string of tablature. */
    private fun music(text: String): Int = Sheet.read(text).sumOf { l ->
        when (l) {
            is SheetLine.Tab -> l.rows.size
            is SheetLine.Sung, is SheetLine.Chords -> 1
            else -> 0
        }
    }

    /** True for text with at least two lines of chords or tablature in it. */
    fun looksLikeSheet(text: String): Boolean = music(text) >= 2

    /** The same, for text that nothing marks as a sheet: with chords or tablature enough that stray letters are not taken for them. */
    private fun certain(found: String): Boolean {
        if (CODE.findAll(found).take(3).count() == 3) return false
        val lines = Sheet.read(sheetText(found))
        val chords = lines.sumOf { l ->
            when (l) {
                is SheetLine.Sung -> l.chords.size
                is SheetLine.Chords -> l.marks.size
                else -> 0
            }
        }
        return chords >= 4 || lines.any { it is SheetLine.Tab && it.rows.size >= 3 }
    }

    // What stands between two values in data, never in a song: a quote mark, then a colon or a comma, then another.
    private val CODE = Regex("""["']\s*[:,]\s*["'\[\{]""")

    private val PART = Regex("""^\s*\[[^\[\]]{1,40}\]\s*$""")

    /**
     * The stretch of a page's lines that is a sheet: from its first line of chords or tablature to
     * the words under its last. A page has plenty of single letters on it, so it takes three
     * lines with two chords or more, or of tablature, to be one.
     */
    private fun stretch(text: String): String? {
        val lines = text.split('\n')
        fun chords(i: Int) = Sheet.chordLine(lines[i])?.second?.size ?: 0
        val music = lines.indices.filter { Sheet.isTab(lines[it]) || chords(it) > 0 }
        if (music.isEmpty()) return null
        val runs = ArrayList<ArrayList<Int>>()
        for (i in music) if (runs.isEmpty() || i - runs.last().last() > APART) runs += arrayListOf(i) else runs.last() += i
        val run = runs.maxByOrNull { r -> r.count { chords(it) >= 2 || Sheet.isTab(lines[it]) } }!!
        if (run.count { chords(it) >= 2 || Sheet.isTab(lines[it]) } < 3) return null
        var from = run.first()
        while (from > 0 && (lines[from - 1].isBlank() || PART.matches(lines[from - 1]))) from--
        val last = run.last()
        val to = if (last + 1 < lines.size && !Sheet.isTab(lines[last])) last + 1 else last
        return lines.subList(from, to + 1).joinToString("\n")
    }

    /** Lines of words between two lines of chords before they are no longer the same song. */
    private const val APART = 14

    private val TITLES = Regex("""(?i)^(song|track)?[_-]?(name|title)$""")
    private val ARTISTS = Regex("""(?i)^(by)?(artist|performer|band)[_-]?(name)?$""")

    private fun JSONObject.word(key: Regex): String? =
        keys().asSequence().filter { key.matches(it) }.mapNotNull { words(opt(it)) }.firstOrNull()

    /** A name as data gives it: written out, or the name of an object, or of the first in a list. */
    private fun words(v: Any?): String? = when (v) {
        is String -> Html.tidy(Html.decode(v)).ifEmpty { null }
        is JSONObject -> words(v.opt("name") as? String)
        is JSONArray -> words(v.opt(0).takeIf { it !is JSONArray })
        else -> null
    }

    /** The song and its artist as a page describes itself to search engines (schema.org), when it says both. */
    private fun named(data: List<Any>): Pair<String, String>? {
        fun look(v: Any?, deep: Int): Pair<String, String>? {
            if (deep > 4) return null
            if (v is JSONArray) return (0 until minOf(v.length(), 40)).firstNotNullOfOrNull { look(v.opt(it), deep + 1) }
            if (v !is JSONObject) return null
            if (v.opt("@type")?.toString()?.contains("Music") == true) {
                val name = words(v.opt("name"))
                val by = words(v.opt("byArtist"))
                if (name != null && by != null) return name to by
            }
            return look(v.opt("@graph"), deep + 1)
        }
        return look(JSONArray(data), 0)
    }

    private class Titled(val title: String, val artist: String, val kind: String)

    private const val KIND = """((?:(?:guitar|ukulele|bass|mandolin|banjo)\s+)?(?:chords?|tabs?|tablature))(?:\s*(?:&|and|,)\s*(?:lyrics|tabs?|chords?))?"""
    private val SITE = Regex("""\s+(?:@|\||::)\s+.*$""")
    private val BY = Regex("""(?i)^(.+?)\s+$KIND\s+by\s+(.+)$""")
    private val COMMA = Regex("""(?i)^([^,]+?)\s+$KIND\s*,\s+([^,]+)$""")
    private val DASHED = Regex("""(?i)^(.+?)\s+[-–—]\s+(.+?)\s+\(?$KIND\)?$""")

    /** A page title taken apart: "Lantern Road chords by Ada Whitlock", "Ada Whitlock - Lantern Road (Chords)". */
    private fun titled(title: String): Titled? {
        val t = title.replace(SITE, "").trim()
        BY.find(t)?.let { return Titled(calm(it.groupValues[1]), calm(it.groupValues[3]), kind(it.groupValues[2])) }
        COMMA.find(t)?.let { return Titled(calm(it.groupValues[1]), calm(it.groupValues[3]), kind(it.groupValues[2])) }
        DASHED.find(t)?.let { return Titled(calm(it.groupValues[2]), calm(it.groupValues[1]), kind(it.groupValues[3])) }
        return null
    }

    private fun kind(s: String) = s.lowercase().split(Regex("""\s+""")).joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }

    /** A name shouted in capitals, said quietly. */
    private fun calm(s: String): String =
        if (s.length < 4 || s.any { it.isLowerCase() }) s.trim()
        else s.trim().lowercase().split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }

    private val CAPO = Regex("""(?im)^\W*capo\b[^\d\n]{0,16}(\d{1,2})(?!\d)""")
    private val TUNING = Regex("""(?im)^\W*tuning\s*[:=]\s*((?:[A-G][#b]?[ \t,-]*){4,8})\s*$""")
    private val NOTE = Regex("""[A-Ga-g][#b]?""")

    /** A tuning as this app writes one, "D A D G B E"; empty for a guitar's usual one, and for anything else. */
    private fun tuning(s: String): String {
        val notes = NOTE.findAll(s).map { m -> m.value.replaceFirstChar { it.uppercase() } }.toList()
        if (notes.joinToString("") == "EADGBE") return ""
        return if (notes.size in 4..8 && NOTE.replace(s, "").all { it.isWhitespace() || it in ",-" }) notes.joinToString(" ") else ""
    }
}
