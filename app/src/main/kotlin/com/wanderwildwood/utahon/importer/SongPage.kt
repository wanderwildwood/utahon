package com.wanderwildwood.utahon.importer

import com.wanderwildwood.utahon.data.Song
import com.wanderwildwood.utahon.music.Sheet
import com.wanderwildwood.utahon.music.SheetLine

/**
 * Finding the song on a page: its largest block of preformatted text with chords in it, which
 * is how most chord sites set a sheet. Nothing site-specific is read.
 */
object SongPage {

    private val PRE = Regex("""(?is)<pre\b[^>]*>(.*?)</pre\s*>""")
    private val TAG = Regex("""<[^>]*>""")
    private val BREAK = Regex("""(?i)<br\s*/?>""")

    /**
     * The sheet on a page: its largest block of preformatted text that has chords or
     * tablature in it. The page's title is the song's, for the reader to put right.
     */
    fun preformatted(html: String, url: String): Song? {
        val best = PRE.findAll(html)
            .map { Html.decode(it.groupValues[1].replace(BREAK, "\n").replace(TAG, "")).replace("\r\n", "\n").replace(' ', ' ') }
            .filter { looksLikeSheet(it) }
            .maxByOrNull { it.length } ?: return null
        val text = best.split('\n').joinToString("\n") { it.trimEnd() }.replace(Regex("\n{3,}"), "\n\n").trim('\n') + "\n"
        return Song(id = "", title = Html.title(html), text = text, url = url)
    }

    /** True for text with at least two lines of chords or tablature in it. */
    fun looksLikeSheet(text: String): Boolean =
        Sheet.read(text).count { it is SheetLine.Sung || it is SheetLine.Chords || it is SheetLine.Tab } >= 2
}
