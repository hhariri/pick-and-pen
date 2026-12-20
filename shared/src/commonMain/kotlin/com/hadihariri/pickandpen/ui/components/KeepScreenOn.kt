package com.hadihariri.pickandpen.ui.components

import androidx.compose.runtime.Composable

/**
 * Keeps the screen from going to sleep while [on] is true, so it doesn't go dark while you're
 * playing along with both hands on the guitar. Phones need this; desktops and browsers don't.
 */
@Composable
expect fun KeepScreenOn(on: Boolean)
