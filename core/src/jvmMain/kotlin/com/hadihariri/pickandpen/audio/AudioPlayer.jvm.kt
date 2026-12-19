package com.hadihariri.pickandpen.audio

import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip

actual fun createAudioPlayer(): AudioPlayer = DesktopAudioPlayer()

/** Desktop version, using Java's built-in sound API. A Clip is the desktop cousin of a static AudioTrack. */
private class DesktopAudioPlayer : AudioPlayer {
    private var clip: Clip? = null

    override fun play(samples: ShortArray, sampleRate: Int) = start(samples, sampleRate, looping = false)

    override fun loop(samples: ShortArray, sampleRate: Int) = start(samples, sampleRate, looping = true)

    override fun stop() = stopCurrent()

    private fun start(samples: ShortArray, sampleRate: Int, looping: Boolean) {
        stopCurrent()
        val bytes = ByteArray(samples.size * 2)
        samples.forEachIndexed { i, s ->
            bytes[i * 2] = (s.toInt() and 0xFF).toByte() // little-endian: low byte first
            bytes[i * 2 + 1] = (s.toInt() shr 8).toByte()
        }
        val format = AudioFormat(sampleRate.toFloat(), 16, 1, true, false)
        runCatching {
            clip = AudioSystem.getClip().apply {
                open(format, bytes, 0, bytes.size)
                if (looping) loop(Clip.LOOP_CONTINUOUSLY) else start()
            }
        }.onFailure { println("No audio output available: ${it.message}") }
    }

    private fun stopCurrent() {
        clip?.run { stop(); close() }
        clip = null
    }

    override fun release() = stopCurrent()
}
