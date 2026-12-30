package com.wanderwildwood.utahon.music

/** The faces a printed song is set in. */
enum class Face(val size: Float) { TITLE(18f), SMALL(9.5f), WORDS(11.5f), CHORD(11.5f), PART(11.5f), TAB(8.5f) }

/** One piece of writing on a page: its left edge and its baseline, in points from the top left corner. */
data class Ink(val x: Float, val y: Float, val text: String, val face: Face)

/** A sheet of paper, in points, and the edge left white all round it. */
data class Paper(val width: Float, val height: Float, val margin: Float)

/**
 * A song laid out on paper: chords in bold over their syllables, words wrapping at the edge of
 * the page, a part's name never left alone at the foot, a system of tablature never cut across
 * two pages. Only the arithmetic is here; [width] measures a piece of writing in its face, so
 * the layout can be tested off the phone.
 */
class PrintedSong(private val paper: Paper, private val width: (String, Face) -> Float) {

    /** Rows that stay together: how tall they are, and their writing, measured from their own top. */
    private class Block(val height: Float, val inks: List<Ink>, val withNext: Boolean = false, val blank: Boolean = false)

    private val across = paper.width - 2 * paper.margin
    private val foot = paper.height - paper.margin - FOOT

    /** The pages of a song. [under] is what goes in small type under the title, a line each. */
    fun pages(title: String, under: List<String>, lines: List<SheetLine>, semitones: Int): List<List<Ink>> {
        val flats = Sheet.flats(lines, semitones)
        val name = { c: Chord -> c.transposed(semitones, flats).name }
        val blocks = ArrayList<Block>()
        wrapped(title, Face.TITLE).forEach { blocks += Block(23f, listOf(Ink(0f, 18f, it, Face.TITLE)), withNext = true) }
        under.filter { it.isNotBlank() }.flatMap { wrapped(it, Face.SMALL) }
            .forEach { blocks += Block(13f, listOf(Ink(0f, 10f, it, Face.SMALL)), withNext = true) }
        blocks += Block(10f, emptyList(), blank = true)
        for (line in Tablature.movedLines(lines, semitones)) blocks += set(line, name)

        val pages = ArrayList<List<Ink>>()
        var page = ArrayList<Ink>()
        var y = paper.margin
        for ((i, b) in blocks.withIndex()) {
            // What must follow on the same page: everything up to the first row that may stand last.
            var need = b.height
            var j = i
            while (blocks[j].withNext && j + 1 < blocks.size) need += blocks[++j].height
            if (page.isNotEmpty() && y + need > foot && need <= foot - paper.margin || y + b.height > foot && page.isNotEmpty()) {
                pages += page
                page = ArrayList()
                y = paper.margin
            }
            if (b.blank && page.isEmpty()) continue
            val top = y
            b.inks.forEach { page += it.copy(x = it.x + paper.margin, y = it.y + top) }
            y += b.height
        }
        if (page.isNotEmpty() || pages.isEmpty()) pages += page
        if (pages.size == 1) return pages
        return pages.mapIndexed { i, p ->
            val number = "${i + 1} / ${pages.size}"
            p + Ink(paper.width - paper.margin - width(number, Face.SMALL), paper.height - paper.margin, number, Face.SMALL)
        }
    }

    private fun set(line: SheetLine, name: (Chord) -> String): List<Block> = when (line) {
        SheetLine.Blank -> listOf(Block(9f, emptyList(), blank = true))
        is SheetLine.Part -> wrapped(line.name, Face.PART).map { Block(17f, listOf(Ink(0f, 13f, it, Face.PART)), withNext = true) }
        is SheetLine.Words -> wrapped(line.text, Face.WORDS).map { Block(ROW, listOf(Ink(0f, BASE, it, Face.WORDS))) }
        is SheetLine.Chords -> run(line.marks, name, gap = 12f)
        is SheetLine.Said -> run(line.marks, name, gap = width(" ", Face.WORDS))
        is SheetLine.Sung -> sung(line, name)
        is SheetLine.Tab -> tab(line)
    }

