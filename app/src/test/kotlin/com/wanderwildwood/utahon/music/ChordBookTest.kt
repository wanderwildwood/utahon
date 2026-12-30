package com.wanderwildwood.utahon.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordBookTest {
    @Test fun everyNoteIsThereOnce() = assertEquals((0..11).toList(), ChordBook.ROOTS.map(::pitchClass))

    /** The first shapes a banjo player learns, in open G; the short fifth string first. */
    @Test fun theBanjosFirstShapes() {
        fun way(name: String) = Voicings.of(Chord.parse(name)!!, Instrument.BANJO, limit = 1).first().toString()
        assertEquals("00000", way("G"))
        assertEquals("02012", way("C"))
        assertEquals("02002", way("Em"))
        assertEquals("x2222", way("A"))
        for (root in ChordBook.ROOTS) for (chord in ChordBook.of(root)) for (v in Voicings.of(chord, Instrument.BANJO)) {
            assertTrue("${chord.name}: $v", v.frets[0] <= 0)
        }
        assertEquals(Instrument.BANJO, Instrument.forKind("Banjo Tab", Instrument.GUITAR))
    }

    @Test fun everyChordInTheBookIsReadBackAndCanBePlayed() {
        for (root in ChordBook.ROOTS) for (chord in ChordBook.of(root)) {
            assertEquals(chord, Chord.parse(chord.name))
            for (i in Instrument.entries) {
                val way = Voicings.of(chord, i, limit = 1).firstOrNull()
                // A thirteenth or a major ninth has more notes than four strings hold.
                if (way == null) assertTrue("${chord.name} on ${i.id}", i != Instrument.GUITAR)
                else assertTrue("${chord.name} on ${i.id}: $way", Voicings.sounds(way, chord, i))
            }
        }
    }
}
