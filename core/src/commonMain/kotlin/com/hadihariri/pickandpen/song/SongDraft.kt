package com.hadihariri.pickandpen.song

import com.hadihariri.pickandpen.theory.Chord
import com.hadihariri.pickandpen.theory.Key
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * The song as it takes shape, one guided step at a time.
 *
 * A song is made of [parts] (each with its own chords and length in bars) played in an [order].
 * The Verse part is the loop: the chords you picked first, going round. Every other part
 * (chorus, intro, solo, outro) is something you add later, and none of them is required.
 *
 * It's immutable (all `val`s): to change it we make a copy with `copy(...)`.
 * That makes it easy for Compose to notice changes and redraw.
 * It saves as text (JSON) and loads back next time, songs saved by older versions included.
 */
@Serializable(with = SongDraftSerializer::class)
data class SongDraft(
    val feel: Feel? = null,
    val key: Key? = null,
    val tempo: Int = 90,
    val parts: List<Part> = emptyList(),
    val order: List<OrderEntry> = emptyList(),
    val style: PlayStyle? = null,
    /** The picked RhythmPattern's id (patterns themselves aren't saved, just which one). */
    val rhythmId: String? = null,
    /** Which of the loop's practice ideas you used last, so you pick up there next time. */
    val practice: PracticeIdea = PracticeIdea.LAND,
) {
    /** The chosen rhythm, or one ringing strum per bar until you pick one. */
    val rhythm: RhythmPattern get() = RhythmPatterns.byId(rhythmId) ?: RhythmPatterns.RING

    fun part(id: Int): Part? = parts.firstOrNull { it.id == id }

    /** The loop: the Verse part, made from the chords picked first. */
    val loop: Part? get() = parts.firstOrNull { it.type == SectionType.VERSE }

    /** The loop's chords. */
    val progression: Progression? get() = loop?.progression

    /** The chorus chords, if the song has a chorus. */
    val chorus: Progression? get() = parts.firstOrNull { it.type == SectionType.CHORUS }?.progression

    /** True once the song is more than the loop going round. */
    val isSong: Boolean get() = parts.size > 1 || order.size > 1

    /** Just the loop, going round once: what Your loop plays. */
    fun loopOnly(): SongDraft {
        val loop = loop ?: return copy(order = emptyList())
        return copy(order = listOf(OrderEntry(loop.id, barsOverride = loop.roundLength)))
    }

    /** The song order as blocks, each with its part's type. */
    val layout: List<Section>
        get() = order.mapNotNull { entry -> part(entry.partId)?.let { Section(entry.key, it.type) } }

    /** Which chords a section of this type plays: its part's, or the loop's if there's no such part. */
    fun progressionFor(type: SectionType): Progression? =
        parts.firstOrNull { it.type == type }?.progression ?: progression

    /** How long one block of the order lasts. */
    fun barsOf(entry: OrderEntry): Int = entry.barsOverride ?: part(entry.partId)?.bars ?: 0

    /** One block's chords, going round to fill its bars. */
    fun chordsOf(entry: OrderEntry): List<Chord> {
        val key = key ?: return emptyList()
        val part = part(entry.partId) ?: return emptyList()
        return fill(part.progression.chordsIn(key), barsOf(entry))
    }

    /** One part's chords on their own, going round to fill the part's bars. */
    fun chordsOf(part: Part): List<Chord> {
        val key = key ?: return emptyList()
        return fill(part.progression.chordsIn(key), part.bars)
    }

    /** Every bar of the whole song, in order, as real chords. */
    fun allChords(): List<Chord> = order.flatMap(::chordsOf)

    /** How many bars each block lasts, in song order. */
    fun barsPerSection(): List<Int> = order.map(::barsOf)

    /** The parts that are in the order (each once), in the order they first play. */
    fun partsInOrder(): List<Part> = order.map { it.partId }.distinct().mapNotNull(::part)

    companion object {
        const val MIN_TEMPO = 50
        const val MAX_TEMPO = 180

        /** The usual starting shape: verse, chorus, verse, chorus. */
        val DEFAULT_LAYOUT = listOf(SectionType.VERSE, SectionType.CHORUS, SectionType.VERSE, SectionType.CHORUS)

        /** A song built the old way (verse, chorus, layout), handy for tests and previews. */
        fun legacy(
            feel: Feel? = null,
            key: Key? = null,
            tempo: Int = 90,
            progression: Progression? = null,
            chorus: Progression? = null,
            layout: List<Section> = DEFAULT_LAYOUT.mapIndexed { i, t -> Section(i, t) },
            style: PlayStyle? = null,
            rhythmId: String? = null,
        ): SongDraft {
            val (parts, order) = fromLegacy(progression, chorus, layout)
            return SongDraft(feel, key, tempo, parts, order, style, rhythmId)
        }

        /** Repeats [chords] round and round until there are [bars] of them. */
        fun fill(chords: List<Chord>, bars: Int): List<Chord> =
            if (chords.isEmpty()) emptyList() else List(bars) { chords[it % chords.size] }

        /**
         * Builds the new shape from a song saved the old way: verse chords, optional chorus chords,
         * and a list of section types. The verse becomes the Verse part, the chorus becomes a Chorus
         * part if it was set, and the layout becomes the order. Intro and solo played the verse chords,
         * and outro the chorus chords (or the verse's), so they get parts with those chords. With no
         * chorus set, chorus sections played the verse chords, so they become verse blocks.
         */
        fun fromLegacy(progression: Progression?, chorus: Progression?, layout: List<Section>): Pair<List<Part>, List<OrderEntry>> {
            val verse = progression ?: return emptyList<Part>() to emptyList()
            val parts = mutableListOf(Part(0, SectionType.VERSE, verse))
            fun partFor(type: SectionType): Part {
                val effective = when {
                    type == SectionType.CHORUS && chorus == null -> SectionType.VERSE
                    else -> type
                }
                parts.firstOrNull { it.type == effective }?.let { return it }
                val chords = if (effective.usesChorusChords) chorus ?: verse else verse
                return Part(parts.size, effective, chords).also { parts += it }
            }
            if (chorus != null) partFor(SectionType.CHORUS)
            val order = layout.map { section -> OrderEntry(partFor(section.type).id, key = section.id) }
            return parts to order.ifEmpty { listOf(OrderEntry(0)) }
        }
    }
}

