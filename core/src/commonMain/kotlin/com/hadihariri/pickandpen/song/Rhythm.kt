package com.hadihariri.pickandpen.song

/** How the chords are played: hit all together with a pick or hand, or one string at a time. */
enum class PlayStyle(val title: String, val description: String) {
    STRUM("Strum", "Hit the strings together, down and up."),
    FINGERPICK("Fingerpick", "Pick one string at a time, as arpeggios."),
}

/**
 * Something that happens at a point in the bar.
 *
 * Time is counted in "ticks": [TICKS_PER_BAR] to a bar of four beats. 48 divides neatly into
 * quarter notes (12), eighths (6), sixteenths (3) and triplets (4), so every common rhythm fits.
 *
 * Strings are numbered by their place in the chord voicing: 0 is the bass note, 1 the next one up,
 * and so on to 4 at the top (see Chord.voicing).
 */
sealed interface PatternEvent {
    val tick: Int
    val gain: Float

    /** A strum. Down strums hit every string, low to high; up strums catch the top three, high to low. */
    data class Strum(override val tick: Int, val down: Boolean, override val gain: Float = 0.85f) : PatternEvent

    /** Picking one or more strings at the same moment (two at once is called a "pinch"). */
    data class Pick(override val tick: Int, val strings: List<Int>, override val gain: Float = 0.85f) : PatternEvent
}

const val TICKS_PER_BAR = 48

data class RhythmPattern(
    /** Stable name for saving. Don't change it once released, or saved songs lose their pattern. */
    val id: String,
    val name: String,
    val style: PlayStyle,
    val description: String,
    /** How many slots to draw across the bar: 8 for eighth notes, 12 for triplets. */
    val slots: Int,
    val events: List<PatternEvent>,
    /** Feels this pattern is a natural fit for, to show a hint on the card. */
    val suits: Set<Feel> = emptySet(),
) {
    val ticksPerSlot: Int get() = TICKS_PER_BAR / slots
}

/** Every pattern the app offers. */
object RhythmPatterns {

    private fun down(tick: Int, gain: Float = 0.85f) = PatternEvent.Strum(tick, down = true, gain = gain)
    private fun up(tick: Int) = PatternEvent.Strum(tick, down = false, gain = 0.6f)
    private fun pick(tick: Int, vararg strings: Int, gain: Float = 0.8f) = PatternEvent.Pick(tick, strings.toList(), gain)

    /** One strum per bar, left to ring. Used before you've picked a rhythm. */
    val RING = RhythmPattern(
        "ring", "Let it ring", PlayStyle.STRUM, "One strum at the start of each bar.", 8,
        listOf(down(0, 1f)),
    )

    val all: List<RhythmPattern> = listOf(
        // --- Strumming. Eighth-note grid: beat 1 is tick 0, its "&" is tick 6, beat 2 is tick 12, and so on.
        RhythmPattern(
            "strum-downs", "All downs", PlayStyle.STRUM,
            "A down strum on every beat. Steady and simple, a good place to start.", 8,
            listOf(down(0, 1f), down(12), down(24), down(36)),
            suits = setOf(Feel.EPIC),
        ),
        RhythmPattern(
            "strum-folk", "Down down-up up-down-up", PlayStyle.STRUM,
            "The campfire strum. It misses the down on beat 3, which gives it the bounce.", 8,
            listOf(down(0, 1f), down(12), up(18), up(30), down(36), up(42)),
            suits = setOf(Feel.UPLIFTING),
        ),
        RhythmPattern(
            "strum-ballad", "Ballad", PlayStyle.STRUM,
            "A big strum to start, room to breathe, then a few strums to push into the next bar.", 8,
            listOf(down(0, 1f), down(24), up(30), down(36)),
            suits = setOf(Feel.SAD, Feel.EPIC),
        ),
        // Triplet grid: each beat splits into three, so the "&" falls two-thirds of the way through (tick 8 after beat 1).
        RhythmPattern(
            "strum-shuffle", "Shuffle", PlayStyle.STRUM,
            "Long-short, long-short. The swung feel of the blues: each up strum lands late.", 12,
            listOf(down(0, 1f), up(8), down(12), up(20), down(24, 0.95f), up(32), down(36), up(44)),
            suits = setOf(Feel.BLUESY),
        ),

        // --- Fingerpicking.
        RhythmPattern(
            "pick-sparse", "One string per beat", PlayStyle.FINGERPICK,
            "Bass note, then three strings up, one per beat. Slow and easy to play.", 8,
            listOf(pick(0, 0, gain = 0.95f), pick(12, 2), pick(24, 3), pick(36, 4)),
            suits = setOf(Feel.SAD),
        ),
        RhythmPattern(
            "pick-rolling", "Rolling arpeggio", PlayStyle.FINGERPICK,
            "Bass, then up the strings and back down, on every eighth note. Smooth and flowing.", 8,
            listOf(pick(0, 0, gain = 0.95f), pick(6, 2), pick(12, 3), pick(18, 4), pick(24, 3), pick(30, 2), pick(36, 3), pick(42, 4)),
            suits = setOf(Feel.SAD, Feel.EPIC),
        ),
        RhythmPattern(
            "pick-travis", "Travis picking", PlayStyle.FINGERPICK,
            "The thumb alternates between two bass strings on every beat while the fingers fill the gaps. Busy and bouncy.", 8,
            listOf(
                pick(0, 0, 4, gain = 0.95f), pick(6, 3), pick(12, 1), pick(18, 4),
                pick(24, 0), pick(30, 3), pick(36, 1), pick(42, 2),
            ),
            suits = setOf(Feel.UPLIFTING, Feel.BLUESY),
        ),
        RhythmPattern(
            "pick-pinch", "Bass and pinch", PlayStyle.FINGERPICK,
            "Bass and top string together (a pinch) on beats 1 and 3, with the middle strings in between.", 8,
            listOf(
                pick(0, 0, 4, gain = 0.95f), pick(6, 2), pick(12, 3), pick(18, 2),
                pick(24, 1, 4), pick(30, 2), pick(36, 3), pick(42, 2),
            ),
            suits = setOf(Feel.UPLIFTING, Feel.EPIC),
        ),
    )

    fun forStyle(style: PlayStyle) = all.filter { it.style == style }

    fun byId(id: String?): RhythmPattern? = all.firstOrNull { it.id == id }
}
