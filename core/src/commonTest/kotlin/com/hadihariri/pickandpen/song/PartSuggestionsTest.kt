package com.hadihariri.pickandpen.song

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PartSuggestionsTest {
    @Test
    fun `every part type gets three suggestions with a reason, in every feel`() {
        for (feel in Feel.entries) {
            for (verse in StarterProgressions.forFeel(feel)) {
                for (type in PartSuggestions.ADDABLE) {
                    val ideas = PartSuggestions.forPart(type, verse, feel, PartSuggestions.isMinor(feel.key.mode))
                    assertEquals(3, ideas.size, "$feel $type")
                    ideas.forEach { idea ->
                        assertTrue(idea.why.isNotBlank(), "$feel $type ${idea.name}")
                        assertTrue(idea.chordsIn(feel.key).isNotEmpty())
                    }
                }
            }
        }
    }

    @Test
    fun `outros end at home`() {
        val verse = StarterProgressions.forFeel(Feel.SAD).first()
        PartSuggestions.forPart(SectionType.OUTRO, verse, Feel.SAD, minor = true).forEach {
            assertEquals("i", it.bars.last())
        }
    }

    @Test
    fun `lengths read in rounds`() {
        assertEquals("4 chords, round twice", PartSuggestions.lengthText(8, 4))
        assertEquals("4 chords, once", PartSuggestions.lengthText(4, 4))
        assertEquals("2 chords, round 3 times", PartSuggestions.lengthText(6, 2))
    }
}
