package com.wanderwildwood.utahon

import kotlinx.coroutines.MainScope
import com.wanderwildwood.utahon.importer.Batch
import com.wanderwildwood.utahon.ui.DarkSelection
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalCursorBlinkEnabled
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.IntentCompat
import com.mudita.mmd.ThemeMMD
import com.wanderwildwood.utahon.importer.Reader
import com.wanderwildwood.utahon.sync.Cloud
import com.wanderwildwood.utahon.sync.HomeAccount
import com.wanderwildwood.utahon.ui.Hands
import com.wanderwildwood.utahon.ui.Incoming
import com.wanderwildwood.utahon.ui.SongbookApp
import com.wanderwildwood.utahon.ui.houseTypography
import com.wanderwildwood.utahon.ui.monochrome
import com.wanderwildwood.utahon.ui.ArmedScope

class MainActivity : ComponentActivity() {

    /** What the latest intent brought, until the app has taken it. */
    private val incoming = mutableStateOf<Incoming?>(null)

    private val turner = TurnWithPhone(this)

    private var stopFollowingHome: () -> Unit = {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Only an open song turns with the phone; it says when it opens and closes.
        if (!keeping) {
            keeping = true
            KeepRunning.whileBusy(this, MainScope(), Batch.busy)
        }
        turner.set(false)
        Hands.turning = { on -> turner.set(on) }
        if (savedInstanceState == null) incoming.value = incomingFrom(intent)
        setContent {
            // A steady cursor: a blinking one is a repaint twice a second on an e-ink panel
            // for as long as a field has focus.
            CompositionLocalProvider(LocalCursorBlinkEnabled provides false) {
                ThemeMMD(colorScheme = monochrome, typography = houseTypography) { DarkSelection {
                    ArmedScope { com.wanderwildwood.utahon.ui.NoticeFrame { SongbookApp(incoming.value, onTaken = { incoming.value = null }) } }
                } }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Nothing happens here unless the reader has signed in to a Nextcloud.
        val cloud = Cloud.get(this)
        cloud.onOpen()
        // An account taken from Home is asked after again whenever Home says it changed.
        stopFollowingHome = HomeAccount.observe(this) { cloud.followHome() }
    }

    override fun onResume() {
        super.onResume()
        turner.resume()
        Cloud.get(this).followHome()
    }

    override fun onStop() {
        if (!isChangingConfigurations) Cloud.get(this).onLeave()
        stopFollowingHome()
        stopFollowingHome = {}
        super.onStop()
    }

    override fun onPause() {
        turner.pause()
        super.onPause()
    }

    override fun onDestroy() {
        Hands.turning = null
        super.onDestroy()
    }

    /**
     * A page-turn pedal is a keyboard with two keys: most send Page Down and Page Up, some the
     * arrows or the space bar. While a song is open those move the sheet; anywhere else, and in
     * any dialog (a window of its own), the keys do what they always do.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val forward = when (event.keyCode) {
            KeyEvent.KEYCODE_PAGE_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_SPACE -> true
            KeyEvent.KEYCODE_PAGE_UP, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_LEFT -> false
            else -> null
        }
        val turn = Hands.onTurn
        if (forward != null && turn != null) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) turn(forward)
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingFrom(intent)?.let { incoming.value = it }
    }

    /**
     * A page shared from the browser (its address, perhaps with its title), a sheet's words shared
     * from anywhere else, or a text file (a ChordPro sheet) shared from another app.
     */
    private fun incomingFrom(intent: Intent?): Incoming? {
        intent ?: return null
        return when (intent.action) {
            Intent.ACTION_SEND -> {
                // Only a file another app hands over (content:), never a path into this app's own storage.
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let {
                    return if (it.scheme == "content") Incoming.File(it) else null
                }
                val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return null
                // Several links are a list to read through, which the app takes as text and sorts out.
                Reader.addressIn(text)?.takeIf { Reader.isLinkShare(text) && !Reader.isLinkList(text) }?.let { Incoming.Link(it) }
                    ?: Incoming.Text(intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty(), text)
            }
            Intent.ACTION_VIEW -> intent.data?.let { uri ->
                when (uri.scheme) {
                    "http", "https" -> Incoming.Link(uri.toString())
                    "content" -> Incoming.File(uri)
                    else -> null
                }
            }
            else -> null
        }
    }

    private companion object {
        /** Once for the life of the app, however often its window is made. */
        var keeping = false
    }
}
