package com.wanderwildwood.utahon.importer

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pages made up for the tests, in the shapes the real ones have. No real song is in here. */
class SongPageTest {

    @Test fun keepsAccentedLettersAsWritten() {
        assertEquals("É é Ñ ñ", Html.decode("&Eacute; &eacute; &Ntilde; &ntilde;"))
    }

    private val sheet = "[Verse]\nC              Am\nLantern on the gatepost\n       F           G\nShows the road is \"long\" & slow\n"

    private fun found(html: String) = (Reader.fromHtml(html, "https://tabs.example.com/x") as Reader.Result.Found).song

    private fun attribute(data: JSONObject) = data.toString().replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;")

    @Test fun readsASheetKeptAsDataInAnAttribute() {
        val marked = sheet.replace("\n", "\r\n").replace("C  ", "[ch]C[/ch]  ").replace("Am\r", "[ch]Am[/ch]\r")
        val data = JSONObject().put("a", JSONObject().put("other", "Words about something else entirely, and at some length.")
            .put("page", JSONObject().put("content", marked).put("song_name", "Lantern Road").put("artist_name", "Ada Whitlock").put("capo", 3).put("tuning", "D A D G B E")))
        val song = found("<html><head><title>x</title></head><body><div class=\"app\" data-state=\"${attribute(data)}\"></div></body></html>")
        assertEquals(sheet, song.text)
        assertEquals("Lantern Road", song.title)
        assertEquals("Ada Whitlock", song.artist)
        assertEquals(3, song.capo)
        assertEquals("D A D G B E", song.tuning)
    }

    @Test fun readsASheetKeptAsDataInAScript() {
        val data = JSONObject().put("props", JSONArray().put(JSONObject().put("body", sheet)))
        for (script in listOf(
            "<script type=\"application/json\">$data</script>",
            "<script>var a = 1; window.state = $data; go();</script>",
            "<script>window.state = JSON.parse(${JSONObject.quote(data.toString())});</script>",
        )) {
            val song = found("<html><head><title>LANTERN ROAD CHORDS by Ada Whitlock @ Tabs.Example</title></head><body>$script</body></html>")
            assertEquals(sheet, song.text)
            assertEquals("Lantern Road", song.title)
            assertEquals("Ada Whitlock", song.artist)
            assertEquals("Chords", song.kind)
        }
    }

    @Test fun readsASheetLaidOutAsLines() {
        val body = sheet.trim().lines().joinToString("") { "<div>" + it.replace("&", "&amp;").replace(" ", "&nbsp;") + "</div>\n" }
        val more = "<div>[Chorus]</div><div>F&nbsp;&nbsp;C&nbsp;&nbsp;G</div><div>Home again</div>"
        val menu = ('A'..'Z').joinToString("") { "<li><a href=\"/$it\">$it</a></li>" }
        val song = found("<html><head><title>Ada Whitlock - Lantern Road (Ukulele Chords)</title></head><body><ul>$menu</ul>" +
            "<p>Some words first.</p>" + "<p>And more.</p>".repeat(20) + "$body$more" + "<p>Comments</p>".repeat(3) + "</body></html>")
        assertEquals(sheet + "[Chorus]\nF  C  G\nHome again\n", song.text)
        assertEquals("Lantern Road", song.title)
        assertEquals("Ada Whitlock", song.artist)
        assertEquals("Ukulele Chords", song.kind)
    }

    @Test fun readsChordsWrittenInsideTheWords() {
        val song = found("<html><head><title>Lantern Road</title></head><body><pre>[C]Lantern on the [Am]gatepost\n[F]Shows the road is [G]long\n</pre></body></html>")
        assertEquals("C              Am\nLantern on the gatepost\nF                 G\nShows the road is long\n", song.text)
    }

    @Test fun takesTheNameThePageGivesSearchEngines() {
        val ld = """{"@context":"http://schema.org","@type":["MusicRecording","Article"],"byArtist":{"@type":"MusicGroup","name":"Ada Whitlock"},"name":"Lantern Road"}"""
        val song = found("<html><head><title>Best chords ever</title><script type=\"application/ld+json\">$ld</script></head><body><pre>Capo: 2nd fret\nTuning: D A D G B E\n$sheet</pre></body></html>")
        assertEquals("Lantern Road", song.title)
        assertEquals("Ada Whitlock", song.artist)
        assertEquals(2, song.capo)
        assertEquals("D A D G B E", song.tuning)
    }

