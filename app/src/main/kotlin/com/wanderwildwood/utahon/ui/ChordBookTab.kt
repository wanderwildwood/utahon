package com.wanderwildwood.utahon.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wanderwildwood.utahon.data.Prefs
import com.wanderwildwood.utahon.music.Chord
import com.wanderwildwood.utahon.music.ChordBook

/**
 * The chord book: an instrument and a note picked at the top, and under them every kind of chord
 * on that note, each with its box. A press opens the chord, with the other ways to play it. The
 * instrument is the one in Settings; picking another here changes it there.
 */
@Composable
internal fun ChordBookTab(prefs: Prefs) {
    val instrument by prefs.instrument.collectAsStateWithLifecycle()
    var at by rememberSaveable { mutableStateOf(0) }
    var pickingInstrument by rememberSaveable { mutableStateOf(false) }
    var pickingRoot by rememberSaveable { mutableStateOf(false) }
    var open by remember { mutableStateOf<Chord?>(null) }
    val rows = remember(at) { ChordBook.of(ChordBook.ROOTS[at]).chunked(2) }
    Column(Modifier.fillMaxSize()) {
        ChordPickers(instrument, ChordBook.ROOTS[at], onInstrument = { pickingInstrument = true }, onRoot = { pickingRoot = true })
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val boxWidth = chordBoxWidth(maxHeight.value, LocalDensity.current.fontScale).dp
            // A new note starts at its first chord.
            key(at, instrument) {
                PagedColumn(modifier = Modifier.fillMaxSize(), showCutRow = true) {
                    rows.forEachIndexed { i, pair ->
                        item(key = "r$i") { ChordPair(pair, instrument, onPick = { open = it }, width = boxWidth) }
                    }
                }
            }
        }
    }
    if (pickingInstrument) {
        InstrumentDialog(
            instrument,
            onPick = {
                prefs.setInstrument(it)
                pickingInstrument = false
            },
            onDismiss = { pickingInstrument = false },
        )
    }
    if (pickingRoot) {
        RootDialog(
            at,
            onPick = {
                at = it
                pickingRoot = false
            },
            onDismiss = { pickingRoot = false },
        )
    }
    open?.let { c -> ChordDialog(c, instrument, onDismiss = { open = null }) }
}

/**
 * How wide a chord box is in the book, in dp: four chords to a page where the list has the room,
 * otherwise as large as shows one whole chord with its name (sideways), and never below the size
 * in a song's own list.
 */
internal fun chordBoxWidth(listHeight: Float, fontScale: Float): Float {
    val four = widthForHeight(listHeight / 2, fontScale)
    return (if (four >= SMALLEST) four else widthForHeight(listHeight, fontScale)).coerceIn(SMALLEST, 150f)
}

/** A box this wide stands [height] tall with the chord's name above it. */
private fun widthForHeight(height: Float, fontScale: Float) = (height - 40f * fontScale) / 1.15f

private const val SMALLEST = 96f
