package com.hadihariri.pickandpen.song

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChorusSuggestionsTest {
    private fun everyVerse() = Feel.entries.flatMap { feel -> StarterProgressions.forFeel(feel).map { feel to it } }

    @Test
    fun `no two cards for a verse say the same thing`() {
        everyVerse().forEach { (feel, verse) ->
            val whys = ChorusSuggestions.forVerse(verse, feel).map { it.why }
            assertEquals(whys.size, whys.distinct().size, "${feel.name} ${verse.name}: $whys")
        }
    }

    @Test
    fun `a sentence every card would share is said once above them`() {
        everyVerse().forEach { (feel, verse) ->
            val cards = ChorusSuggestions.forVerse(verse, feel)
            val sentences = cards.map { it.why.split(". ").map { s -> s.trimEnd('.') }.toSet() }
            val shared = sentences.reduce { a, b -> a intersect b }
            assertTrue(shared.isEmpty(), "${feel.name} ${verse.name} repeats: $shared")
            ChorusSuggestions.intro(verse, feel)?.let { intro -> assertTrue(cards.none { intro in it.why }) }
        }
    }
}
