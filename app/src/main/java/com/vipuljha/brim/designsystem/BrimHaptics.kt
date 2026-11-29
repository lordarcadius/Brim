package com.vipuljha.brim.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/** The haptic moments in DESIGN.md §5. They follow the system's touch-feedback setting. */
@Stable
class BrimHaptics(private val feedback: HapticFeedback) {
    /** A drink logged, a delete or erase confirmed, a permission granted. */
    fun confirm() = feedback.performHapticFeedback(HapticFeedbackType.Confirm)

    /** A permission still denied, or an action that failed. */
    fun reject() = feedback.performHapticFeedback(HapticFeedbackType.Reject)

    /** A chip, segment or day chosen, or Undo. */
    fun tick() = feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)

    fun toggle(on: Boolean) =
        feedback.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
}

@Composable
fun rememberHaptics(): BrimHaptics {
    val feedback = LocalHapticFeedback.current
    return remember(feedback) { BrimHaptics(feedback) }
}
