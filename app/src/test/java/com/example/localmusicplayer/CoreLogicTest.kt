package com.example.localmusicplayer

import com.example.localmusicplayer.data.LyricsLoader
import com.example.localmusicplayer.model.PlaybackMode
import com.example.localmusicplayer.model.SortDirection
import com.example.localmusicplayer.model.SortField
import com.example.localmusicplayer.model.SortSpec
import com.example.localmusicplayer.model.formatTrackTitle
import org.junit.Assert.assertEquals
import org.junit.Test

class CoreLogicTest {

    @Test
    fun formatTrackTitle_cleansFilenameArtifacts() {
        assertEquals("Hand of Midas", formatTrackTitle("Hand_of_Midas.mp3", "Hand_of_Midas.mp3", "fb"))
        assertEquals("Hand of Midas", formatTrackTitle("Hand_of_Midas.mp3.", "Hand_of_Midas.mp3.", "fb"))
        assertEquals("Группа крови", formatTrackTitle("Группа крови", "01_gruppa.mp3", "fb"))
        assertEquals("fb", formatTrackTitle("<unknown>", ".mp3", "fb"))
    }

    @Test
    fun formatTrackTitle_handlesCommonTagsAndFallback() {
        assertEquals("Song Name", formatTrackTitle("Song_Name [Official Music Video]", "Song_Name [Official Music Video].mp3", "Unknown"))
        assertEquals("Artist Track", formatTrackTitle("Artist_Track (Lyrics)", "Artist_Track (Lyrics).flac", "Unknown"))
        assertEquals("Unknown", formatTrackTitle(" ", "", "Unknown"))
        assertEquals("Unknown", formatTrackTitle("<unknown>", "<unknown>.mp3", "Unknown"))
    }

    @Test
    fun playbackMode_cyclesInSpecOrder() {
        assertEquals(PlaybackMode.REPEAT_ONE, PlaybackMode.REPEAT_QUEUE.next())
        assertEquals(PlaybackMode.SHUFFLE_ONCE, PlaybackMode.REPEAT_ONE.next())
        assertEquals(PlaybackMode.QUEUE_ONCE, PlaybackMode.SHUFFLE_ONCE.next())
        assertEquals(PlaybackMode.REPEAT_QUEUE, PlaybackMode.QUEUE_ONCE.next())
    }

    @Test
    fun sortSpec_selectsDefaultsTogglesAndResets() {
        val byDur = SortSpec().toggleOrSelect(SortField.DURATION)
        assertEquals(SortField.DURATION, byDur.field)
        assertEquals(SortDirection.DESC, byDur.direction)

        val byDurAsc = byDur.toggleOrSelect(SortField.DURATION)
        assertEquals(SortDirection.ASC, byDurAsc.direction)

        val reset = byDurAsc.toggleOrSelect(SortField.NONE)
        assertEquals(SortField.NONE, reset.field)
    }

    @Test
    fun lyricsLoader_parsesSyncedAndMultiTagLines() {
        val raw = """
            [00:10.50]Первая строка
            [00:20.00][01:05.00]Припев
        """.trimIndent()
        val lines = LyricsLoader.parseLrc(raw)
        assertEquals(3, lines.size)
        assertEquals(10_500L, lines[0].timeMs)
        assertEquals(20_000L, lines[1].timeMs)
        assertEquals(65_000L, lines[2].timeMs)
        assertEquals(1, LyricsLoader.activeLineIndex(lines, 25_000L))
        assertEquals(2, LyricsLoader.activeLineIndex(lines, 70_000L))
    }

    @Test
    fun lyricsLoader_parsesPlainTextAndBom() {
        val plain = LyricsLoader.parseLrc("Первая строка\nВторая строка")
        assertEquals(2, plain.size)
        assertEquals("Первая строка", plain[0].text)
        assertEquals("Вторая строка", plain[1].text)
        assertEquals(-1, LyricsLoader.activeLineIndex(plain, 30_000L))

        val bomLines = LyricsLoader.parseLrc("\uFEFF[00:01.000]Начало")
        assertEquals(1, bomLines.size)
        assertEquals(1_000L, bomLines[0].timeMs)
        assertEquals("Начало", bomLines[0].text)
    }
}
