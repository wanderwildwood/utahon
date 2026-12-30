package com.wanderwildwood.utahon.ui

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.util.Log
import com.wanderwildwood.utahon.data.Song
import com.wanderwildwood.utahon.music.Chord
import com.wanderwildwood.utahon.music.Face
import com.wanderwildwood.utahon.music.Ink
import com.wanderwildwood.utahon.music.Paper
import com.wanderwildwood.utahon.music.PrintedSong
import com.wanderwildwood.utahon.music.Sheet
import com.wanderwildwood.utahon.music.SheetLine
import java.io.FileOutputStream

private const val TAG = "Utahon"

/** Whether this device prints at all; the Print row is left out where it does not. */
internal fun canPrint(context: Context): Boolean =
    runCatching { context.packageManager.hasSystemFeature(PackageManager.FEATURE_PRINTING) }.getOrDefault(false)

/**
 * Opens Android's print screen for a song, in the key it is shown in. The print screen also
 * saves it as a PDF. False when printing could not start.
 */
internal fun printSong(context: Context, song: Song, title: String, lines: List<SheetLine>): Boolean = try {
    val key = Chord.parse(song.key)?.transposed(song.transpose, Sheet.flats(lines, song.transpose))?.name
    val under = listOf(song.artist, Words.about(context, song.copy(kind = "", key = key ?: song.key.takeIf { song.transpose == 0 }.orEmpty())))
    val printing = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    printing.print(title, SongPrint(fileName(title) + ".pdf") { paper ->
        PrintedSong(paper) { text, face -> paint(face).measureText(text) }.pages(title, under, lines, song.transpose)
    }, null)
    true
} catch (e: RuntimeException) {
    Log.e(TAG, "print failed: ${e.javaClass.simpleName}")
    false
}

private val PAINTS = Face.entries.associateWith { face ->
    Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply {
        color = Color.BLACK
        textSize = face.size
        typeface = when (face) {
            Face.TITLE, Face.CHORD, Face.PART -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            Face.TAB -> Typeface.MONOSPACE
            else -> Typeface.SANS_SERIF
        }
    }
}

private fun paint(face: Face): Paint = PAINTS.getValue(face)

/** Lays the song out anew for whatever paper is asked for, and gives the print screen the PDF. */
private class SongPrint(private val name: String, private val layout: (Paper) -> List<List<Ink>>) : PrintDocumentAdapter() {
    private var paper = Paper(0f, 0f, 0f)
    private var pages: List<List<Ink>> = emptyList()

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?,
    ) {
        if (cancellationSignal?.isCanceled == true) return callback.onLayoutCancelled()
        try {
            // Sizes come in thousandths of an inch; a PDF is measured in points, 72 to the inch.
            val size = newAttributes.mediaSize ?: PrintAttributes.MediaSize.ISO_A4
            val edge = newAttributes.minMargins?.let { maxOf(it.leftMils, it.topMils, it.rightMils, it.bottomMils) } ?: 0
            val asked = Paper(size.widthMils * 0.072f, size.heightMils * 0.072f, maxOf(edge * 0.072f, MARGIN))
            val changed = asked != paper
            if (changed) {
                pages = layout(asked)
                paper = asked
            }
            callback.onLayoutFinished(
                PrintDocumentInfo.Builder(name).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(pages.size).build(),
                changed,
            )
        } catch (e: RuntimeException) {
            Log.e(TAG, "print layout failed: ${e.javaClass.simpleName}")
            callback.onLayoutFailed(null)
        }
    }

    override fun onWrite(
        ranges: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback,
    ) {
        val sheet = paper
        val written = pages
        Thread {
            val pdf = PdfDocument()
            try {
                written.forEachIndexed { i, inks ->
                    val page = pdf.startPage(PdfDocument.PageInfo.Builder(sheet.width.toInt(), sheet.height.toInt(), i + 1).create())
                    inks.forEach { page.canvas.drawText(it.text, it.x, it.y, paint(it.face)) }
                    pdf.finishPage(page)
                }
                FileOutputStream(destination.fileDescriptor).use { pdf.writeTo(it) }
                if (cancellationSignal?.isCanceled == true) callback.onWriteCancelled()
                else callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                Log.e(TAG, "print write failed: ${e.javaClass.simpleName}")
                callback.onWriteFailed(null)
            } finally {
                pdf.close()
            }
        }.start()
    }

    private companion object {
        /** Three fifths of an inch. */
        const val MARGIN = 43f
    }
}
