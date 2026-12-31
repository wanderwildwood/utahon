package com.wanderwildwood.utahon.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.utahon.R
import com.wanderwildwood.utahon.data.Song
import com.wanderwildwood.utahon.data.Store
import com.wanderwildwood.utahon.data.lengthFrom
import com.wanderwildwood.utahon.data.lengthText
import com.wanderwildwood.utahon.music.ChordPro
import kotlinx.coroutines.launch

/** Under this much room for the sheet, the sheet takes the whole page while it is typed in. */
private val SHEET_MIN = 160.dp

/**
 * A song typed in, pasted in or changed: title, who it is by, and the sheet as one large box, set
 * in a typewriter face so a chord typed over a word stays over it. The capo, tuning, length and
 * source are a page of their own, behind the row under the box.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(store: Store, id: String?, draft: Song?, note: Int, onDone: (String?) -> Unit) {
    val start = remember(id) { id?.let { store.get(it) } ?: draft ?: Song(id = "", title = "") }
    var title by rememberSaveable { mutableStateOf(start.title) }
    var artist by rememberSaveable { mutableStateOf(start.artist) }
    var capo by rememberSaveable { mutableStateOf(if (start.capo > 0) start.capo.toString() else "") }
    var tuning by rememberSaveable { mutableStateOf(start.tuning) }
    var text by rememberSaveable { mutableStateOf(start.text) }
    var url by rememberSaveable { mutableStateOf(start.url) }
    var length by rememberSaveable { mutableStateOf(lengthText(start.length)) }
    // The song as it was when the editor opened, kept across a rebuilt window, so a sync that
    // changes it meanwhile is noticed at Save.
    val base by rememberSaveable { mutableStateOf(start.modified) }
    val copySuffix = stringResource(R.string.phone_copy_suffix)
    var leaving by rememberArmedFlag(disarmOnBack = false)
    var nameless by rememberSaveable { mutableStateOf(false) }
    var details by rememberSaveable { mutableStateOf(false) }
    var sheetFocused by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val list = rememberLazyListState()
    val moving = rememberCoroutineScope()

    // A draft made from a page or from shared text is not yet saved, so leaving it asks.
    fun changed() = (id == null && draft != null) || title != start.title || artist != start.artist ||
        capo != (if (start.capo > 0) start.capo.toString() else "") || tuning != start.tuning ||
        text != start.text || url != start.url || length != lengthText(start.length)

    fun save() {
        if (title.isBlank()) {
            nameless = true
            // The title may be off the page while the sheet is typed in: bring it back.
            focus.clearFocus()
            moving.launch { list.scrollToItem(0) }
            return
        }
        // A sheet pasted in as ChordPro (chords in brackets inside the words) is kept the way
        // every other sheet is: chords over the words.
        val pro = if (ChordPro.looksLike(text)) ChordPro.read(text) else null
        val kept = store.saveEdit(
            start.copy(
                title = title.trim(),
                artist = artist.trim().ifEmpty { pro?.artist.orEmpty() },
                capo = capo.trim().toIntOrNull()?.coerceIn(0, 24) ?: pro?.capo ?: 0,
                tuning = tuning.trim(),
                text = pro?.text ?: (text.replace("\r\n", "\n").trimEnd() + "\n"),
                url = url.trim(),
                length = lengthFrom(length),
            ),
            base,
            copySuffix,
        )
        onDone(kept.id)
    }

    fun leave() {
        if (!changed() || leaving) onDone(null) else leaving = true
    }

    // A sheet's lines are not wrapped: a chord typed over a word has to stay over it, and a line
    // broken in two puts it over the wrong one. The box is as wide as its longest line; the two
    // buttons under it move it a boxful at a time.
    val across = rememberScrollState()

    BackHandler { if (details) details = false else leave() }

    if (details) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
                TopAppBarMMD(
                    title = { TextMMD(text = stringResource(R.string.edit_details_title)) },
                    navigationIcon = { BarButton(Icons.Back, stringResource(R.string.cd_back)) { details = false } },
                )
            },
        ) { padding ->
            PagedColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp),
            ) {
                item(key = "capo") { Field(stringResource(R.string.field_capo), capo, { capo = it.filter(Char::isDigit).take(2) }, number = true) }
                item(key = "tuning") { Field(stringResource(R.string.field_tuning), tuning, { tuning = it }, hint = stringResource(R.string.field_tuning_hint), words = false) }
                item(key = "length") {
                    Field(stringResource(R.string.field_length), length, { length = it.filter { c -> c.isDigit() || c == ':' }.take(5) }, hint = stringResource(R.string.field_length_hint), words = false)
                    TextMMD(text = stringResource(R.string.field_length_note), style = MaterialTheme.typography.labelSmall)
                }
                item(key = "url") { Field(stringResource(R.string.field_url), url, { url = it }, url = true) }
                item(key = "text-note") {
                    TextMMD(text = stringResource(R.string.field_text_note), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 12.dp))
                }
                item(key = "foot") { Spacer(Modifier.height(24.dp)) }
            }
        }
        return
    }

    // What is set behind the row, said under its name.
    val set = listOfNotNull(
        capo.toIntOrNull()?.takeIf { it > 0 }?.let { stringResource(R.string.capo_fret, it) },
        tuning.trim().takeIf { it.isNotEmpty() }?.let { stringResource(R.string.tuning_is, it) },
        length.trim().takeIf { it.isNotEmpty() },
        url.trim().takeIf { it.isNotEmpty() }?.removePrefix("https://")?.removePrefix("www."),
    ).joinToString(" · ")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBarMMD(
                title = {
                    TextMMD(
                        text = when {
                            leaving -> stringResource(R.string.discard_armed)
                            id == null -> stringResource(R.string.new_song)
                            else -> stringResource(R.string.edit_song)
                        },
                    )
                },
                navigationIcon = { BarButton(Icons.Back, stringResource(R.string.cd_discard)) { leave() } },
                actions = { BarText(stringResource(R.string.save)) { save() } },
            )
        },
    ) { padding ->
        BoxWithConstraints(Modifier.padding(padding).fillMaxSize()) {
            val density = LocalDensity.current
            var headHeight by remember { mutableIntStateOf(0) }
            var acrossHeight by remember { mutableIntStateOf(0) }
            // The list only lays out what reaches the page, so the row starts at its least height:
            // that leaves it on the page to be measured.
            var rowHeight by remember { mutableIntStateOf(with(density) { ROW_MIN.roundToPx() }) }
            val wide = across.maxValue in 1 until Int.MAX_VALUE
            val page = constraints.maxHeight
            val buttons = if (wide) acrossHeight else 0
            val left = page - headHeight - buttons - rowHeight
            // Little room (the keyboard up, the phone sideways, large type): the sheet gets a
            // page of its own, and while it is typed in nothing else is on the page.
            val tight = left < with(density) { SHEET_MIN.roundToPx() }
            val alone = tight && sheetFocused
            val sheetHeight = with(density) { (if (tight) page - buttons else left).toDp() }.coerceAtLeast(64.dp)
            // Back, once the keyboard is down, gives the title and the rest their place again.
            BackHandler(enabled = alone) { focus.clearFocus() }
            // They come back above the sheet, and the list keeps its place on the sheet, so it is taken
            // to the top for them to be seen.
            LaunchedEffect(alone) { if (!alone) list.scrollToItem(0) }

            PagedColumn(
                modifier = Modifier.fillMaxSize(),
                state = list,
                contentPadding = PaddingValues(horizontal = 20.dp),
                showCutRow = tight,
            ) {
                if (!alone) {
                    item(key = "head") {
                        Column(Modifier.fillMaxWidth().onSizeChanged { headHeight = it.height }) {
                            if (note != 0) {
                                TextMMD(text = stringResource(note), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 8.dp))
                            }
                            HeadField(
                                stringResource(R.string.field_title),
                                title,
                                {
                                    title = it
                                    nameless = false
                                },
                                MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            if (nameless) TextMMD(text = stringResource(R.string.field_title_needed), style = MaterialTheme.typography.labelSmall)
                            HeadField(stringResource(R.string.field_artist), artist, { artist = it }, MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                item(key = "text") {
                    SheetBox(text, { text = it }, across, { sheetFocused = it }, Modifier.height(sheetHeight))
                }
                // A row of their own, so a page ends between them and never through the sheet.
                // A sheet wider than the box is moved a boxful at a time by these two, in one
                // step each, so reaching the end of a long line is a page turned, not a slide.
                if (wide) {
                    item(key = "across") {
                        Row(Modifier.fillMaxWidth().onSizeChanged { acrossHeight = it.height }.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HouseButton(stringResource(R.string.edit_left), { moving.launch { across.scrollTo((across.value - across.viewportSize * 3 / 4).coerceAtLeast(0)) } }, Modifier.weight(1f), enabled = across.value > 0, compact = true)
                            HouseButton(stringResource(R.string.edit_right), { moving.launch { across.scrollTo((across.value + across.viewportSize * 3 / 4).coerceAtMost(across.maxValue)) } }, Modifier.weight(1f), enabled = across.value < across.maxValue, compact = true)
                        }
                    }
                }
                if (!alone) {
                    item(key = "details") {
                        DetailsRow(
                            stringResource(R.string.edit_details),
                            set,
                            {
                                sheetFocused = false
                                details = true
                            },
                            Modifier.onSizeChanged { rowHeight = it.height },
                        )
                    }
                }
            }
        }
    }
}
