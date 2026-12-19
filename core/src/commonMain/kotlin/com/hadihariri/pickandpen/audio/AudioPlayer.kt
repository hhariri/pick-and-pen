package com.hadihariri.pickandpen.audio

/**
 * Sends sound to the speakers. Making the sound is shared code (PluckSynth);
 * playing it is different on every platform, so each one supplies its own version.
 *
 * `expect` here says "every platform must provide this". Each platform's `actual` lives in
 * androidMain, iosMain, jvmMain and wasmJsMain.
 */
interface AudioPlayer {
    /** Plays 16-bit mono samples once. Stops whatever was playing before. */
    fun play(samples: ShortArray, sampleRate: Int)

    /** Plays 16-bit mono samples round and round until [stop]. Stops whatever was playing before. */
    fun loop(samples: ShortArray, sampleRate: Int)

    fun stop()

    fun release()
}

expect fun createAudioPlayer(): AudioPlayer
