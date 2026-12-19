package com.hadihariri.pickandpen.flow

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hadihariri.pickandpen.song.Feel
import com.hadihariri.pickandpen.song.PlayStyle
import com.hadihariri.pickandpen.song.Progression
import com.hadihariri.pickandpen.song.RhythmPattern
import com.hadihariri.pickandpen.song.Section
import com.hadihariri.pickandpen.song.SectionType
import com.hadihariri.pickandpen.storage.SongRepository
import com.hadihariri.pickandpen.song.SongDraft
import com.hadihariri.pickandpen.theory.Key
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/** The guided steps, in order. All six are built. */
enum class Step(val title: String, val subtitle: String) {
    FEEL("Pick a feel", "How should your song feel? It sets a starting key and tempo, and you can change both."),
    PROGRESSION("Pick a progression", "The chords your song goes round. Pick one that suits your feel."),
    STRUCTURE("Build the song", "Pick chorus chords, then put your sections in order."),
    RHYTHM("Pick a rhythm", "Strum or fingerpick? Then pick a pattern and hear your song with it."),
    PLAY("Play over it", "Loop your song and find a melody or a solo. Tap any dot to hear it."),
    EXPORT("Take it away", "Save your song as a MIDI file and finish it in GarageBand."),
}

@Serializable
data class FlowState(
    val step: Step = Step.FEEL,
    val song: SongDraft = SongDraft(),
) {
    val stepNumber get() = step.ordinal + 1
    val totalSteps get() = Step.entries.size
    val canGoBack get() = step.ordinal > 0
    /** What the Next button says, e.g. "Next: pick a progression". Null on the last step. */
    val nextLabel: String?
        get() = Step.entries.getOrNull(step.ordinal + 1)?.let { "Next: ${it.title.lowercase()}" }
    val canGoNext: Boolean
        get() = step.ordinal < Step.entries.lastIndex && when (step) {
            Step.FEEL -> song.feel != null
            Step.PROGRESSION -> song.progression != null
            Step.STRUCTURE -> song.chorus != null && song.layout.isNotEmpty()
            Step.RHYTHM -> song.rhythmId != null
            else -> true
        }
}

/**
 * Holds the guided flow's state: which step you're on and the song so far.
 *
 * A ViewModel outlives the screen that shows it. On Android, rotating the phone rebuilds the
 * screen from scratch, but the ViewModel (and your half-written song) survives.
 *
 * The UI never changes state directly. It calls these functions, and watches [state] for the result.
 * That one-way loop (event in, state out) keeps the logic testable without any UI.
 */
class FlowViewModel(private val songs: SongRepository? = null) : ViewModel() {

    private val _state = MutableStateFlow(FlowState())
    val state: StateFlow<FlowState> = _state.asStateFlow()

    init {
        if (songs != null) {
            viewModelScope.launch {
                // Pick up where you left off, then save after every change.
                songs.load()?.let { saved -> _state.value = saved }
                _state.collectLatest { latest ->
                    delay(300) // wait for a pause, so dragging a slider doesn't write the file 50 times
                    songs.save(latest)
                }
            }
        }
    }

    /** Throw the current song away and go back to step 1. */
    fun startOver() {
        _state.value = FlowState()
    }

    fun chooseFeel(feel: Feel) = _state.update {
        if (it.song.feel == feel) return@update it // same feel again: keep any tweaks
        // A new feel means new starter progressions, so any earlier pick no longer applies.
        it.copy(song = SongDraft(feel = feel, key = feel.key, tempo = feel.tempo))
    }

    fun chooseProgression(progression: Progression) = _state.update {
        if (it.song.progression == progression) return@update it
        // New verse chords: the old chorus suggestions were made for different chords, so clear the chorus.
        val layout = it.song.layout.ifEmpty { SongDraft.DEFAULT_LAYOUT.mapIndexed { i, type -> Section(i, type) } }
        it.copy(song = it.song.copy(progression = progression, chorus = null, layout = layout))
    }

    fun chooseStyle(style: PlayStyle) = _state.update {
        if (it.song.style == style) return@update it
        it.copy(song = it.song.copy(style = style, rhythmId = null))
    }

    fun chooseRhythm(pattern: RhythmPattern) = _state.update {
        it.copy(song = it.song.copy(style = pattern.style, rhythmId = pattern.id))
    }

    fun chooseChorus(chorus: Progression) = _state.update { it.copy(song = it.song.copy(chorus = chorus)) }

    fun addSection(type: SectionType) = _state.update {
        val nextId = (it.song.layout.maxOfOrNull { s -> s.id } ?: -1) + 1
        it.copy(song = it.song.copy(layout = it.song.layout + Section(nextId, type)))
    }

    fun removeSection(id: Int) = _state.update {
        it.copy(song = it.song.copy(layout = it.song.layout.filterNot { s -> s.id == id }))
    }

    /** Moves the section at [from] so it ends up at [to], shifting the others along. */
    fun moveSection(from: Int, to: Int) = _state.update {
        val layout = it.song.layout.toMutableList()
        if (from !in layout.indices || to !in layout.indices || from == to) return@update it
        layout.add(to, layout.removeAt(from))
        it.copy(song = it.song.copy(layout = layout))
    }

    fun changeKey(key: Key) = _state.update { it.copy(song = it.song.copy(key = key)) }

    fun changeTempo(tempo: Int) = _state.update {
        it.copy(song = it.song.copy(tempo = tempo.coerceIn(SongDraft.MIN_TEMPO, SongDraft.MAX_TEMPO)))
    }

    fun next() = _state.update {
        if (it.canGoNext) it.copy(step = Step.entries[it.step.ordinal + 1]) else it
    }

    fun back() = _state.update {
        if (it.canGoBack) it.copy(step = Step.entries[it.step.ordinal - 1]) else it
    }
}
