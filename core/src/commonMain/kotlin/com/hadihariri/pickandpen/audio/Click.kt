package com.hadihariri.pickandpen.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * A metronome tick: about 25 ms long, loud at once and gone quickly, so the moment you hear it is
 * the moment of the beat. A guitar note has a soft start and rings on, which blurs where the beat is.
 *
 * It's a short burst of a high tone with a touch of noise at the very start for the "tick".
 * The accented one (the 1 of a bar) is higher, so the start of each bar stands out.
 * Both are made once and reused, so playing one costs nothing.
 */
object Click {
    const val SAMPLE_RATE = 44_100

    val normal: ShortArray = make(frequency = 1_600.0, volume = 0.7)
    val accent: ShortArray = make(frequency = 2_400.0, volume = 0.85)

    private fun make(frequency: Double, volume: Double): ShortArray {
        val length = SAMPLE_RATE * 25 / 1000
        val noise = Random(7)
        return ShortArray(length) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val body = sin(2 * PI * frequency * t) * exp(-t / 0.006)
            val tick = (noise.nextDouble() * 2 - 1) * exp(-t / 0.0008) * 0.5
            // The last 3 ms fade to silence so the end doesn't pop.
            val tail = ((length - i).toDouble() / (SAMPLE_RATE * 0.003)).coerceAtMost(1.0)
            ((body + tick) * volume * tail * Short.MAX_VALUE).coerceIn(-32767.0, 32767.0).toInt().toShort()
        }
    }
}
