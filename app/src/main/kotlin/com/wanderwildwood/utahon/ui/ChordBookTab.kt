package com.wanderwildwood.utahon.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wanderwildwood.utahon.data.Prefs
import com.wanderwildwood.utahon.music.Chord
import com.wanderwildwood.utahon.music.ChordBook
import com.wanderwildwood.utahon.music.Instrument

/**
 * The chord book: a note picked at the top, and under it every kind of chord on that note, each
 * with its box. A press opens the chord, with the other ways to play it. The instrument is the
 * one in Settings; picking another here changes it there.
 */
@Composable
internal fun ChordBookTab(prefs: Prefs) {
    val instrument by prefs.instrument.collectAsStateWithLifecycle()
    var at by rememberSaveable { mutableStateOf(0) }
    var open by remember { mutableStateOf<Chord?>(null) }
    val rows = remember(at) { ChordBook.of(ChordBook.ROOTS[at]).chunked(2) }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            HouseChoiceRow(
                options = Instrument.entries.map { stringResource(instrumentName(it)) },
                selected = instrument.ordinal,
                onSelect = { prefs.setInstrument(Instrument.entries[it]) },
                compact = true,
            )
            ChordBook.ROOTS.chunked(6).forEachIndexed { r, names ->
                HouseChoiceRow(options = names, selected = at - r * 6, onSelect = { at = r * 6 + it }, compact = true)
            }
        }
        // A new note starts at its first chord.
        key(at, instrument) {
            PagedColumn(modifier = Modifier.fillMaxSize(), showCutRow = true) {
                rows.forEachIndexed { i, pair ->
                    item(key = "r$i") { ChordPair(pair, instrument, onPick = { open = it }) }
                }
            }
        }
    }
    open?.let { c -> ChordDialog(c, instrument, onDismiss = { open = null }) }
}
