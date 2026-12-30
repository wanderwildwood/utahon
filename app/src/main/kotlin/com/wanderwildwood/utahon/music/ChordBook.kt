package com.wanderwildwood.utahon.music

/** The chord book: the twelve notes a chord can be built on, and the kinds shown for each, commonest first. */
object ChordBook {
    /** Each note by the name songs mostly use for it. */
    val ROOTS = listOf("C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B")

    val KINDS = listOf(
        "", "m", "7", "m7", "maj7", "sus4", "sus2", "add9", "6", "m6",
        "9", "m9", "maj9", "7sus4", "5", "dim", "dim7", "m7b5", "aug", "13",
    )

    fun of(root: String): List<Chord> = KINDS.map { Chord(root, it, null) }
}
