package com.wanderwildwood.utahon.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.utahon.R

/** Tuner's page, where it can be downloaded. */
private const val TUNER_PAGE = "https://wanderthe.dev/#onsa"

/**
 * The fork on a song's bar, pressed on a phone without Tuner: say what Tuner is, and offer its
 * page, rather than hide the button and leave the reader not knowing it exists.
 */
@Composable
fun GetTunerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    EInkDialog(onDismiss = onDismiss) {
        TextMMD(text = stringResource(R.string.get_tuner_title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        TextMMD(text = stringResource(R.string.get_tuner_text), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        HouseButton(stringResource(R.string.get_tuner), {
            openLink(context, TUNER_PAGE, context.getString(R.string.about_no_browser_address, TUNER_PAGE.substring("https://".length)))
            onDismiss()
        }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        HouseButton(stringResource(R.string.about_close), onDismiss, Modifier.fillMaxWidth())
    }
}
