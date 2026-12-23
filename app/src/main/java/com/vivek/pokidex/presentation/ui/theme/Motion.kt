package com.vivek.pokidex.presentation.ui.theme

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode

object Motion {
    const val OPENING_MS = 700
    const val SCAN_MS = 650
    const val TYPEWRITER_CAP_MS = 1200L
    const val CHIP_POP_MS = 250
    const val CHIP_STAGGER_MS = 60
    const val STAT_FILL_MS = 600
    const val LENS_PULSE_MS = 1000
    const val NAV_MS = 300
}

/** False when the user set "Animator duration scale" to off; always true in previews. */
@Composable
fun rememberAnimationsEnabled(): Boolean {
    val inspection = LocalInspectionMode.current
    val context = LocalContext.current
    return remember(context, inspection) {
        inspection || Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) > 0f
    }
}
