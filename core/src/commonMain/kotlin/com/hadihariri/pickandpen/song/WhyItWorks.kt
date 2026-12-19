package com.hadihariri.pickandpen.song

import com.hadihariri.pickandpen.theory.Chord
import com.hadihariri.pickandpen.theory.ChordQuality
import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.theory.Mode
import com.hadihariri.pickandpen.theory.RomanNumeral
import com.hadihariri.pickandpen.theory.diatonicChords

/** One chord of your song, and why it belongs there. */
data class ChordExplained(
    val numeral: String,
    val chord: Chord,
    /** A one or two word job title, e.g. "Home" or "Pulls home". */
    val role: String,
    val why: String,
    val inKey: Boolean,
    val sections: List<String>,
)

/**
 * Explains a song's chords in plain words: what job each one does, and what it has in common
 * with the home chord. Shared notes are the real reason chords sound good together, and the circle
 * of fifths is a map of exactly that: neighbours on the wheel share the most notes.
 */
object WhyItWorks {

    fun explain(song: SongDraft): List<ChordExplained> {
        val key = song.key ?: return emptyList()
        val verse = song.progression?.bars.orEmpty()
        val chorus = song.chorus?.bars.orEmpty()
        // The home chord as the song plays it (A7 in a blues), or the plain I / i if the song never uses it.
        val homeText = (verse + chorus).firstOrNull { it.removeSuffix("7") in setOf("I", "i") }
            ?: if (key.mode == Mode.MAJOR) "I" else "i"
        val home = RomanNumeral.parse(homeText).chordIn(key)
        return (verse + chorus).distinct().map { text ->
            val numeral = RomanNumeral.parse(text)
            val chord = numeral.chordIn(key)
            val (role, why) = describe(text, chord, home, key)
            ChordExplained(
                numeral = text,
                chord = chord,
                role = role,
                why = why,
                inKey = isInKey(chord, key),
                sections = buildList {
                    if (text in verse) add("Verse")
                    if (text in chorus) add("Chorus")
                },
            )
        }
    }

    fun summary(song: SongDraft): String {
        val key = song.key ?: return ""
        val chords = explain(song)
        val outside = chords.filterNot { it.inKey }
        val bluesSevenths = chords.count { it.chord.quality == ChordQuality.DOMINANT7 && !it.numeral.startsWith("V") } > 0
        val blues = if (bluesSevenths) " The 7ths on top add notes from outside the key, and that's what makes it sound bluesy." else ""
        return when {
            outside.isEmpty() ->
                "Your song uses ${chords.size} chords, and every one of them comes from ${key.name}. " +
                    "Chords from one key share notes, so moving between them sounds smooth." + blues
            else ->
                "Your song uses ${chords.size} chords. ${chords.size - outside.size} come from ${key.name}, and " +
                    "${outside.joinToString(" and ") { it.chord.symbol }} ${if (outside.size == 1) "is" else "are"} " +
                    "borrowed from outside it for extra colour or pull. Borrowing is normal; the ones below say why." + blues
        }
    }

    /** True when the chord's triad (ignoring any 7th) is one of the key's own seven chords. */
    fun isInKey(chord: Chord, key: Key): Boolean = key.diatonicChords().any { diatonic ->
        diatonic.chord.root.pitchClass == chord.root.pitchClass &&
            diatonic.chord.quality.third == chord.quality.third &&
            diatonic.chord.quality.fifth == chord.quality.fifth
    }

    private fun describe(text: String, chord: Chord, home: Chord, key: Key): Pair<String, String> {
        val base = text.removeSuffix("7")
        val shared = home.notes.map { it.pitchClass }.toSet().let { homePcs ->
            chord.notes.filter { it.pitchClass in homePcs }.map { it.name }
        }
        val sharedText = when (shared.size) {
            0 -> "no notes"
            1 -> shared.single()
            else -> shared.dropLast(1).joinToString(", ") + " and " + shared.last()
        }
        val h = home.symbol
        val minorKey = key.mode == Mode.MINOR

        val (role, why) = when (base) {
            "I", "i" -> "Home" to
                "Your key's own chord. The song feels settled here, which is why songs so often start and end on it."
            "V" -> "Pulls home" to buildString {
                append("One step clockwise from home on the circle. It holds ${chord.notes[1].name}, just a half step under ${home.root.name}, ")
                append("and that note wants to rise to it. That pull is what makes V lead home.")
                if (minorKey) append(" In a minor key that pull is borrowed: the key's own v is minor and pulls much less.")
            }
            "v" -> "Gentle pull" to
                "One step clockwise from home. In a minor key it's a minor chord, so it leans home softly instead of pulling."
            "IV", "iv" -> "Step away" to
                "One step anticlockwise from home. It shares $sharedText with $h, so moving there feels like a step, not a jump."
            "vi" -> "Sad twin" to
                "Home's relative minor: it sits right inside $h on the circle and shares $sharedText with it. Same place, darker colour."
            "bIII" -> "Bright twin" to
                "Home's relative major: it sits right outside $h on the circle and shares $sharedText with it. Same place, brighter mood."
            "bVI" -> "Lift" to
                "A neighbour on the circle that shares $sharedText with $h. In a minor song it's the warm, big-sounding lift."
            "bVII" -> if (minorKey) {
                "Turnaround" to "A whole step below home and a neighbour on the circle. Climbing from it back up to $h feels natural."
            } else {
                "Borrowed" to "Not in the key: it's borrowed from the minor side. Rock songs love it, because it sounds strong without the polite pull of V."
            }
            "ii" -> "Sets up V" to
                "A softer stand-in for IV. It usually moves on to V, which then leads home."
            "iii" -> "Colour" to
                "Shares $sharedText with $h, so it can stand in for home with a more wistful colour."
            "ii°", "vii°" -> "Tension" to
                "The one chord that isn't on the circle. It's unstable and wants to move on, usually to V or straight home."
            else -> "Colour" to "Brings in a colour from outside the key. It shares $sharedText with $h."
        }

        val seventh = chord.notes.getOrNull(3)?.name
        val extra = when {
            chord.quality != ChordQuality.DOMINANT7 || seventh == null -> ""
            base == "V" -> " The 7th ($seventh) adds even more pull."
            else -> " The added 7th ($seventh) isn't in the key, and that rub is the blues sound."
        }
        return role to why + extra
    }
}
