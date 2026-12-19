package com.hadihariri.pickandpen.audio

import org.khronos.webgl.Float32Array
import org.khronos.webgl.set

actual fun createAudioPlayer(): AudioPlayer = WebAudioPlayer()

/**
 * Browser version, built on the Web Audio API: copy the samples into an AudioBuffer, then play it
 * through a "buffer source", which can loop the buffer by itself.
 *
 * Browsers (Safari on iPhone above all) refuse to make sound until the user has touched the page.
 * Main.kt "unlocks" the shared AudioContext on the first tap, so it's ready by the time we play.
 */
private class WebAudioPlayer : AudioPlayer {
    private var source: JsAny? = null

    override fun play(samples: ShortArray, sampleRate: Int) = start(samples, sampleRate, looping = false)

    override fun loop(samples: ShortArray, sampleRate: Int) = start(samples, sampleRate, looping = true)

    override fun stop() {
        source?.let(::stopSource)
        source = null
    }

    override fun release() = stop()

    private fun start(samples: ShortArray, sampleRate: Int, looping: Boolean) {
        stop()
        if (samples.isEmpty()) return
        // Web Audio wants floats from -1 to 1, like iOS.
        val data = Float32Array(samples.size)
        for (i in samples.indices) data[i] = samples[i] / 32768f
        source = playBuffer(audioContext(), data, sampleRate, looping)
    }
}

/** One AudioContext for the whole page (browsers limit how many you can have). */
internal fun audioContext(): JsAny = js("(window.__pickAndPenAudio = window.__pickAndPenAudio || new (window.AudioContext || window.webkitAudioContext)())")

/** Called from the first tap anywhere on the page: browsers only allow sound to start from a user action. */
fun unlockAudioOnFirstTouch(): Unit = js("""{
    const unlock = () => {
        const ctx = (window.__pickAndPenAudio = window.__pickAndPenAudio || new (window.AudioContext || window.webkitAudioContext)());
        if (ctx.state !== 'running') ctx.resume();
    };
    ['pointerdown', 'touchend', 'keydown'].forEach(e => document.addEventListener(e, unlock, { capture: true }));
}""")

private fun playBuffer(ctx: JsAny, data: Float32Array, sampleRate: Int, loop: Boolean): JsAny = js("""{
    const buffer = ctx.createBuffer(1, data.length, sampleRate);
    buffer.copyToChannel(data, 0);
    const source = ctx.createBufferSource();
    source.buffer = buffer;
    source.loop = loop;
    source.connect(ctx.destination);
    if (ctx.state !== 'running') ctx.resume();
    source.start();
    return source;
}""")

private fun stopSource(source: JsAny): Unit = js("{ try { source.stop(); } catch (e) {} }")
