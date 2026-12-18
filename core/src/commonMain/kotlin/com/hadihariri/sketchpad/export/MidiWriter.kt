package com.hadihariri.sketchpad.export

import com.hadihariri.sketchpad.song.PatternEvent
import com.hadihariri.sketchpad.song.SongDraft
import com.hadihariri.sketchpad.song.TICKS_PER_BAR
import com.hadihariri.sketchpad.theory.Mode

/**
 * Turns a song into a Standard MIDI File, the format every music app can open (GarageBand, Logic,
 * Ableton...). MIDI holds no sound, only instructions: "press this note this hard, let go here".
 * The app opening it picks the instruments, so it sounds as good as GarageBand's guitars, not ours.
 *
 * The file has three tracks:
 *  1. Tempo, time signature, and a marker at the start of each section (Verse, Chorus...).
 *  2. Guitar: your chords played with your rhythm pattern, exactly as the app plays them.
 *  3. Bass: the root of each chord on beats 1 and 3, so there's something to lock to.
 */
object MidiWriter {
    /** Ticks per quarter note. 480 is the common choice; it divides by 2, 3, 4, 5, 6, 8... */
    const val PPQ = 480
    private const val BAR = PPQ * 4
    private const val GUITAR_CHANNEL = 0
    private const val BASS_CHANNEL = 1
    private const val STEEL_GUITAR = 25 // General MIDI program numbers, counted from 0
    private const val FINGERED_BASS = 33

    fun write(song: SongDraft): ByteArray {
        val key = song.key ?: error("A song needs a key before it can be exported")
        val chords = song.allChords()
        require(chords.isNotEmpty()) { "A song needs chords before it can be exported" }
        val songEnd = chords.size * BAR

        // --- Track 1: tempo, time signature, section markers.
        val conductor = mutableListOf<Event>()
        conductor += Event(0, meta(0x03, "Song Sketchpad".encodeToByteArray()))
        val microsPerBeat = 60_000_000 / song.tempo
        conductor += Event(0, meta(0x51, byteArrayOf((microsPerBeat shr 16).toByte(), (microsPerBeat shr 8).toByte(), microsPerBeat.toByte())))
        conductor += Event(0, meta(0x58, byteArrayOf(4, 2, 24, 8))) // 4/4: 4 beats, 2^2 = quarter notes
        conductor += Event(0, meta(0x59, byteArrayOf(key.signature.toByte(), if (key.mode == Mode.MINOR) 1 else 0)))
        var bar = 0
        song.layout.zip(song.barsPerSection()).forEach { (section, bars) ->
            conductor += Event(bar * BAR, meta(0x06, section.type.label.encodeToByteArray()))
            bar += bars
        }

        // --- Track 2: guitar. Work out every string hit first, then each note lasts until
        // that string is hit again, just like LoopRenderer does for the sound.
        data class Hit(val tick: Int, val string: Int, val midi: Int, val velocity: Int)
        val hits = mutableListOf<Hit>()
        val pattern = song.rhythm
        val tickScale = BAR / TICKS_PER_BAR
        chords.forEachIndexed { index, chord ->
            val voicing = chord.voicing
            for (event in pattern.events) {
                val start = index * BAR + event.tick * tickScale
                val velocity = (event.gain * 120).toInt().coerceIn(1, 127)
                when (event) {
                    is PatternEvent.Strum -> {
                        // A strum isn't all at once: each string is a few milliseconds after the last.
                        val strings = if (event.down) voicing.indices.toList() else listOf(4, 3, 2)
                        strings.forEachIndexed { i, s -> hits += Hit(start + i * STRUM_SPREAD, s, voicing[s], velocity) }
                    }
                    is PatternEvent.Pick -> event.strings.forEach { s -> hits += Hit(start, s, voicing[s], velocity) }
                }
            }
        }
        val guitar = mutableListOf<Event>()
        guitar += Event(0, meta(0x03, "Guitar".encodeToByteArray()))
        guitar += Event(0, byteArrayOf((0xC0 or GUITAR_CHANNEL).toByte(), STEEL_GUITAR.toByte()))
        hits.groupBy { it.string }.values.forEach { onString ->
            val sorted = onString.sortedBy { it.tick }
            sorted.forEachIndexed { i, hit ->
                val end = minOf(sorted.getOrNull(i + 1)?.tick ?: songEnd, songEnd)
                if (end > hit.tick) guitar += note(hit.tick, end, GUITAR_CHANNEL, hit.midi, hit.velocity)
            }
        }

        // --- Track 3: bass. Root on beats 1 and 3, an octave below the guitar's bass note.
        val bass = mutableListOf<Event>()
        bass += Event(0, meta(0x03, "Bass".encodeToByteArray()))
        bass += Event(0, byteArrayOf((0xC0 or BASS_CHANNEL).toByte(), FINGERED_BASS.toByte()))
        chords.forEachIndexed { index, chord ->
            val root = chord.voicing.first() - 12
            for (half in 0..1) {
                val start = index * BAR + half * BAR / 2
                bass += note(start, start + BAR / 2 - PPQ / 8, BASS_CHANNEL, root, if (half == 0) 100 else 85)
            }
        }

        return buildList {
            add(header(tracks = 3))
            add(track(conductor, songEnd))
            add(track(guitar, songEnd))
            add(track(bass, songEnd))
        }.fold(ByteArray(0)) { all, part -> all + part }
    }