    @Test fun readsChordsInBoxesOverTheirWords() {
        fun box(chord: String, words: String) = "<div class=\"seg\">\n  <div class=\"chord\">$chord&nbsp;</div>\n  <div class=\"words\">$words</div>\n</div>"
        val rows = listOf(box("", "[Verse]"), box("C", "Lantern on the ") + box("Am", "gatepost"), box("", "Shows ") + box("F", "the road is ") + box("G/B", "long"))
        val song = found("<html><head><title>Lantern Road</title></head><body><p>A B C</p>" + rows.joinToString("\n") { "<div class=\"row\">$it</div>" } + "</body></html>")
        assertEquals("[Verse]\nC              Am\nLantern on the gatepost\n      F           G/B\nShows the road is long\n", song.text)
    }

    @Test fun keepsChordsOverTheirWordsWhenEachLineIsABox() {
        val lines = "<div>\u200B  <b>F</b>       <b>Dm</b>\n\u200BLantern on the gate\n</div><div>\u200B      <b>C</b>    <b>F</b>\n\u200BShows the road is long\n</div>"
        val pushed = "x.push([1," + JSONObject.quote("1:[\"A\",\"B\"]\nA  B  C  D\n2:{\"a\":\"b\",\"c\":[\"d\"]}\nA  B  C  D\nE  F  G  A\nA  B  C  D\nE  F  G  A\n") + "])"
        val song = found("<html><head><title>Lantern Road Guitar Tab, Ada Whitlock</title><script>$pushed</script></head><body><pre>$lines</pre></body></html>")
        assertEquals("  F       Dm\nLantern on the gate\n      C    F\nShows the road is long\n", song.text)
        assertEquals("Lantern Road", song.title)
        assertEquals("Ada Whitlock", song.artist)
    }

    @Test fun readsGermanNoteNames() {
        val song = found("<html><head><title>Laternenweg</title></head><body><pre>E       H7    Hm\nDie Laterne steht am Tor\nA    B     E\nHeute scheint sie uns den Weg\nH|--0--2--3--|\n</pre></body></html>")
        assertEquals("E       B7    Bm\nDie Laterne steht am Tor\nA    Bb    E\nHeute scheint sie uns den Weg\nB|--0--2--3--|\n", song.text)
        assertEquals("A    B     E\nThe road is long\nB    E\nThe road is dark\n", found("<html><head><title>Road</title></head><body><pre>A    B     E\nThe road is long\nB    E\nThe road is dark\n</pre></body></html>").text)
    }

    @Test fun aPageOfLettersIsNotASong() {
        val menu = ('A'..'G').joinToString("") { "<li><a href=\"/$it\">$it</a></li>" }
        val data = JSONObject().put("letters", "A\nB\nsome words that go on\nfor a while")
        val r = Reader.fromHtml("<html><head><title>Artists</title></head><body><ul>$menu</ul><script>x = $data</script><p>A few words</p></body></html>", "https://example.com")
        assertEquals(Reader.Result.NoSong("Artists"), r)
    }

    @Test fun brokenDataIsPassedOver() {
        val r = Reader.fromHtml("<html><head><title>Odd</title></head><body><script>x = {\"a\": [1, 2</script><script>y = ${"[".repeat(20000)}</script></body></html>", "https://example.com")
        assertEquals(Reader.Result.NoSong("Odd"), r)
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

    @Test fun aTitleThatNamesOnlyTheSongLeavesTheSiteOut() {
        val sheet = "[Verse]\nG        C       G\nLanterns on the water\nEm       D       G\nCarry me along\nG        C       G\nEvery window burning\nEm       D       G\nAll the evening long"
        val song = SongPage.find("<html><head><title>Lantern Road (Home Again) | Song Pages</title></head><body><pre>$sheet</pre></body></html>", "https://example.com/a")
        assertEquals("Lantern Road (Home Again)", song?.title)
    }
}
