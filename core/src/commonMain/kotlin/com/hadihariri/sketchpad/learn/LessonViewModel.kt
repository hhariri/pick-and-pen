package com.hadihariri.sketchpad.learn

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hadihariri.sketchpad.storage.LearningRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LessonState(
    val lesson: Lesson,
    val stepIndex: Int = 0,
    /** The option picked in a Listen or Guess step. */
    val choice: Int? = null,
    /** The shape being built in a Build step. */
    val frets: List<Int?> = emptyList(),
    /** The result of the last Check, cleared as soon as you change the shape. */
    val check: ChordCheck? = null,
    val hintShown: Boolean = false,
    val finished: Boolean = false,
) {
    val step: LessonStep get() = lesson.steps[stepIndex]
    val stepNumber: Int get() = stepIndex + 1
    val totalSteps: Int get() = lesson.steps.size
    val isLastStep: Boolean get() = stepIndex == lesson.steps.lastIndex

    /** The shape on the chart right now, for Build steps. */
    val shape: ChordShape? get() = (step as? LessonStep.Build)?.let { ChordShape(it.target, frets) }

    val canContinue: Boolean
        get() = when (val s = step) {
            is LessonStep.Listen -> choice != null
            is LessonStep.Guess -> choice == s.answer
            is LessonStep.Build -> check == ChordCheck.Correct
            is LessonStep.Rule, is LessonStep.UseIt -> true
        }
}

/**
 * Walks through one lesson. Like FlowViewModel, the screen only calls these functions and watches [state],
 * so the Compose screens and the SwiftUI ones can share it.
 */
class LessonViewModel(
    lesson: Lesson,
    private val progress: LearningRepository? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(enter(LessonState(lesson), 0))
    val state: StateFlow<LessonState> = _state.asStateFlow()

    /** Pick an option. In a Guess step a wrong pick stays visible, so you can hear it and try again. */
    fun choose(option: Int) = _state.update { it.copy(choice = option) }

    /**
     * Tap on the chart. [fret] 0 means the space above the nut: it toggles between open and muted.
     * Any other fret puts a finger there, or takes it off (back to open) if one is already there.
     */
    fun tap(string: Int, fret: Int) = _state.update { s ->
        if (s.step !is LessonStep.Build) return@update s
        val current = s.frets[string]
        val next = when {
            fret == 0 -> if (current == null) 0 else if (current == 0) null else 0
            current == fret -> 0
            else -> fret
        }
        s.copy(frets = s.frets.toMutableList().also { it[string] = next }, check = null)
    }

    fun check() = _state.update { s ->
        val build = s.step as? LessonStep.Build ?: return@update s
        s.copy(check = ChordCheck.of(build.target, s.frets))
    }

    fun showHint() = _state.update { it.copy(hintShown = true) }

    /** Start the current Build step again from its starting shape. */
    fun reset() = _state.update { enter(it, it.stepIndex) }

    fun next() {
        val s = _state.value
        if (!s.canContinue) return
        if (s.isLastStep) {
            _state.value = s.copy(finished = true)
            progress?.let { repo -> viewModelScope.launch { repo.markDone(s.lesson.id) } }
        } else {
            _state.value = enter(s, s.stepIndex + 1)
        }
    }

    fun back() {
        val s = _state.value
        if (s.stepIndex > 0) _state.value = enter(s, s.stepIndex - 1)
    }

    private fun enter(state: LessonState, index: Int): LessonState {
        val step = state.lesson.steps[index]
        return state.copy(
            stepIndex = index,
            choice = null,
            check = null,
            hintShown = false,
            frets = (step as? LessonStep.Build)?.start?.frets ?: emptyList(),
        )
    }
}
