package com.wanderwildwood.utahon.importer

import com.wanderwildwood.utahon.importer.Html.each
import com.wanderwildwood.utahon.music.Chord
import com.wanderwildwood.utahon.music.ChordPro

/**
 * A song laid out in boxes, as many pages set one: a line is a row of small boxes, and each box
 * holds a chord with the words sung to it beneath. Read as the page is built rather than as text,
 * since nothing in the text says which words a chord stands over.
 */
internal object ChordBoxes {

    private class Node(val tag: String, val chord: Boolean) {
        val inside = ArrayList<Any>()
        val boxes: List<Node> get() = inside.filterIsInstance<Node>()

        fun text(out: StringBuilder = StringBuilder()): String {
            for (x in inside) if (x is Node) x.text(out) else out.append(x as String)
            return out.toString()
        }
    }

    private val TAG = Regex("""<(/?)([a-zA-Z][a-zA-Z0-9]*)\b([^>]*)>""")
    private val CHORD = Regex("""(?i)\b(?:class|data-[a-z-]+)\s*=\s*["'][^"']*chord""")
    private val EMPTY = setOf("br", "img", "hr", "input", "meta", "link", "wbr", "source", "col", "area", "embed")

    /** The song's lines, chords over words, or null when the page has no such boxes. */
    fun read(html: String): String? {
        val shown = Html.shown(html)
        if (!CHORD.containsMatchIn(shown)) return null
        val out = ArrayList<String>()
        val waiting = arrayListOf(tree(shown))
        while (waiting.isNotEmpty()) {
            val n = waiting.removeAt(waiting.lastIndex)
            val boxes = n.boxes
            if (boxes.isNotEmpty() && boxes.all(::isPair)) out += line(boxes) else waiting += boxes.asReversed()
        }
        return out.joinToString("\n").takeIf { it.isNotBlank() }
    }

    private fun tree(html: String): Node {
        val top = Node("", false)
        val open = arrayListOf(top)
        var at = 0
        TAG.each(html) { m ->
            if (m.start() > at) open.last().inside += html.substring(at, m.start())
            at = m.end()
            val tag = m.group(2)!!.lowercase()
            val rest = m.group(3)!!
            if (m.group(1)!!.isNotEmpty()) {
                val its = open.indexOfLast { it.tag == tag }
                if (its > 0) while (open.size > its) open.removeAt(open.lastIndex)
            } else if (tag !in EMPTY && !rest.endsWith("/")) {
                val n = Node(tag, CHORD.containsMatchIn(rest))
                open.last().inside += n
                if (open.size < DEEPEST) open += n
            }
        }
        return top
    }

    private fun name(n: Node) = Html.tidy(Html.decode(n.text()))

    /** A box with two things in it: a place for a chord, filled or not, and words that are not one. */
    private fun isPair(n: Node): Boolean {
        val (chord, words) = n.boxes.takeIf { it.size == 2 } ?: return false
        if (!chord.chord || n.inside.any { it is String && it.isNotBlank() }) return false
        return words.boxes.none { it.boxes.isNotEmpty() } && name(chord).let { it.isEmpty() || Chord.parse(it) != null }
    }

    private fun line(boxes: List<Node>): String {
        val s = boxes.joinToString("") { box ->
            val (chord, words) = box.boxes
            val named = name(chord)
            val sung = Html.decode(words.text()).replace('\u00A0', ' ').replace(Regex("""\s*\n\s*"""), "").replace(Regex(" +"), " ")
            (if (named.isEmpty()) "" else "[$named]") + sung
        }
        return ChordPro.over(s).joinToString("\n")
    }

    private const val DEEPEST = 400
}
