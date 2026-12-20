package com.hadihariri.pickandpen.flow

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hadihariri.pickandpen.song.Feel
import com.hadihariri.pickandpen.song.OrderEntry
import com.hadihariri.pickandpen.song.Part
import com.hadihariri.pickandpen.song.PlayStyle
import com.hadihariri.pickandpen.song.PracticeIdea
import com.hadihariri.pickandpen.song.Progression
import com.hadihariri.pickandpen.song.RhythmPattern
import com.hadihariri.pickandpen.song.SectionType
import com.hadihariri.pickandpen.song.SongDraft
import com.hadihariri.pickandpen.storage.SavedSong
import com.hadihariri.pickandpen.storage.SongLibrary
import com.hadihariri.pickandpen.storage.SongRepository
import com.hadihariri.pickandpen.theory.Key
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Where you are in a song. The first four are the guided steps that get a loop going; the rest
 * are for growing it into a song, which is optional and comes later.
 */
@Serializable(with = StepSerializer::class)
enum class Step(val title: String, val subtitle: String, val guided: Boolean = true) {
    FEEL("Pick a feel", "How should your song feel? It sets a starting key and tempo, and you can change both."),
    PROGRESSION("Pick your chords", "The chords your loop goes round. Pick some that suit your feel."),
    RHYTHM("Pick a rhythm", "Strum or fingerpick? Then pick a pattern and hear your chords with it."),
    LOOP("Your loop", "One part, going round. Your only job for now is to play along with it."),
    SONG("Grow it into a song", "Your loop is the verse. Add a part when you want a change, then put them in order.", guided = false),
    PLAY_SONG("Play the song", "The whole song, top to bottom. Play over it with any of the three ideas from your loop.", guided = false),
    EXPORT("Take it away", "Save your song as a MIDI file and finish it in GarageBand.", guided = false),
    ;

    companion object {
        /** How many guided steps there are, for "Step 2 of 4". */
        val GUIDED = entries.count { it.guided }
    }
}

/** Saves steps by name. Steps from older versions that are gone now map to the nearest one. */
internal object StepSerializer : KSerializer<Step> {
    override val descriptor = PrimitiveSerialDescriptor("Step", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: Step) = encoder.encodeString(value.name)
    override fun deserialize(decoder: Decoder): Step = when (val name = decoder.decodeString()) {
        "STRUCTURE" -> Step.RHYTHM // the old "build the song" step came before the rhythm
        "PLAY" -> Step.PLAY_SONG
        else -> Step.entries.firstOrNull { it.name == name } ?: Step.FEEL
    }
}

@Serializable
data class FlowState(
    val step: Step = Step.FEEL,
    val song: SongDraft = SongDraft(),
) {
    val stepNumber get() = step.ordinal + 1
    val totalSteps get() = Step.GUIDED
    val canGoBack get() = step.ordinal > 0
    /** What the Next button says, e.g. "Next: pick your chords". Null where there's no Next button. */
    val nextLabel: String?
        get() = when (step) {
            Step.LOOP, Step.EXPORT -> null // the loop grows into a song with its own button
            else -> Step.entries.getOrNull(step.ordinal + 1)?.let { "Next: ${it.title.replaceFirstChar(Char::lowercase)}" }
        }
    val canGoNext: Boolean
        get() = step.ordinal < Step.entries.lastIndex && when (step) {
            Step.FEEL -> song.feel != null
            Step.PROGRESSION -> song.progression != null
            Step.RHYTHM -> song.rhythmId != null
            // No chorus needed: the loop on its own is a song.
            Step.SONG -> song.order.isNotEmpty()
            else -> true
        }
}

/**
 * Holds your songs, and the guided flow's state for the one you have open: which step you're on
 * and the song so far.
 *
 * A ViewModel outlives the screen that shows it. On Android, rotating the phone rebuilds the
 * screen from scratch, but the ViewModel (and your half-written song) survives.
 *
 * The UI never changes state directly. It calls these functions, and watches [state] and [library]
 * for the result. That one-way loop (event in, state out) keeps the logic testable without any UI.
 */
