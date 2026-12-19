package com.hadihariri.pickandpen.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.hadihariri.pickandpen.about.About
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.components.GlassPanel
import com.hadihariri.pickandpen.ui.components.PillButton
import com.hadihariri.pickandpen.ui.components.SectionLabel
import com.hadihariri.pickandpen.ui.components.SimpleScreen

/** About: what the app is, where the source lives, and the credits and licences. Opened from Settings. */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val uri = LocalUriHandler.current
    var showLicences by remember { mutableStateOf(false) }
    SimpleScreen(title = "About", onBack = onBack) {
        GlassPanel {
            Text(About.TITLE, style = MaterialTheme.typography.titleLarge, color = PickAndPenColours.text)
            Text("Version ${About.VERSION} · ${About.BY}", style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.subtleText)
            Spacer(Modifier.height(8.dp))
            Text(About.BLURB, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text)
        }
        Spacer(Modifier.height(14.dp))
        GlassPanel {
            SectionLabel(About.SOURCE_TITLE)
            Spacer(Modifier.height(6.dp))
            Text(About.SOURCE_TEXT, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.subtleText)
            Spacer(Modifier.height(8.dp))
            Link(About.SOURCE_LINK) { uri.openUri(About.SOURCE_URL) }
        }
        Spacer(Modifier.height(14.dp))
        GlassPanel {
            SectionLabel(About.CREDITS_TITLE)
            About.credits.forEach { c ->
                Column(Modifier.padding(top = 10.dp)) {
                    Text(c.name, style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.text)
                    Text(c.detail, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.subtleText)
                    Link(c.licence) { uri.openUri(c.url) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Link("midi-js-soundfonts") { uri.openUri(About.SOUNDS_URL) }
            Spacer(Modifier.height(6.dp))
            Text(About.SAMPLES_NOTE, style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.subtleText)
        }
        Spacer(Modifier.height(14.dp))
        GlassPanel {
            SectionLabel(About.LICENCES_TITLE)
            Spacer(Modifier.height(8.dp))
            PillButton(if (showLicences) About.HIDE_LICENCES else About.SHOW_LICENCES, onClick = { showLicences = !showLicences })
            if (showLicences) {
                listOf(About.APACHE_TITLE to About.APACHE, About.OFL_TITLE to About.OFL).forEach { (title, text) ->
                    Spacer(Modifier.height(14.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.text)
                    Spacer(Modifier.height(6.dp))
                    Text(text, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = PickAndPenColours.subtleText)
                }
            }
        }
    }
}

@Composable
private fun Link(text: String, onClick: () -> Unit) =
    Text(text, style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.Underline), color = PickAndPenColours.text,
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick).padding(vertical = 4.dp))
