package com.hadihariri.pickandpen.ui.circle

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.hadihariri.pickandpen.theory.Key
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HitTestTest {
    private val size = Size(1000f, 1000f) // centre at (500, 500), radius 500

    @Test
    fun `top of the outer ring is C major`() = assertEquals(Key.major("C"), hitTest(Offset(500f, 20f), size))

    @Test
    fun `right of the inner ring is F sharp minor`() = assertEquals(Key.minor("F#"), hitTest(Offset(760f, 500f), size))

    @Test
    fun `bottom of the outer ring is F sharp major`() = assertEquals(Key.major("F#"), hitTest(Offset(500f, 980f), size))

    @Test
    fun `centre and corners are not keys`() {
        assertNull(hitTest(Offset(500f, 500f), size))
        assertNull(hitTest(Offset(5f, 5f), size))
    }
}
