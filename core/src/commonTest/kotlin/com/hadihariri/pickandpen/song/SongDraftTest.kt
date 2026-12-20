package com.hadihariri.pickandpen.song

import com.hadihariri.pickandpen.flow.FlowState
import com.hadihariri.pickandpen.flow.Step
import com.hadihariri.pickandpen.storage.SongRepository
import com.hadihariri.pickandpen.theory.Key
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SongDraftTest {
    private val feel = Feel.SAD
    private val verse = StarterProgressions.forFeel(feel).first() // i bVI bIII bVII
    private val chorus = ChorusSuggestions.forVerse(verse, feel).first()

    @Test
    fun `a part repeats its chords to fill its bars`() {
        val song = SongDraft(feel = feel, key = feel.key, parts = listOf(Part(0, SectionType.VERSE, verse, bars = 12)), order = listOf(OrderEntry(0)))
        val one = verse.chordsIn(feel.key)
        assertEquals(one + one + one, song.allChords())
        assertEquals(listOf(12), song.barsPerSection())
    }

    @Test
    fun `one block can be longer than its part`() {
        val song = SongDraft(
            feel = feel, key = feel.key,
            parts = listOf(Part(0, SectionType.VERSE, verse, 4), Part(1, SectionType.CHORUS, chorus, 4)),
            order = listOf(OrderEntry(0, key = 0), OrderEntry(1, key = 1), OrderEntry(0, barsOverride = 8, key = 2)),
        )
        assertEquals(listOf(4, 4, 8), song.barsPerSection())
        assertEquals(16, song.allChords().size)
        assertEquals(verse.chordsIn(feel.key).first(), song.allChords()[12])
        assertEquals(listOf(SectionType.VERSE, SectionType.CHORUS, SectionType.VERSE), song.layout.map { it.type })
    }

    @Test
    fun `part lengths must be whole rounds`() {
        assertTrue(Part.isWholeRounds(8, verse))
        assertTrue(!Part.isWholeRounds(6, verse))
        assertTrue(!Part.isWholeRounds(0, verse))
        assertFailsWith<IllegalArgumentException> { Part(0, SectionType.VERSE, verse, bars = 6) }
        assertEquals(2, Part(0, SectionType.VERSE, verse, bars = 8).rounds)
    }

    @Test
    fun `a loop on its own needs no chorus`() {
        val song = SongDraft(feel = feel, key = feel.key, parts = listOf(Part(0, SectionType.VERSE, verse)), order = listOf(OrderEntry(0)))
        assertNull(song.chorus)
        assertEquals(4, song.allChords().size)
        assertTrue(FlowState(Step.STRUCTURE, song).canGoNext)
    }

    private fun oldJson(withChorus: Boolean): String {
        val json = SongRepository.json
        val chorusJson = if (withChorus) "\"chorus\":${json.encodeToString(Progression.serializer(), chorus)}," else ""
        val keyJson = json.encodeToString(Key.serializer(), feel.key)
        val verseJson = json.encodeToString(Progression.serializer(), verse)
        return """
        {"step":"PLAY","song":{"feel":"SAD","key":$keyJson,"tempo":72,
         "progression":$verseJson,
         $chorusJson
         "layout":[{"id":0,"type":"INTRO"},{"id":1,"type":"VERSE"},{"id":2,"type":"CHORUS"},{"id":3,"type":"VERSE"},{"id":4,"type":"CHORUS"},{"id":5,"type":"OUTRO"}],
         "style":"STRUM","rhythmId":"${RhythmPatterns.forStyle(PlayStyle.STRUM).first().id}"}}
        """.trimIndent()
    }

    @Test
    fun `an old save with a chorus loads into parts`() {
        val state = SongRepository.json.decodeFromString(FlowState.serializer(), oldJson(withChorus = true))
        val song = state.song
        assertEquals(Step.PLAY, state.step)
        assertEquals(72, song.tempo)
        assertEquals(verse.bars, song.loop?.progression?.bars)
        assertEquals(chorus.bars, song.chorus?.bars)
        assertEquals(
            listOf(SectionType.INTRO, SectionType.VERSE, SectionType.CHORUS, SectionType.VERSE, SectionType.CHORUS, SectionType.OUTRO),
            song.layout.map { it.type },
        )
        // Intro played the verse chords and outro the chorus chords; they still do.
        assertEquals(verse.bars, song.parts.first { it.type == SectionType.INTRO }.progression.bars)
        assertEquals(chorus.bars, song.parts.first { it.type == SectionType.OUTRO }.progression.bars)
        assertEquals(24, song.allChords().size)
    }

    @Test
    fun `an old save without a chorus plays its chorus sections as verses`() {
        val song = SongRepository.json.decodeFromString(FlowState.serializer(), oldJson(withChorus = false)).song
        assertNull(song.chorus)
        assertTrue(song.parts.none { it.type == SectionType.CHORUS })
        assertEquals(
            listOf(SectionType.INTRO, SectionType.VERSE, SectionType.VERSE, SectionType.VERSE, SectionType.VERSE, SectionType.OUTRO),
            song.layout.map { it.type },
        )
        assertEquals(verse.bars, song.parts.first { it.type == SectionType.OUTRO }.progression.bars)
    }

    @Test
    fun `the new shape survives a round trip and writes no old fields`() {
        val song = SongDraft.legacy(feel = feel, key = feel.key, progression = verse, chorus = chorus)
            .let { it.copy(parts = it.parts.map { p -> if (p.type == SectionType.VERSE) p.copy(bars = 8) else p }, practice = PracticeIdea.FILL) }
        val text = SongRepository.json.encodeToString(SongDraft.serializer(), song)
        assertTrue("\"layout\"" !in text && "\"progression\":{" !in text.substringBefore("\"parts\""))
        assertEquals(song, SongRepository.json.decodeFromString(SongDraft.serializer(), text))
    }
}
