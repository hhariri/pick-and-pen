package com.hadihariri.pickandpen.ui.components

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.hadihariri.pickandpen.ui.PickAndPenColours

/**
 * The template every guided step uses:
 *
 *   STEP 1 OF 6                Why?  (cog)
 *   ▬▬ ▬▬ ▬▬ ▬▬ ▬▬ ▬▬
 *   Big title
 *   One-line explanation
 *   ...the step's own content...
 *   Back           [ Next: ... → ]
 *
 * Each step only supplies its title, subtitle and content. The chrome around it stays put.
 */
@Composable
fun StepScaffold(
    /** Null past the guided steps: the header then names the song instead of counting steps. */
    stepNumber: Int?,
    totalSteps: Int,
    title: String,
    subtitle: String,
    nextLabel: String?,
    nextEnabled: Boolean,
    onNext: () -> Unit,
    backEnabled: Boolean,
    onBack: () -> Unit,
    onWhy: () -> Unit,
    onSettings: () -> Unit,
    onHome: (() -> Unit)? = null,
    /** Shows a ↺ button that starts a new song. The caller asks before clearing anything. */
    onStartOver: (() -> Unit)? = null,
    /** The song's name, shown as "Compose · name" past the guided steps. */
    songName: String = "",
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(PickAndPenColours.backdrop)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp),
    ) {
        // Header
        Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onHome != null) {
                Box(Modifier.semantics { contentDescription = "Your songs" }) {
                    CircleButton(onClick = onHome, size = 36.dp) { if (stepNumber == null) BackIcon() else CloseIcon() }
                }
                Spacer(Modifier.width(12.dp))
            }
            SectionLabel(if (stepNumber == null) "Compose · $songName" else "Step $stepNumber of $totalSteps", Modifier.weight(1f))
            Text(
                "Why?",
                Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onWhy).padding(horizontal = 10.dp, vertical = 6.dp),
                style = MaterialTheme.typography.titleMedium,
                color = PickAndPenColours.subtleText,
            )
            Spacer(Modifier.width(8.dp))
            if (onStartOver != null) {
                Box(Modifier.semantics { contentDescription = "Start a new song" }) {
                    CircleButton(onClick = onStartOver, size = 36.dp) { RestartIcon() }
                }
                Spacer(Modifier.width(8.dp))
            }
            CircleButton(onClick = onSettings, size = 36.dp) { GearIcon() }
        }
        if (stepNumber != null) {
            Spacer(Modifier.height(12.dp))
            StepProgress(stepNumber, totalSteps)
        }

        // Scrolling middle
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = 22.dp, bottom = 16.dp),
        ) {
            Text(title, style = MaterialTheme.typography.displaySmall, color = PickAndPenColours.text)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.subtleText)
            Spacer(Modifier.height(20.dp))
            content()
        }

        // Footer
        Row(Modifier.padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Back",
                Modifier
                    .clip(CircleShape)
                    .clickable(enabled = backEnabled, role = Role.Button, onClick = onBack)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                style = MaterialTheme.typography.labelLarge,
                color = if (backEnabled) PickAndPenColours.subtleText else PickAndPenColours.disabledText,
            )
            Spacer(Modifier.width(8.dp))
            if (nextLabel != null) {
                PrimaryButton("$nextLabel  →", onClick = onNext, enabled = nextEnabled, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Six little bars; the ones you've reached are lit. */
@Composable
private fun StepProgress(current: Int, total: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(total) { i ->
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(if (i < current) PickAndPenColours.accent else PickAndPenColours.faint),
            )
        }
    }
}

/**
 * Plain screens outside the flow (Settings, the circle of fifths): backdrop, back button and title.
 */
@Composable
fun SimpleScreen(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(PickAndPenColours.backdrop)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp),
    ) {
        Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(onClick = onBack, size = 36.dp) { BackIcon() }
            Spacer(Modifier.width(14.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, color = PickAndPenColours.text)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 20.dp, bottom = 16.dp),
            content = content,
        )
    }
}
