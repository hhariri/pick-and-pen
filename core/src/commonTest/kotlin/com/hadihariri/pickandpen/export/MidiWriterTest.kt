package com.hadihariri.pickandpen.export

import com.hadihariri.pickandpen.song.ChorusSuggestions
import com.hadihariri.pickandpen.song.Feel
import com.hadihariri.pickandpen.song.PlayStyle
import com.hadihariri.pickandpen.song.RhythmPatterns
import com.hadihariri.pickandpen.song.Section
import com.hadihariri.pickandpen.song.SongDraft
import com.hadihariri.pickandpen.song.StarterProgressions
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MidiWriterTest {
    private fun song(style: PlayStyle = PlayStyle.STRUM): SongDraft {
        val feel = Feel.SAD
        val verse = StarterProgressions.forFeel(feel).first()
        val pattern = RhythmPatterns.forStyle(style).first()
        return SongDraft.legacy(feel = feel, key = feel.key, tempo = 100, progression = verse,
            chorus = ChorusSuggestions.forVerse(verse, feel).first(),
            layout = SongDraft.DEFAULT_LAYOUT.mapIndexed { i, t -> Section(i, t) }, style = style, rhythmId = pattern.id)
    }

    @Test
    fun `variable length numbers`() {
        assertContentEquals(byteArrayOf(0), MidiWriter.varLength(0))
        assertContentEquals(byteArrayOf(0x7F), MidiWriter.varLength(127))
        assertContentEquals(byteArrayOf(0x81.toByte(), 0x00), MidiWriter.varLength(128))
        assertContentEquals(byteArrayOf(0xFF.toByte(), 0x7F), MidiWriter.varLength(0x3FFF))
    }

    /** Reads the file back the way a music app would, so we check the real bytes rather than our own notes. */
    private class Parsed(val tracks: Int, val division: Int, val noteOns: List<Int>, val noteOffs: List<Int>, val tempo: Int, val markers: List<String>)

    private fun parse(bytes: ByteArray): Parsed {
        var pos = 0
        fun u8() = bytes[pos++].toInt() and 0xFF
        fun u16() = (u8() shl 8) or u8()
        fun u32() = (u16() shl 16) or u16()
        fun vlq(): Int { var v = 0; while (true) { val b = u8(); v = (v shl 7) or (b and 0x7F); if (b < 0x80) return v } }
        fun tag() = bytes.copyOfRange(pos, pos + 4).decodeToString().also { pos += 4 }
        assertEquals("MThd", tag()); assertEquals(6, u32()); assertEquals(1, u16())
        val tracks = u16(); val division = u16()
        val ons = mutableListOf<Int>(); val offs = mutableListOf<Int>(); val markers = mutableListOf<String>()
        var tempo = 0
        repeat(tracks) { track ->
            assertEquals("MTrk", tag())
            val length = u32()
            val end = pos + length
            while (pos < end) {
                vlq()
                val status = u8()
                when {
                    status == 0xFF -> {
                        val type = u8(); val len = vlq(); val data = bytes.copyOfRange(pos, pos + len); pos += len
                        if (type == 0x51) tempo = ((data[0].toInt() and 0xFF) shl 16) or ((data[1].toInt() and 0xFF) shl 8) or (data[2].toInt() and 0xFF)
                        if (type == 0x06) markers += data.decodeToString()
                    }
                    status and 0xF0 == 0x90 -> { ons += track; pos += 2 }
                    status and 0xF0 == 0x80 -> { offs += track; pos += 2 }
                    status and 0xF0 == 0xC0 -> pos += 1
                    else -> error("Unexpected status $status")
                }
            }
        }
        assertEquals(bytes.size, pos)
        return Parsed(tracks, division, ons, offs, tempo, markers)
    }

    @Test
    fun `a song becomes a valid three-track file`() {
        val song = song()
        val file = parse(MidiWriter.write(song))
        assertEquals(3, file.tracks)
        assertEquals(MidiWriter.PPQ, file.division)
        assertEquals(600_000, file.tempo) // 100 bpm = 0.6 seconds a beat
        assertEquals(listOf("Verse", "Chorus", "Verse", "Chorus"), file.markers)
        assertEquals(file.noteOns.size, file.noteOffs.size)
        val bars = song.allChords().size
        assertEquals(bars * 2, file.noteOns.count { it == 2 }) // bass: two notes a bar
        assertEquals(bars * 4 * 5, file.noteOns.count { it == 1 }) // "all downs": four 5-string strums a bar
    }

    @Test
    fun `fingerpicking exports too and names make sense`() {
        val file = parse(MidiWriter.write(song(PlayStyle.FINGERPICK)))
        assertTrue(file.noteOns.count { it == 1 } > 0)
        assertEquals("pick-and-pen-a-minor-100bpm.mid", MidiWriter.fileName(song()))
    }
}
