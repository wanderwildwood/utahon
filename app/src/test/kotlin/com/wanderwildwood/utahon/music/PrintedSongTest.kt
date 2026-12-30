package com.wanderwildwood.utahon.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrintedSongTest {

    private val paper = Paper(595f, 842f, 43f)
    private val measure = { s: String, f: Face -> s.length * f.size * 0.6f }
    private fun pages(text: String, semitones: Int = 0, on: Paper = paper) =
        PrintedSong(on, measure).pages("Lantern Road", listOf("Ada Whitlock", ""), Sheet.read(text), semitones)

    private val verse = "[Verse]\nG            C\nLantern on the hill tonight\nAm           F\nKeep a little candle light\n\n"

    @Test fun aChordStandsOverItsSyllableAndMovesWithTheKey() {
        val page = pages(verse, 2).single()
        val a = page.first { it.text == "A" && it.face == Face.CHORD }
        val d = page.first { it.text == "D" && it.face == Face.CHORD }
        val lantern = page.first { it.text == "Lantern" }
        val e = page.first { it.text == "e" }
        assertEquals(lantern.x, a.x)
        assertEquals(e.x, d.x)
        assertTrue(a.y < lantern.y)
        assertTrue(page.none { it.text == "G" && it.x == lantern.x })
    }

    @Test fun nothingLeavesThePageAndNoPartIsLeftAtItsFoot() {
        val tab = "e|" + "-0-2-3-".repeat(30) + "\nB|" + "-------".repeat(30) + "\n\n"
        val long = "Words " + "and more words ".repeat(30) + "\n\n"
        val crowded = "C G Am F C G Am F\nLa la\n\n"
        for (size in listOf(paper, Paper(842f, 595f, 43f), Paper(298f, 420f, 43f))) {
            val all = pages((verse + tab + long + crowded).repeat(6), on = size)
            assertTrue(all.size > 1)
            for (p in all) {
                p.forEach {
                    assertTrue("$it", it.x >= size.margin - 0.01f && it.x + measure(it.text, it.face) <= size.width - size.margin + 0.5f)
                    assertTrue("$it", it.y > size.margin && it.y <= size.height - size.margin + 0.01f)
                }
                val rows = p.filter { it.face != Face.SMALL }
                assertTrue(rows.maxByOrNull { it.y }!!.face != Face.PART)
            }
            assertEquals("1 / ${all.size}", all.first().last().text)
        }
    }

    @Test fun nothingIsWrittenOverAnotherChord() {
        val page = pages("Csus4 G/B Am7 Fmaj7\nI am on\n").single().filter { it.face == Face.CHORD }.sortedBy { it.x }
        assertEquals(4, page.size)
        page.zipWithNext().forEach { (l, r) -> assertTrue(r.y > l.y || l.x + measure(l.text, l.face) <= r.x) }
    }

    @Test fun everySystemOfTablatureStaysWhole() {
        val system = (1..6).joinToString("\n") { "e|--0--2--3--|" } + "\n\n"
        for (p in pages(system.repeat(25))) assertEquals(0, p.count { it.face == Face.TAB } % 6)
    }

    @Test fun anEmptySongIsOnePage() = assertEquals(1, pages("").size)
}