    /** A file name like "song-sketchpad-a-minor-68bpm.mid". */
    fun fileName(song: SongDraft): String {
        val key = song.key?.name?.lowercase()?.replace("#", "-sharp")?.replace(" ", "-") ?: "song"
        return "song-sketchpad-$key-${song.tempo}bpm.mid"
    }

    // ---- The byte-level format ----

    /** Ticks between strings in a strum: about 10 to 20 ms at normal tempos. */
    private const val STRUM_SPREAD = 12

    /** [bytes] happens at [tick]. Note-offs sort before note-ons at the same tick, so repeated notes don't cut each other. */
    private class Event(val tick: Int, val bytes: ByteArray, val order: Int = 1)

    private fun note(start: Int, end: Int, channel: Int, midi: Int, velocity: Int) = listOf(
        Event(start, byteArrayOf((0x90 or channel).toByte(), midi.toByte(), velocity.toByte()), order = 1),
        Event(end, byteArrayOf((0x80 or channel).toByte(), midi.toByte(), 0), order = 0),
    )

    private operator fun MutableList<Event>.plusAssign(events: List<Event>) { addAll(events) }

    private fun meta(type: Int, data: ByteArray) = byteArrayOf(0xFF.toByte(), type.toByte()) + varLength(data.size) + data

    private fun header(tracks: Int) = "MThd".encodeToByteArray() +
        int32(6) + int16(1) + int16(tracks) + int16(PPQ)

    /** A track chunk: events in time order, each preceded by the gap since the previous one. */
    private fun track(events: List<Event>, end: Int): ByteArray {
        var now = 0
        var body = ByteArray(0)
        for (event in events.sortedWith(compareBy<Event>({ it.tick }, { it.order }))) {
            body += varLength(event.tick - now) + event.bytes
            now = event.tick
        }
        body += varLength(maxOf(0, end - now)) + byteArrayOf(0xFF.toByte(), 0x2F, 0) // end of track
        return "MTrk".encodeToByteArray() + int32(body.size) + body
    }

    /**
     * MIDI's variable-length numbers: 7 bits per byte, top bit set on every byte except the last.
     * Small gaps (the common case) take one byte.
     */
    internal fun varLength(value: Int): ByteArray {
        require(value >= 0)
        val out = ArrayDeque<Byte>()
        var v = value
        out.addFirst((v and 0x7F).toByte())
        v = v shr 7
        while (v > 0) {
            out.addFirst(((v and 0x7F) or 0x80).toByte())
            v = v shr 7
        }
        return out.toByteArray()
    }

    private fun int32(v: Int) = byteArrayOf((v shr 24).toByte(), (v shr 16).toByte(), (v shr 8).toByte(), v.toByte())
    private fun int16(v: Int) = byteArrayOf((v shr 8).toByte(), v.toByte())
}
