package com.example.localmusicplayer

import com.example.localmusicplayer.data.AtomicFileStore
import com.example.localmusicplayer.data.LyricsLoader
import com.example.localmusicplayer.model.PlaybackMode
import com.example.localmusicplayer.model.SortDirection
import com.example.localmusicplayer.model.SortField
import com.example.localmusicplayer.model.SortSpec
import com.example.localmusicplayer.model.formatTrackTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException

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
        assertEquals(
            "Song Name",
            formatTrackTitle(
                "Song_Name [Official Music Video]",
                "Song_Name [Official Music Video].mp3",
                "Unknown",
            ),
        )
        assertEquals(
            "Artist Track",
            formatTrackTitle("Artist_Track (Lyrics)", "Artist_Track (Lyrics).flac", "Unknown"),
        )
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
    fun lyricsLoader_appliesAndClampsOffsetTag() {
        val positiveOffset = LyricsLoader.parseLrc(
            "[offset:+500]\n[00:01.00]Earlier\n[00:00.20]AtZero",
        )
        assertEquals(0L, positiveOffset[0].timeMs)
        assertEquals("AtZero", positiveOffset[0].text)
        assertEquals(500L, positiveOffset[1].timeMs)
        assertEquals("Earlier", positiveOffset[1].text)

        val negativeOffset = LyricsLoader.parseLrc("[offset:-500]\n[00:01.00]Later")
        assertEquals(1_500L, negativeOffset.single().timeMs)

        val clampedOffset = LyricsLoader.parseLrc("[offset:+999999]\n[02:00.00]Clamped")
        assertEquals(60_000L, clampedOffset.single().timeMs)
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

    @Test
    fun lyricsLoader_preservesSectionHeadersAndSkipsMetadataTags() {
        val raw = """
            [ar:Test Artist]
            [ti:Test Song]
            [offset:+500]
            [Интро]
            Первая строка
            [Припев]
            Вторая строка
        """.trimIndent()
        val lines = LyricsLoader.parseLrc(raw)
        assertEquals(
            listOf("[Интро]", "Первая строка", "[Припев]", "Вторая строка"),
            lines.map { it.text },
        )
    }

    @Test
    fun lyricsLoader_supportsLongTrackTimestampsAndFormatting() {
        val raw = "[105:09.50]Поздняя строка"
        val lines = LyricsLoader.parseLrc(raw)
        assertEquals(1, lines.size)
        assertEquals(6_309_500L, lines[0].timeMs)
        assertEquals("105:09.50", LyricsLoader.formatTimestampMs(6_309_500L))
        assertEquals("00:05.07", LyricsLoader.formatTimestampMs(5_070L))
    }

    @Test
    fun lyricsLoader_parseForSyncPreservesOrderAndMultiTags() {
        val raw = """
            [ti:Title]
            [00:10.00]Строка 1
            [Припев]
            [00:20.00][01:00.00]Повтор
        """.trimIndent()
        val lines = LyricsLoader.parseForSync(raw)
        assertEquals(4, lines.size)
        assertEquals(10_000L, lines[0].timeMs)
        assertNull(lines[1].timeMs)
        assertEquals("[Припев]", lines[1].text)
        assertEquals(20_000L, lines[2].timeMs)
        assertEquals(60_000L, lines[3].timeMs)
    }

    @Test
    fun atomicFileStore_sha256DistinguishesSimilarIds() {
        val first = AtomicFileStore.sha256Hex("saf:a/b.mp3")
        val second = AtomicFileStore.sha256Hex("saf:a_b.mp3")
        assertEquals(64, first.length)
        assertNotEquals(first, second)
        assertTrue(first.all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test(expected = IOException::class)
    fun atomicFileStore_readBoundedUtf8RejectsOversizedStream() {
        val data = "0123456789".toByteArray(Charsets.UTF_8)
        AtomicFileStore.readBoundedUtf8(ByteArrayInputStream(data), maxBytes = 5L)
    }

    @Test
    fun atomicFileStore_writeMoveAndCorruptBackup() {
        val dir = File(System.getProperty("java.io.tmpdir"), "soclefa_test_${System.nanoTime()}")
        assertTrue(dir.mkdirs())
        try {
            val target = File(dir, "sample.json")
            AtomicFileStore.writeTextAtomic(target, """{"ok":true}""")
            assertEquals("""{"ok":true}""", target.readText(Charsets.UTF_8))

            AtomicFileStore.backupCorruptFile(target)
            val corrupt = File(dir, "sample.json.corrupt")
            assertTrue(corrupt.isFile)
            assertEquals("""{"ok":true}""", corrupt.readText(Charsets.UTF_8))

            val source = File(dir, "incoming.json")
            AtomicFileStore.writeTextAtomic(source, """{"ok":2}""")
            AtomicFileStore.moveFileAtomic(source, target)
            assertFalse(source.exists())
            assertEquals("""{"ok":2}""", target.readText(Charsets.UTF_8))
            assertTrue(dir.listFiles().orEmpty().none { it.name.endsWith(".tmp") })
        } finally {
            dir.deleteRecursively()
        }
    }
}