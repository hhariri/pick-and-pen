package com.hadihariri.pickandpen.audio

import com.hadihariri.pickandpen.resources.Res

/**
 * The guitar samples, read from composeResources/files/guitar. Android, desktop and the web
 * all bundle them this way. The native iOS app copies the same files into its app bundle instead.
 */
val ComposeSampleFiles = SampleFiles { path -> Res.readBytes("files/$path") }