@OptIn(ExperimentalTime::class, ExperimentalUuidApi::class)
class FlowViewModel(
    private val songs: SongRepository? = null,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val newId: () -> String = { Uuid.random().toString() },
) : ViewModel() {

    private val _state = MutableStateFlow(FlowState())
    /** The song you have open (a blank one if none is). */
    val state: StateFlow<FlowState> = _state.asStateFlow()

    private val _library = MutableStateFlow(SongLibrary())
    /** Every saved song, and which one is open. */
    val library: StateFlow<SongLibrary> = _library.asStateFlow()

    private val _lastDeleted = MutableStateFlow<DeletedSong?>(null)
    /** The song deleted last, for a few seconds of Undo. */
    private val _lastDeletedSong = MutableStateFlow<SavedSong?>(null)
    val lastDeleted: StateFlow<SavedSong?> = _lastDeletedSong.asStateFlow()

    private data class DeletedSong(val song: SavedSong, val index: Int, val wasCurrent: Boolean)

    init {
        if (songs != null) {
            viewModelScope.launch {
                // Pick up where you left off, then save after every change.
                val loaded = songs.loadLibrary()
                if (_library.value.songs.isEmpty()) {
                    _library.value = loaded
                    loaded.current?.let { _state.value = it.state }
                }
                _library.collectLatest { latest ->
                    delay(300) // wait for a pause, so dragging a slider doesn't write the file 50 times
                    songs.saveLibrary(latest)
                }
            }
        }
    }

    // --- Songs

    /** Starts a blank song. It joins the list as soon as you pick something. */
    fun createSong() {
        _library.value = _library.value.copy(currentId = null)
        _state.value = FlowState()
    }

    fun openSong(id: String) {
        val song = _library.value.song(id) ?: return
        _library.value = _library.value.copy(currentId = id)
        _state.value = song.state
    }

    fun renameSong(id: String, name: String) = updateSong(id) { it.copy(name = name.trim(), updatedAt = now()) }

    /** Makes a copy next to the original and returns its id. The original stays open. */
    fun copySong(id: String): String? {
        val lib = _library.value
        val index = lib.songs.indexOfFirst { it.id == id }
        if (index < 0) return null
        val original = lib.songs[index]
        val copy = original.copy(id = newId(), name = "${original.displayName} (copy)", updatedAt = now())
        _library.value = lib.copy(songs = lib.songs.toMutableList().apply { add(index + 1, copy) })
        return copy.id
    }

    /** Deletes straight away, no questions asked: [restoreDeleted] brings it back. */
    fun deleteSong(id: String) {
        val lib = _library.value
        val index = lib.songs.indexOfFirst { it.id == id }
        if (index < 0) return
        val wasCurrent = lib.currentId == id
        _lastDeleted.value = DeletedSong(lib.songs[index], index, wasCurrent)
        _lastDeletedSong.value = lib.songs[index]
        _library.value = SongLibrary(lib.songs.filterNot { it.id == id }, if (wasCurrent) null else lib.currentId)
        if (wasCurrent) _state.value = FlowState()
    }

    /** Undo for [deleteSong]: puts the last deleted song back where it was. */
    fun restoreDeleted(): Boolean {
        val deleted = _lastDeleted.value ?: return false
        val lib = _library.value
        val songs = lib.songs.toMutableList().apply { add(deleted.index.coerceAtMost(size), deleted.song) }
        val reopen = deleted.wasCurrent && lib.currentId == null && _state.value == FlowState()
        _library.value = SongLibrary(songs, if (reopen) deleted.song.id else lib.currentId)
        if (reopen) _state.value = deleted.song.state
        forgetDeleted()
        return true
    }

    /** The Undo has gone: forget the deleted song for good. */
    fun forgetDeleted() {
        _lastDeleted.value = null
        _lastDeletedSong.value = null
    }

    private fun updateSong(id: String, block: (SavedSong) -> SavedSong) {
        val lib = _library.value
        _library.value = lib.copy(songs = lib.songs.map { if (it.id == id) block(it) else it })
    }

    /** Every change to the open song goes through here, so the library always has the latest. */
    private fun change(block: (FlowState) -> FlowState) {
        val before = _state.value
        val after = block(before)
        if (after == before) return
        _state.value = after
        val lib = _library.value
        val current = lib.current
        _library.value = if (current != null) {
            lib.copy(songs = lib.songs.map { if (it.id == current.id) it.copy(state = after, updatedAt = now()) else it })
        } else {
            val id = newId()
            lib.copy(songs = listOf(SavedSong(id, "", now(), after)) + lib.songs, currentId = id)
        }
    }

    private fun changeSong(block: (SongDraft) -> SongDraft) = change { it.copy(song = block(it.song)) }

    // --- The guided flow

    /** Throw the open song's choices away and go back to step 1. */
    fun startOver() = change { FlowState() }

    fun chooseFeel(feel: Feel) = change {
        if (it.song.feel == feel) return@change it // same feel again: keep any tweaks
        // A new feel means new starter progressions, so any earlier pick no longer applies.
        it.copy(song = SongDraft(feel = feel, key = feel.key, tempo = feel.tempo))
    }

    /** Picks the loop's chords. The loop is the Verse part; other parts keep their own chords. */
    fun chooseProgression(progression: Progression) = changeSong { song ->
        if (song.progression == progression) return@changeSong song
        val loop = song.loop
        if (loop == null) {
            song.copy(parts = listOf(Part(0, SectionType.VERSE, progression)) + song.parts, order = listOf(OrderEntry(0)) + song.order)
        } else {
            // Keep how many times it goes round; blocks of a different length go back to the part's length.
            val bars = loop.rounds * progression.bars.size
            song.copy(
                parts = song.parts.map { if (it.id == loop.id) it.copy(progression = progression, bars = bars) else it },
                order = song.order.map { if (it.partId == loop.id) it.copy(barsOverride = null) else it },
            )
        }
    }

    fun chooseStyle(style: PlayStyle) = changeSong {
        if (it.style == style) it else it.copy(style = style, rhythmId = null)
    }

    fun chooseRhythm(pattern: RhythmPattern) = changeSong { it.copy(style = pattern.style, rhythmId = pattern.id) }

    fun choosePractice(idea: PracticeIdea) = changeSong { it.copy(practice = idea) }

    /**
     * Sets the chorus chords, adding a Chorus part if there isn't one. A song that's only the loop
     * gets the usual shape: verse, chorus, verse, chorus.
     */
    fun chooseChorus(chorus: Progression) = changeSong { song ->
        val existing = song.parts.firstOrNull { it.type == SectionType.CHORUS }
        if (existing != null) return@changeSong song.withPart(existing.copy(progression = chorus, bars = existing.rounds * chorus.bars.size))
        val withPart = song.addPartOnly(SectionType.CHORUS, chorus, chorus.bars.size)
        val chorusId = withPart.parts.last().id
        val loopId = song.loop?.id
        if (loopId != null && song.order.all { it.partId == loopId } && song.order.size <= 1) {
            withPart.copy(order = emptyList()).withBlocks(listOf(loopId, chorusId, loopId, chorusId))
        } else {
            withPart.withBlocks(listOf(chorusId))
        }
    }

    /** Adds a part with its own chords and length, and puts one block of it at the end of the order. */
    fun addPart(type: SectionType, progression: Progression, bars: Int = progression.bars.size) = changeSong { song ->
        if (!Part.isWholeRounds(bars, progression)) return@changeSong song
        val withPart = song.addPartOnly(type, progression, bars)
        withPart.withBlocks(listOf(withPart.parts.last().id))
    }

    /** Changes a part's chords, keeping how many times it goes round. */
    fun changePartChords(partId: Int, progression: Progression) = changeSong { song ->
        val part = song.part(partId) ?: return@changeSong song
        song.withPart(part.copy(progression = progression, bars = part.rounds * progression.bars.size))
            .copy(order = song.order.map { if (it.partId == partId) it.copy(barsOverride = null) else it })
    }

    /** Sets a part's length. Ignored unless it's a whole number of rounds. */
    fun setPartBars(partId: Int, bars: Int) = changeSong { song ->
        val part = song.part(partId) ?: return@changeSong song
        if (!Part.isWholeRounds(bars, part.progression)) song else song.withPart(part.copy(bars = bars))
    }

    /** Gives one block of the order its own length (null: back to the part's length). Whole rounds only. */
    fun setBlockBars(key: Int, bars: Int?) = changeSong { song ->
        val entry = song.order.firstOrNull { it.key == key } ?: return@changeSong song
        val part = song.part(entry.partId) ?: return@changeSong song
        val override = bars?.takeIf { it != part.bars }
        if (override != null && !Part.isWholeRounds(override, part.progression)) return@changeSong song
        song.copy(order = song.order.map { if (it.key == key) it.copy(barsOverride = override) else it })
    }

    /** Removes a part and every block of it. The loop stays: it's what the song is built on. */
    fun removePart(partId: Int) = changeSong { song ->
        if (song.loop?.id == partId) return@changeSong song
        song.copy(parts = song.parts.filterNot { it.id == partId }, order = song.order.filterNot { it.partId == partId })
    }

    /** Adds another block of an existing part to the end of the order. */
    fun addBlock(partId: Int) = changeSong { song ->
        if (song.part(partId) == null) song else song.withBlocks(listOf(partId))
    }

    /** Adds a block of this type, making a part for it if there isn't one (with the chords it used to share). */
    fun addSection(type: SectionType) = changeSong { song ->
        val loop = song.loop ?: return@changeSong song
        val part = song.parts.firstOrNull { it.type == type }
        if (part != null) return@changeSong song.withBlocks(listOf(part.id))
        val chords = if (type.usesChorusChords) song.chorus ?: loop.progression else loop.progression
        val withPart = song.addPartOnly(type, chords, chords.bars.size)
        withPart.withBlocks(listOf(withPart.parts.last().id))
    }

    /** Removes one block from the order, by its key. Parts nothing plays any more are tidied away. */
    fun removeSection(id: Int) = changeSong { song ->
        val order = song.order.filterNot { it.key == id }
        val used = order.map { it.partId }.toSet()
        song.copy(order = order, parts = song.parts.filter { it.id in used || it.type == SectionType.VERSE })
    }

    /** Moves the block at [from] so it ends up at [to], shifting the others along. */
    fun moveSection(from: Int, to: Int) = changeSong { song ->
        val order = song.order.toMutableList()
        if (from !in order.indices || to !in order.indices || from == to) return@changeSong song
        order.add(to, order.removeAt(from))
        song.copy(order = order)
    }

    fun changeKey(key: Key) = changeSong { it.copy(key = key) }

    fun changeTempo(tempo: Int) = changeSong { it.copy(tempo = tempo.coerceIn(SongDraft.MIN_TEMPO, SongDraft.MAX_TEMPO)) }

    fun next() = change {
        if (it.canGoNext) it.copy(step = Step.entries[it.step.ordinal + 1]) else it
    }

    fun back() = change {
        if (it.canGoBack) it.copy(step = Step.entries[it.step.ordinal - 1]) else it
    }

    fun goTo(step: Step) = change { it.copy(step = step) }
}

private fun SongDraft.addPartOnly(type: SectionType, progression: Progression, bars: Int): SongDraft {
    val id = (parts.maxOfOrNull { it.id } ?: -1) + 1
    return copy(parts = parts + Part(id, type, progression, bars))
}

private fun SongDraft.withPart(part: Part) = copy(parts = parts.map { if (it.id == part.id) part else it })

private fun SongDraft.withBlocks(partIds: List<Int>): SongDraft {
    var key = (order.maxOfOrNull { it.key } ?: -1) + 1
    return copy(order = order + partIds.map { OrderEntry(it, key = key++) })
}

/** The name to show: the one you gave it, or "Untitled in A minor" until you do. */
val SavedSong.displayName: String
    get() = name.ifBlank { state.song.key?.let { "Untitled in ${it.name}" } ?: "Untitled" }
