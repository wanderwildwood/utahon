package com.wanderwildwood.utahon.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ChordBoxWidthTest {
    @Test fun `large where the list is tall`() = assertEquals(150f, chordBoxWidth(450f, 1f), 0.01f)

    @Test fun `no smaller than the song's own list`() = assertEquals(96f, chordBoxWidth(80f, 1.3f), 0.01f)

    @Test fun `fitted to the list between the two`() = assertEquals(120f, chordBoxWidth(178f, 1f), 0.01f)

    @Test fun `four to a page on the phone`() = assertEquals(104.35f, chordBoxWidth(320f, 1f), 0.01f)

    @Test fun `one large when four would be too small`() = assertEquals(150f, chordBoxWidth(280f, 1f), 0.01f)
}