    /** Chords and words in the order they are written, on as many rows as they take. */
    private fun run(marks: List<Mark>, name: (Chord) -> String, gap: Float): List<Block> {
        val rows = ArrayList<ArrayList<Ink>>().apply { add(ArrayList()) }
        var x = 0f
        for (m in marks) {
            val (text, face) = if (m is Mark.Of) (m.before + name(m.chord) + m.after) to Face.CHORD else (m as Mark.Word).text to Face.WORDS
            val w = width(text, face)
            if (x > 0f && x + w > across) { rows.add(ArrayList()); x = 0f }
            rows.last() += Ink(x, BASE, text, face)
            x += w + gap
        }
        return rows.map { Block(ROW, it) }
    }

    /** A sung line: a word is never cut, and where chords crowd, the words are moved apart. */
    private fun sung(line: SheetLine.Sung, name: (Chord) -> String): List<Block> {
        val space = width(" ", Face.WORDS)
        val rows = ArrayList<ArrayList<Ink>>().apply { add(ArrayList()) }
        var x = 0f
        var free = 0f   // where the next chord may start
        for (word in Sheet.words(line)) {
            fun lay(from: Float, chordsFrom: Float): Triple<List<Ink>, Float, Float> {
                val inks = ArrayList<Ink>()
                var at = from
                var clear = chordsFrom
                for (piece in word) {
                    piece.chord?.let {
                        at = maxOf(at, clear)
                        val text = name(it)
                        inks += Ink(at, BASE, text, Face.CHORD)
                        clear = at + width(text, Face.CHORD) + CHORD_GAP
                    }
                    if (piece.text.isNotEmpty()) inks += Ink(at, BASE, piece.text, Face.WORDS)
                    at += width(piece.text, Face.WORDS)
                }
                return Triple(inks, at, clear)
            }
            var laid = lay(x, free)
            if (rows.last().isNotEmpty() && maxOf(laid.second, laid.third - CHORD_GAP) > across) {
                rows.add(ArrayList())
                laid = lay(0f, 0f)
            }
            rows.last() += laid.first
            // A chord with no word under it is not written over by the next word.
            x = if (word.all { it.text.isEmpty() }) maxOf(laid.second, laid.third) else laid.second + space
            free = laid.third
        }
        return rows.map { row ->
            if (row.none { it.face == Face.CHORD }) Block(ROW, row)
            else Block(2 * ROW - 1f, row.map { if (it.face == Face.CHORD) it else it.copy(y = it.y + ROW - 2f) })
        }
    }

    private fun tab(line: SheetLine.Tab): List<Block> {
        val columns = (across / width("-", Face.TAB)).toInt()
        return Sheet.cut(line.rows, columns).map { system ->
            Block(system.size * TAB_ROW + 8f, system.mapIndexed { i, row -> Ink(0f, 4f + (i + 1) * TAB_ROW - 2f, row, Face.TAB) })
        }
    }

    /** Text cut into rows at its spaces; a word longer than the page is cut where the page ends. */
    private fun wrapped(text: String, face: Face): List<String> {
        val rows = ArrayList<String>()
        var row = ""
        for (word in text.trim().split(Regex("""\s+"""))) {
            if (row.isNotEmpty() && width("$row $word", face) <= across) { row = "$row $word"; continue }
            if (row.isNotEmpty()) rows += row
            row = word
            while (row.length > 1 && width(row, face) > across) {
                var n = row.length - 1
                while (n > 1 && width(row.substring(0, n), face) > across) n--
                rows += row.substring(0, n)
                row = row.substring(n)
            }
        }
        if (row.isNotEmpty()) rows += row
        return rows
    }

    private companion object {
        const val ROW = 15f
        const val BASE = 11.5f
        const val TAB_ROW = 10.5f
        const val CHORD_GAP = 5f
        /** Room kept over the bottom edge for the page number. */
        const val FOOT = 16f
    }
}
