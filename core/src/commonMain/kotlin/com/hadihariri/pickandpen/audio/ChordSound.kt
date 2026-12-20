package com.hadihariri.pickandpen.audio

import com.hadihariri.pickandpen.settings.GuitarSound
import com.hadihariri.pickandpen.settings.PlaybackSpeed
import com.hadihariri.pickandpen.song.RhythmPattern
import com.hadihariri.pickandpen.song.RhythmPatterns
import com.hadihariri.pickandpen.theory.Chord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.hadihariri.pickandpen.settings.FillMode
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** What's looping, and when it started, so the screen can show which bar is playing. */
data class LoopInfo(val bars: Int, val barMillis: Long, val startedAt: TimeMark) {
    /** Which bar is sounding right now, 0-based. */
    fun currentBar(): Int = ((startedAt.elapsedNow().inWholeMilliseconds / barMillis) % bars).toInt()

    /** Which beat of the bar is sounding, 0-based. */
    fun currentBeat(beats: Int = 4): Int =
        ((startedAt.elapsedNow().inWholeMilliseconds % barMillis) * beats / barMillis).toInt()

    /** Whether we're in the last of the bar's [beats] beats, just before the next chord comes in. */
    fun inLastBeat(beats: Int = 4): Boolean =
        startedAt.elapsedNow().inWholeMilliseconds % barMillis >= barMillis * (beats - 1) / beats
}

/**
 * What screens need from the audio side. Screens depend on this interface rather than on ChordSound,
 * so previews and tests can pass [SilentSound] and nothing tries to open the speakers.
 */
interface Sound {
    val looping: StateFlow<LoopInfo?>
    /** The Playback speed from Settings, for anything that plays sounds one after another. */
    val pace: PlaybackSpeed get() = PlaybackSpeed.NORMAL
    fun play(chord: Chord)
    /** Plucks one note on top of whatever is playing, without stopping a loop. */
    fun playNote(midi: Int)
    /** A short metronome tick, on top of whatever is playing. [accent] is the higher one, for the 1 of a bar. */
    fun click(accent: Boolean = false)
    /** Strums exactly these MIDI notes, low to high, e.g. a chord shape from a lesson. */
    fun strum(midiNotes: List<Int>)
    fun loop(chords: List<Chord>, tempo: Int, pattern: RhythmPattern = RhythmPatterns.RING)
    /** Like [loop], but the backing drops out where [gap] says, to leave room for a fill. */
    fun loopWithGap(chords: List<Chord>, tempo: Int, pattern: RhythmPattern, gap: FillMode?) = loop(chords, tempo, pattern)
    fun stop()
}

/** Does nothing. For @Preview functions and tests. */
object SilentSound : Sound {
    override val looping: StateFlow<LoopInfo?> = MutableStateFlow(null)
    override fun play(chord: Chord) {}
    override fun playNote(midi: Int) {}
    override fun click(accent: Boolean) {}
    override fun strum(midiNotes: List<Int>) {}
    override fun loop(chords: List<Chord>, tempo: Int, pattern: RhythmPattern) {}
    override fun stop() {}
}

/**
 * One place that any screen can ask to play a chord or loop a progression.
 * It starts with the synth and switches to the recorded guitar once the samples are loaded.
 */
class ChordSound(private val files: SampleFiles) : Sound {
    // Our own coroutine scope: work launched here runs off the UI thread and is cancelled in release().
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val player = createAudioPlayer()
    // A second player, so single notes can sound over a loop instead of replacing it.
    private val notePlayer = createAudioPlayer()
    private var pendingNote: Job? = null
    // A third one for the metronome, so a click never cuts off a note or a strum.
    private val clickPlayer = createAudioPlayer()
    private var instrument: ChordInstrument = PluckSynth()
    private var pending: Job? = null

    private val _looping = MutableStateFlow<LoopInfo?>(null)
    override val looping: StateFlow<LoopInfo?> = _looping.asStateFlow()

    /** Set from Settings, like the guitar. */
    override var pace: PlaybackSpeed = PlaybackSpeed.NORMAL

    // Sample sets already read from disk, so switching back and forth in Settings is instant.
    private val loaded = HashMap<GuitarSound, GuitarSampler>()
    private var loading: Job? = null

    /**
     * Switches to another recorded guitar. Until it's loaded (well under a second), the current one keeps
     * playing. The very first time, that's the synth.
     */
    fun useGuitar(sound: GuitarSound) {
        loading?.cancel()
        loading = scope.launch {
            instrument = loaded.getOrPut(sound) { GuitarSampler.load(sound.folder, files) }
        }
    }

    override fun play(chord: Chord) = strum(chord.voicing)

    override fun strum(midiNotes: List<Int>) = replacePending {
        _looping.value = null
        val current = instrument
        player.play(current.strum(midiNotes), current.sampleRate)
    }

    override fun playNote(midi: Int) {
        pendingNote?.cancel()
        pendingNote = scope.launch {
            val current = instrument
            val samples = current.note(midi)
            notePlayer.play(ShortArray(samples.size) { (samples[it] * 0.8f * Short.MAX_VALUE).toInt().toShort() }, current.sampleRate)
        }
    }

    // Played straight away, not via the scope: the tick has to land on the beat.
    override fun click(accent: Boolean) = clickPlayer.play(if (accent) Click.accent else Click.normal, Click.SAMPLE_RATE)

    /** Loops [chords], one per bar, at [tempo] until [stop] or another play. */
    override fun loop(chords: List<Chord>, tempo: Int, pattern: RhythmPattern) = loopWithGap(chords, tempo, pattern, null)

    override fun loopWithGap(chords: List<Chord>, tempo: Int, pattern: RhythmPattern, gap: FillMode?) = replacePending {
        val current = instrument
        val samples = LoopRenderer.render(current, chords, tempo, pattern, gap)
        player.loop(samples, current.sampleRate)
        _looping.value = LoopInfo(chords.size, LoopRenderer.barMillis(tempo), TimeSource.Monotonic.markNow())
    }

    override fun stop() {
        pending?.cancel()
        player.stop()
        _looping.value = null
    }

    fun release() {
        scope.cancel()
        player.release()
        notePlayer.release()
        clickPlayer.release()
    }

    /** If you tap quickly, only the latest request should make a sound. */
    private fun replacePending(block: suspend () -> Unit) {
        pending?.cancel()
        pending = scope.launch { block() }
    }
}
