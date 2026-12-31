package com.wanderwildwood.utahon.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.utahon.R
import androidx.compose.ui.res.stringResource

/** The least height of the row under the sheet. */
internal val ROW_MIN = 56.dp

/** The title or who it is by: a line to type on with a dotted rule under it, named while empty. */
@Composable
fun HeadField(label: String, value: String, onValue: (String) -> Unit, style: TextStyle) {
    val ink = MaterialTheme.colorScheme.onSurface
    Column(Modifier.fillMaxWidth()) {
        BasicTextField(
            value = value,
            onValueChange = onValue,
            singleLine = true,
            textStyle = style.copy(color = ink),
            cursorBrush = SolidColor(ink),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth().semantics { stateDescription = label }.textActions(),
            decorationBox = { field ->
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 8.dp), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) TextMMD(text = label, style = style)
                    field()
                }
            },
        )
        DottedRule(start = 0.dp)
    }
}

/**
 * The sheet: one bordered box as tall as it is given. Its lines run past the side rather than
 * wrap, [across] saying how far it has been moved.
 */
@Composable
fun SheetBox(value: String, onValue: (String) -> Unit, across: ScrollState, onFocus: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    val style = MaterialTheme.typography.bodySmall
    val label = stringResource(R.string.field_text)
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .border(1.5.dp, ink, RoundedCornerShape(8.dp))
            .padding(10.dp),
    ) {
        val room = maxWidth
        val tall = maxHeight
        // Kept outside the sideways scroll, so it wraps to the box.
        if (value.isEmpty()) {
            Column(Modifier.fillMaxSize()) {
                TextMMD(text = label, style = style)
                TextMMD(text = stringResource(R.string.field_text_note), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 8.dp))
            }
        }
        Box(Modifier.horizontalScroll(across)) {
            BasicTextField(
                value = value,
                onValueChange = onValue,
                textStyle = style.copy(fontFamily = FontFamily.Monospace, color = ink),
                cursorBrush = SolidColor(ink),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
                modifier = Modifier
                    .widthIn(min = room)
                    .width(IntrinsicSize.Max)
                    .height(tall)
                    .onFocusChanged { onFocus(it.isFocused) }
                    .semantics { stateDescription = label }
                    .textActions(),
            )
        }
    }
}

/** The row under the sheet that opens the rest: its name, what is set, and a mark that it opens. */
@Composable
fun DetailsRow(title: String, set: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = ROW_MIN)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            TextMMD(text = title, style = MaterialTheme.typography.bodyMedium)
            if (set.isNotEmpty()) TextMMD(text = set, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        TextMMD(text = "›", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 12.dp).clearAndSetSemantics { })
    }
}
