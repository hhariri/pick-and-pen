package com.hadihariri.pickandpen.audio

import com.hadihariri.pickandpen.settings.GuitarSound
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertTrue

class SampleSetsTest {
    @Test
    fun `every guitar sound has every note`() = runBlocking {
        for (sound in GuitarSound.entries) {
            val sampler = GuitarSampler.load(sound.folder, ComposeSampleFiles)
            for (midi in GuitarSampler.LOWEST..GuitarSampler.HIGHEST) {
                assertTrue(sampler.note(midi).size > GuitarSampler.SAMPLE_RATE, "${sound.name} $midi")
            }
        }
    }
}
