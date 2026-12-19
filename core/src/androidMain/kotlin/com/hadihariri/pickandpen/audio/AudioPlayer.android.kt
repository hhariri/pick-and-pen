package com.hadihariri.pickandpen.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

actual fun createAudioPlayer(): AudioPlayer = AndroidAudioPlayer()

/**
 * Android version, built on AudioTrack: the lowest-level way to play raw samples.
 *
 * We use "static" mode: hand over the whole sound in one go, then press play.
 * That suits us: a chord, or a whole progression rendered up front and looped with loop points.
 */
private class AndroidAudioPlayer : AudioPlayer {
    private var track: AudioTrack? = null
    // The sound in [track], so playing the same one again (a metronome click) can skip building a new track.
    private var loaded: ShortArray? = null

    override fun play(samples: ShortArray, sampleRate: Int) = start(samples, sampleRate, looping = false)

    override fun loop(samples: ShortArray, sampleRate: Int) = start(samples, sampleRate, looping = true)

    override fun stop() = stopCurrent()

    private fun start(samples: ShortArray, sampleRate: Int, looping: Boolean) {
        val current = track
        if (!looping && current != null && samples === loaded) {
            // Same sound again: rewind and play. Much quicker than a new AudioTrack, which matters for a click.
            try { current.stop() } catch (_: IllegalStateException) { }
            current.reloadStaticData()
            current.play()
            return
        }
        stopCurrent()
        val newTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2)
            .build()
        newTrack.write(samples, 0, samples.size)
        // Loop points: play from frame 0 to the end, then jump back. -1 means forever.
        if (looping) newTrack.setLoopPoints(0, samples.size, -1)
        newTrack.play()
        track = newTrack
        loaded = if (looping) null else samples
    }

    private fun stopCurrent() {
        track?.run {
            try { stop() } catch (_: IllegalStateException) { } // already stopped
            release()
        }
        track = null
        loaded = null
    }

    override fun release() = stopCurrent()
}
