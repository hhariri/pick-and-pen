package com.hadihariri.pickandpen.song

import kotlinx.serialization.Serializable

/** The parts a song is made of. Each one plays either the verse chords or the chorus chords. */
@Serializable
enum class SectionType(val label: String, val usesChorusChords: Boolean) {
    INTRO("Intro", usesChorusChords = false),
    VERSE("Verse", usesChorusChords = false),
    CHORUS("Chorus", usesChorusChords = true),
    SOLO("Solo", usesChorusChords = false),
    OUTRO("Outro", usesChorusChords = true),
}

/**
 * One block in the song's layout. The [id] tells two verses apart, so Compose can follow
 * each block when you drag them around.
 */
@Serializable
data class Section(val id: Int, val type: SectionType)
