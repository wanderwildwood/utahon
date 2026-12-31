package com.wanderwildwood.utahon.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.buttons.ButtonMMD
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.utahon.R
import com.wanderwildwood.utahon.music.ChordBook
import com.wanderwildwood.utahon.music.Instrument

/** The chord book's two choices side by side, each showing what is picked; a press opens its list. */
@Composable
internal fun ChordPickers(instrument: Instrument, root: String, onInstrument: () -> Unit, onRoot: () -> Unit) {
    val name = stringResource(instrumentName(instrument))
    val instrumentSaid = stringResource(R.string.chords_instrument_said, name)
    val rootSaid = stringResource(R.string.chords_note_said, root)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(HOUSE_GAP),
    ) {
        HouseButton(
            stringResource(R.string.chords_picker, name),
            onInstrument,
            Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = instrumentSaid },
        )
        HouseButton(
            stringResource(R.string.chords_picker, root),
            onRoot,
            Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = rootSaid },
        )
    }
}

/** The instruments, each by its full name, the one in use filled. */
@Composable
internal fun InstrumentDialog(chosen: Instrument, onPick: (Instrument) -> Unit, onDismiss: () -> Unit) {
    PickDialog(stringResource(R.string.chords_instrument), onDismiss) {
        PagedColumn(modifier = Modifier.weight(1f, fill = false)) {
            Instrument.entries.forEach { i ->
                item(key = i.id) {
                    WideButton(
                        stringResource(instrumentName(i)),
                        filled = i == chosen,
                        modifier = Modifier.semantics { selected = i == chosen },
                    ) { onPick(i) }
                }
            }
        }
    }
}

/** The twelve notes, large: three across, or six where the phone is turned sideways. */
@Composable
internal fun RootDialog(chosen: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val screen = LocalConfiguration.current
    val across = if (screen.screenWidthDp > screen.screenHeightDp) 6 else 3
    PickDialog(stringResource(R.string.chords_note), onDismiss) {
        PagedColumn(modifier = Modifier.weight(1f, fill = false)) {
            ChordBook.ROOTS.indices.chunked(across).forEach { row ->
                item(key = "n${row.first()}") {
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(HOUSE_GAP)) {
                        row.forEach { i -> RootButton(ChordBook.ROOTS[i], i == chosen, Modifier.weight(1f)) { onPick(i) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun RootButton(name: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val m = modifier.heightIn(min = 64.dp).semantics { selected = on }
    val words: @Composable () -> Unit = {
        TextMMD(text = name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1)
    }
    if (on) ButtonMMD(onClick = onClick, modifier = m, contentPadding = PaddingValues(4.dp)) { words() }
    else OutlinedButtonMMD(onClick = onClick, modifier = m, contentPadding = PaddingValues(4.dp)) { words() }
}

/** A heading, the choices, and Close, which stays in view however long the choices are. */
@Composable
private fun PickDialog(title: String, onDismiss: () -> Unit, choices: @Composable ColumnScope.() -> Unit) {
    EInkDialog(onDismiss = onDismiss) {
        TextMMD(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        choices()
        Spacer(Modifier.height(8.dp))
        HouseButton(stringResource(R.string.about_close), onDismiss, Modifier.fillMaxWidth())
    }
}
