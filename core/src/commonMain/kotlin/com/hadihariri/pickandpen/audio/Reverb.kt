package com.hadihariri.pickandpen.audio

/**
 * A small-room reverb, so the guitar sounds like it's in a room rather than inside your ear.
 *
 * It's the classic "Freeverb" recipe, cut down: four comb filters (echoes that repeat and fade,
 * each with a slightly different delay so they don't line up) feeding two all-pass filters
 * (which smear the echoes into a smooth tail). A touch of damping makes the echoes darker
 * than the dry sound, as real rooms do.
 */
class Reverb(sampleRate: Int, private val feedback: Float = 0.80f, private val damping: Float = 0.3f) {
    private val scale = sampleRate / 44_100f
    private val combDelays = listOf(1116, 1188, 1277, 1356).map { (it * scale).toInt() }
    private val allPassDelays = listOf(556, 441).map { (it * scale).toInt() }

    /**
     * Returns [input] with [wet] parts reverb mixed in. When [loop] is true the input is a loop,
     * so the tail from the end should spill over into the start: we run it twice and keep the second pass.
     */
    fun process(input: FloatArray, wet: Float = 0.2f, loop: Boolean = false): FloatArray {
        val passes = if (loop) 2 else 1
        val combs = combDelays.map { FloatArray(it) }
        val combPos = IntArray(combs.size)
        val combLow = FloatArray(combs.size)
        val allPasses = allPassDelays.map { FloatArray(it) }
        val allPassPos = IntArray(allPasses.size)
        val out = FloatArray(input.size)

        repeat(passes) { pass ->
            for (i in input.indices) {
                val x = input[i]
                var y = 0f
                for (c in combs.indices) {
                    val buffer = combs[c]
                    val delayed = buffer[combPos[c]]
                    combLow[c] = delayed * (1 - damping) + combLow[c] * damping
                    buffer[combPos[c]] = x + combLow[c] * feedback
                    combPos[c] = (combPos[c] + 1) % buffer.size
                    y += delayed
                }
                y *= 0.25f
                for (a in allPasses.indices) {
                    val buffer = allPasses[a]
                    val delayed = buffer[allPassPos[a]]
                    buffer[allPassPos[a]] = y + delayed * 0.5f
                    allPassPos[a] = (allPassPos[a] + 1) % buffer.size
                    y = delayed - y
                }
                if (pass == passes - 1) out[i] = x + y * wet
            }
        }
        return out
    }
}
