package com.hadihariri.pickandpen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hadihariri.pickandpen.settings.GuitarSound
import com.hadihariri.pickandpen.settings.Handedness
import com.hadihariri.pickandpen.settings.Settings
import com.hadihariri.pickandpen.settings.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {

    /**
     * stateIn turns the repository's Flow into a StateFlow, which always has a current value
     * for the UI to show. WhileSubscribed(5000) stops reading the file 5 seconds after
     * nobody is watching (the delay means a quick screen rotation doesn't restart it).
     */
    val settings: StateFlow<Settings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Settings())

    fun setHandedness(handedness: Handedness) {
        viewModelScope.launch { repository.setHandedness(handedness) }
    }

    fun setGuitarSound(sound: GuitarSound) {
        viewModelScope.launch { repository.setGuitarSound(sound) }
    }

    fun setPlaybackSpeed(speed: PlaybackSpeed) {
        viewModelScope.launch { repository.setPlaybackSpeed(speed) }
    }

    fun setAimWindow(window: AimWindow) {
        viewModelScope.launch { repository.setAimWindow(window) }
    }

    fun setFillMode(mode: FillMode) {
        viewModelScope.launch { repository.setFillMode(mode) }
    }

    fun setShowNextChord(show: Boolean) {
        viewModelScope.launch { repository.setShowNextChord(show) }
    }
}
