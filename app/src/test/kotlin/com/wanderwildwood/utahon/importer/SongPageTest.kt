package com.wanderwildwood.utahon.importer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pages made up for the tests, in the shapes the real ones have. No real song is in here. */
class SongPageTest {

    @Test fun keepsAccentedLettersAsWritten() {
        assertEquals("É é Ñ ñ", Html.decode("&Eacute; &eacute; &Ntilde; &ntilde;"))
    }

    @Test fun aSheetKeptOnlyAsPageDataIsNotRead() {
        // A page that keeps its sheet only in a block of script data, not as text on the page,
        // is no song for this app: the form opens with its title for the sheet to be pasted.
        val html = "<html><head><title>Lantern Road</title></head><body>" +
            "<div class=\"js-store\" data-content=\"{&quot;store&quot;:{}}\"></div></body></html>"
        assertEquals(Reader.Result.NoSong("Lantern Road"), Reader.fromHtml(html, "https://tabs.example.com/x"))
    }

    @Test fun readsASheetSetAsPreformattedText() {
        val html = "<html><head><title>Lantern Road</title></head><body><pre>short</pre>" +
            "<pre>C              Am\nLantern on the gatepost\n<b>F</b>           G<br>Shows the road is long &amp; slow\n</pre></body></html>"
        val found = Reader.fromHtml(html, "https://example.com/lantern") as Reader.Result.Found
        assertEquals("Lantern Road", found.song.title)
        assertEquals("https://example.com/lantern", found.song.url)
        assertEquals("C              Am\nLantern on the gatepost\nF           G\nShows the road is long & slow\n", found.song.text)
    }

    @Test fun aPageWithNeitherGivesItsTitle() {
        val r = Reader.fromHtml("<html><head><title>About us</title></head><body><p>Hello</p></body></html>", "https://example.com")
        assertEquals(Reader.Result.NoSong("About us"), r)
    }

    @Test fun aBotCheckIsARefusal() {
        val r = Reader.fromHtml("<html><head><title>Just a moment...</title></head><body></body></html>", "https://example.com")
        assertEquals(Reader.Result.Failed(403), r)
    }

    @Test fun tellsALinkFromASheet() {
        assertTrue(Reader.isLinkShare("Lantern Road chords https://tabs.example.com/tab/1"))
        assertTrue(!Reader.isLinkShare("C  Am\nLantern on the gatepost\nF  G\nShows the road\nfrom https://example.com"))
        assertEquals("https://example.com/a", Reader.addressIn("see https://example.com/a."))
    }
}
