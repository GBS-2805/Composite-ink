package com.example.inkstudio.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/** True while Settings > Editing > Haptics is on. Provided at the app root. */
val LocalHapticsEnabled = staticCompositionLocalOf { true }

/**
 * Haptic feedback that stays silent while the Haptics pref is off, so every
 * tick in the editor follows one setting.
 */
@Composable
fun rememberGatedHaptic(): HapticFeedback {
    val inner = LocalHapticFeedback.current
    val enabled = LocalHapticsEnabled.current
    return remember(inner, enabled) {
        object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                if (enabled) inner.performHapticFeedback(hapticFeedbackType)
            }
        }
    }
}
