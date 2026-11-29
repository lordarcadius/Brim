package com.vipuljha.brim.ui

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.layout.ContentScale
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.vipuljha.brim.designsystem.theme.BrimTheme

/** Provided by the navigation shell, so screens can share elements across a push. */
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/**
 * A title that grows from a Settings row into the pushed screen's large title, and back
 * (DESIGN.md N4). Does nothing outside navigation or with reduced motion.
 */
fun Modifier.sharedTitle(key: String): Modifier = composed {
    val shared = LocalSharedTransitionScope.current
    if (shared == null || BrimTheme.reducedMotion) return@composed Modifier
    val motion = BrimTheme.motion
    val visibility = LocalNavAnimatedContentScope.current
    with(shared) {
        Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState("title-$key"),
            animatedVisibilityScope = visibility,
            enter = fadeIn(motion.effects.spec()),
            exit = fadeOut(motion.effects.spec()),
            boundsTransform = { _, _ -> motion.spatial.spec() },
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Fit, Alignment.CenterStart)
        )
    }
}
