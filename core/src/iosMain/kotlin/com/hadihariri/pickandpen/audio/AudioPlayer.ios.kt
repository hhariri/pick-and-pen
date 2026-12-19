package com.hadihariri.pickandpen.audio

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.get
import kotlinx.cinterop.set
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioFormat
import platform.AVFAudio.AVAudioPCMBuffer
import platform.AVFAudio.AVAudioPlayerNode
import platform.AVFAudio.AVAudioPlayerNodeBufferLoops
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.setActive

actual fun createAudioPlayer(): AudioPlayer = IosAudioPlayer()

/**
 * iOS version, built on AVAudioEngine, Apple's modern audio graph: a "player node" plugged into
 * the engine's mixer, which goes to the speaker. We hand the node one buffer with the whole sound;
 * for a loop we ask it to repeat that buffer forever (AVAudioPlayerNodeBufferLoops).
 *
 * AVAudioEngine works in 32-bit floats from -1 to 1, so our 16-bit samples are converted on the way in.
 */
@OptIn(ExperimentalForeignApi::class)
private class IosAudioPlayer : AudioPlayer {
    private val engine = AVAudioEngine()
    private val node = AVAudioPlayerNode()
    private var connectedRate = 0.0

    init {
        // "Playback" keeps sound on even with the ring/silent switch set to silent, like a music app should.
        AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryPlayback, null)
        AVAudioSession.sharedInstance().setActive(true, null)
        engine.attachNode(node)
    }

    override fun play(samples: ShortArray, sampleRate: Int) = start(samples, sampleRate, looping = false)

    override fun loop(samples: ShortArray, sampleRate: Int) = start(samples, sampleRate, looping = true)

    override fun stop() = node.stop()

    override fun release() {
        node.stop()
        engine.stop()
    }

    private fun start(samples: ShortArray, sampleRate: Int, looping: Boolean) {
        node.stop()
        if (samples.isEmpty()) return
        val format = AVAudioFormat(standardFormatWithSampleRate = sampleRate.toDouble(), channels = 1u)
        if (connectedRate != sampleRate.toDouble()) {
            // (Re)connect the node to the mixer at this sample rate. The mixer converts to the speaker's rate.
            engine.disconnectNodeOutput(node)
            engine.connect(node, engine.mainMixerNode, format)
            connectedRate = sampleRate.toDouble()
        }

        val buffer = AVAudioPCMBuffer(pCMFormat = format, frameCapacity = samples.size.toUInt())
        buffer.frameLength = samples.size.toUInt()
        val channel = buffer.floatChannelData?.get(0) ?: return
        for (i in samples.indices) channel[i] = samples[i] / 32768f

        if (!engine.running) engine.startAndReturnError(null)
        node.scheduleBuffer(buffer, null, if (looping) AVAudioPlayerNodeBufferLoops else 0uL, null)
        node.play()
    }
}
