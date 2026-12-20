package com.hadihariri.pickandpen.audio

import com.hadihariri.pickandpen.settings.FillMode
import com.hadihariri.pickandpen.song.PatternEvent
import com.hadihariri.pickandpen.song.RhythmPattern
import com.hadihariri.pickandpen.song.RhythmPatterns
import com.hadihariri.pickandpen.song.TICKS_PER_BAR
import com.hadihariri.pickandpen.theory.Chord
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

/**
 * Turns a list of chords (one per bar) and a rhythm pattern into one seamless loop of audio.
 *
 * We render the whole thing up front, then the player repeats it. No timers, no drift:
 * the timing is baked into the samples.
 *
 * The one bit of guitar realism that matters most: a string can only ring one note at a time.
 * When a string is played again, its previous note stops (with a tiny fade so it doesn't click).
 * Without that, every strum would pile on top of the last and turn to mush.
 *
 * The next most important thing is that nobody plays like a machine. Each strum lands a few
 * milliseconds early or late, a little louder or softer, and a hard strum sweeps the strings faster
 * than a gentle one. Soft notes are also darker: a guitar string hit gently has fewer high harmonics.
 * We fake all of that with small random changes (from a fixed seed, so the same song always sounds the same).
 */
object LoopRenderer {

    const val BEATS_PER_BAR = 4
    private const val STRINGS = 5 // our chord voicings have five notes

    /** How long one bar lasts at [tempo] beats per minute. */
    fun barMillis(tempo: Int): Long = 60_000L * BEATS_PER_BAR / tempo

    /** One note on one string: when it starts (in samples), what it is, and how loud. */
    private data class Hit(val start: Int, val midi: Int, val gain: Float)

    fun render(
        instrument: ChordInstrument,
        chords: List<Chord>,
        tempo: Int,
        pattern: RhythmPattern = RhythmPatterns.RING,
        /** Where the backing drops out to leave room for a fill, or null to play every beat. */
        gap: FillMode? = null,
    ): ShortArray {
        val rate = instrument.sampleRate
        val barSamples = (rate * barMillis(tempo) / 1000).toInt()
        val total = barSamples * chords.size
        if (total == 0) return ShortArray(0)
        val samplesPerTick = barSamples / TICKS_PER_BAR.toDouble()
        val random = Random(chords.hashCode() * 31 + pattern.id.hashCode())
        val jitter = rate * 6 / 1000 // up to 6 ms early or late

        // 1. Work out every note on every string.
        val strings = List(STRINGS) { mutableListOf<Hit>() }
        chords.forEachIndexed { bar, chord ->
            val voicing = chord.voicing
            // Where this bar goes quiet, if it does: every string is damped there, and nothing plays after it.
            val quietFrom = when {
                gap == FillMode.BEAT_FOUR -> TICKS_PER_BAR * 3 / BEATS_PER_BAR
                gap == FillMode.FOURTH_BAR && bar % 4 == 3 -> 0
                else -> null
            }
            if (quietFrom != null) {
                val at = bar * barSamples + (quietFrom * samplesPerTick).toInt()
                strings.forEach { it += Hit(at, voicing[0], 0f) }
            }
            for (event in pattern.events) {
                if (quietFrom != null && event.tick >= quietFrom) continue
                val at = (bar * barSamples + (event.tick * samplesPerTick).toInt() + random.nextInt(-jitter, jitter + 1))
                    .coerceAtLeast(0)
                val gain = event.gain * (0.9f + random.nextFloat() * 0.2f)
                when (event) {
                    is PatternEvent.Strum -> {
                        // Harder strums sweep faster: about 9 ms a string when loud, 16 ms when soft.
                        val gap = rate * (16 - (gain * 8).toInt()) / 1000
                        // Down: every string, bass first, bass a bit stronger. Up: the top three, top first and strongest.
                        val order = if (event.down) (0 until STRINGS).toList() else listOf(4, 3, 2)
                        order.forEachIndexed { i, s ->
                            val accent = if (event.down) 1f - i * 0.05f else 1f - i * 0.12f
                            strings[s] += Hit(at + i * gap, voicing[s], gain * accent)
                        }
                    }
                    is PatternEvent.Pick -> event.strings.forEach { s -> strings[s] += Hit(at, voicing[s], gain) }
                }
            }
        }

        // 2. Play each string's notes, each one ringing until the string's next note.
        val mix = FloatArray(total)
        val fade = rate / 40 // 25 ms
        val cache = HashMap<Pair<Int, Int>, FloatArray>()
        for (hits in strings) {
            hits.sortBy { it.start }
            hits.forEachIndexed { i, hit ->
                // Softer hits get a darker version of the note. Gains are rounded to tenths so we only
                // make a handful of versions of each note.
                if (hit.gain == 0f) return@forEachIndexed // a damped string: it only stops the note before
                val level = (hit.gain * 10).toInt().coerceIn(1, 10)
                val sound = cache.getOrPut(hit.midi to level) { instrument.note(hit.midi).darkened(level / 10f) }
                // The next note on this string; after the last one, wrap round to the first (it's a loop).
                val next = hits.getOrNull(i + 1)?.start ?: (hits.first().start + total)
                val length = min(sound.size, next - hit.start + fade)
                for (j in 0 until length) {
                    val fadeOut = (length - j).coerceAtMost(fade) / fade.toFloat()
                    val at = (hit.start + j).mod(total) // wrap the tail round to the start of the loop
                    mix[at] += sound[j] * hit.gain * if (length < sound.size) fadeOut else 1f
                }
            }
        }

        // 3. A little room sound. It's a loop, so the reverb tail wraps round to the start too.
        val wet = Reverb(rate).process(mix, wet = 0.22f, loop = true)

        // 4. Scale so the loudest moment sits just below full volume.
        val peak = wet.maxOf { abs(it) }.coerceAtLeast(1e-6f)
        val gain = 0.85f * Short.MAX_VALUE / peak
        return ShortArray(total) { (wet[it] * gain).toInt().toShort() }
    }

    /**
     * A one-pole low-pass filter: each sample moves only part of the way towards the input,
     * which smooths off the highest frequencies. [level] 1 leaves the note alone; lower is darker.
     */
    private fun FloatArray.darkened(level: Float): FloatArray {
        if (level >= 1f) return this
        val a = 0.25f + 0.75f * level
        var y = 0f
        return FloatArray(size) { i -> y += a * (this[i] - y); y }
    }
}
