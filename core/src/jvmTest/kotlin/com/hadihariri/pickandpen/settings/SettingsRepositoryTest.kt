package com.hadihariri.pickandpen.settings

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsRepositoryTest {
    @Test
    fun `handedness defaults to right and is saved`() = runBlocking {
        val file = File.createTempFile("settings", ".preferences_pb").apply { delete() }
        val repo = com.hadihariri.pickandpen.storage.AppStorage.create(file.absolutePath).settings

        assertEquals(Handedness.RIGHT, repo.settings.first().handedness)
        repo.setHandedness(Handedness.LEFT)
        assertEquals(Handedness.LEFT, repo.settings.first().handedness)
        assertEquals(GuitarSound.WARM, repo.settings.first().guitarSound)
        repo.setGuitarSound(GuitarSound.FULL)
        assertEquals(GuitarSound.FULL, repo.settings.first().guitarSound)
        assertEquals(Handedness.LEFT, repo.settings.first().handedness)
        assertEquals(AimWindow.LAST_BEAT, repo.settings.first().aimWindow)
        repo.setAimWindow(AimWindow.LAST_BAR)
        assertEquals(AimWindow.LAST_BAR, repo.settings.first().aimWindow)
        assertEquals(FillMode.BEAT_FOUR, repo.settings.first().fillMode)
        repo.setFillMode(FillMode.FOURTH_BAR)
        assertEquals(FillMode.FOURTH_BAR, repo.settings.first().fillMode)
        file.delete()
        Unit
    }
}

class SettingsViewModelTest {
    @Test
    fun `view model picks up a saved setting`() = runBlocking {
        val file = File.createTempFile("settings-vm", ".preferences_pb").apply { delete() }
        val repo = com.hadihariri.pickandpen.storage.AppStorage.create(file.absolutePath).settings
        repo.setHandedness(Handedness.LEFT)
        val vm = com.hadihariri.pickandpen.settings.SettingsViewModel(repo)
        val seen = kotlinx.coroutines.withTimeout(5_000) { vm.settings.first { it.handedness == Handedness.LEFT } }
        assertEquals(Handedness.LEFT, seen.handedness)
        file.delete()
        Unit
    }
}