/** The three things to try over the loop, in the order they're suggested. */
@Serializable
enum class PracticeIdea(val label: String, val doing: String) {
    LAND("Land on the chord", "landing on the chord"),
    AIM("Aim for the next", "aiming for the next chord"),
    FILL("Fill the gap", "filling the gap"),
    ;

    /** The one to suggest once you're comfortable with this one, or null after the last. */
    val next: PracticeIdea? get() = entries.getOrNull(ordinal + 1)
}

/**
 * What a song looks like as JSON. Old saves have `progression`, `chorus` and `layout` instead of
 * `parts` and `order`; they're still read, and turned into parts on the way in.
 */
@Serializable
internal class SongDraftJson(
    val feel: Feel? = null,
    val key: Key? = null,
    val tempo: Int = 90,
    val parts: List<Part>? = null,
    val order: List<OrderEntry>? = null,
    val style: PlayStyle? = null,
    val rhythmId: String? = null,
    val practice: PracticeIdea = PracticeIdea.LAND,
    // The old format, read but never written.
    val progression: Progression? = null,
    val chorus: Progression? = null,
    val layout: List<Section>? = null,
)

internal object SongDraftSerializer : KSerializer<SongDraft> {
    private val surrogate = SongDraftJson.serializer()
    override val descriptor: SerialDescriptor = SerialDescriptor("SongDraft", surrogate.descriptor)

    override fun serialize(encoder: Encoder, value: SongDraft) = encoder.encodeSerializableValue(
        surrogate,
        SongDraftJson(value.feel, value.key, value.tempo, value.parts, value.order, value.style, value.rhythmId, value.practice),
    )

    override fun deserialize(decoder: Decoder): SongDraft {
        val json = decoder.decodeSerializableValue(surrogate)
        val (parts, order) = if (json.parts != null) {
            json.parts to json.order.orEmpty()
        } else {
            SongDraft.fromLegacy(json.progression, json.chorus, json.layout.orEmpty())
        }
        return SongDraft(json.feel, json.key, json.tempo, parts, order, json.style, json.rhythmId, json.practice)
    }
}
