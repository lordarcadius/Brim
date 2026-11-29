package com.vipuljha.brim.designsystem.components

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.vipuljha.brim.designsystem.icons.BrimIcons
import com.vipuljha.brim.designsystem.theme.BrimElevation
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.designsystem.theme.brimShadow
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

/**
 * A bottom sheet over a scrim (DESIGN.md §3.16, S1–S3). Show it by composing it; it animates in,
 * and calls [onDismiss] after animating out (drag down, scrim tap, close or Back).
 */
@Composable
fun BrimModalSheet(
    onDismiss: () -> Unit,
    title: String,
    closeLabel: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit
) {
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    DisposableEffect(Unit) {
        OpenSheets.count++
        onDispose { OpenSheets.count-- }
    }
    val dismiss = { visible.targetState = false }
    LaunchedEffect(visible.currentState, visible.targetState) {
        if (!visible.targetState && !visible.currentState && visible.isIdle) onDismiss()
    }
    Dialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        SheetLayer(visible, dismiss, title, subtitle, closeLabel, modifier, content)
    }
}

@Composable
private fun SheetLayer(
    visible: MutableTransitionState<Boolean>,
    dismiss: () -> Unit,
    title: String,
    subtitle: String?,
    closeLabel: String,
    modifier: Modifier,
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit
) {
    val colors = BrimTheme.colors
    val motion = BrimTheme.motion
    val reduced = BrimTheme.reducedMotion
    val scope = rememberCoroutineScope()
    val drag = remember { Animatable(0f) }
    val back = remember { Animatable(0f) }
    // One transition drives the scrim and the sheet. A transition state can't be shared, and when it
    // was, the exit never reported finished, so the dialog window stayed up and swallowed touches.
    val transition = rememberTransition(visible, label = "sheet")
    // The dialog window's own dim and animations would sit on top of ours. Its dim stays until the
    // window goes away, which showed as a dark flash after the sheet had already closed.
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect {
        window?.setDimAmount(0f)
        window?.setWindowAnimations(0)
    }

    PredictiveBackHandler(enabled = visible.targetState) { progress ->
        try {
            progress.collect { back.snapTo(it.progress) }
            dismiss()
        } catch (e: CancellationException) {
            back.animateTo(0f, motion.spatial.spec())
            throw e
        }
    }

    Box(Modifier.fillMaxSize()) {
        transition.AnimatedVisibility(
            visible = { it },
            enter = fadeIn(tween(SCRIM_IN_MILLIS)),
            exit = fadeOut(tween(EXIT_MILLIS, easing = FastOutLinearInEasing))
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(colors.scrim)
                    .clickable(
                        interactionSource = remember {
                            MutableInteractionSource()
                        },
                        indication = null,
                        onClick = dismiss
                    )
            )
        }
        transition.AnimatedVisibility(
            visible = { it },
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = if (reduced) {
                fadeIn(
                    motion.effectsFast.spec()
                )
            } else {
                slideInVertically(motion.spatial.spec(IntOffset(1, 1))) {
                    it
                }
            },
            // Leaving is quick and doesn't spring back: the window should be gone as soon as it looks gone.
            exit = if (reduced) {
                fadeOut(tween(EXIT_MILLIS))
            } else {
                slideOutVertically(tween(EXIT_MILLIS, easing = FastOutLinearInEasing)) { it }
            }
        ) {
            Column(
                modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = drag.value + back.value * 32.dp.toPx()
                        val scale = 1f - back.value * 0.05f
                        scaleX = scale
                        scaleY = scale
                    }
                    .brimShadow(BrimShapes.sheet, BrimElevation.sheet(colors))
                    .clip(BrimShapes.sheet)
                    .background(colors.sheet)
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta ->
                            scope.launch { drag.snapTo((drag.value + delta).coerceAtLeast(0f)) }
                        },
                        onDragStopped = { velocity ->
                            if (drag.value > 200f || velocity > 1200f) {
                                dismiss()
                            } else {
                                drag.animateTo(0f, motion.spatial.spec())
                            }
                        }
                    )
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    Modifier
                        .align(
                            Alignment.CenterHorizontally
                        )
                        .size(width = 40.dp, height = 5.dp)
                        .clip(BrimShapes.full)
                        .background(colors.handle)
                )
                SheetHeader(title, subtitle, closeLabel, dismiss)
                content(dismiss)
            }
        }
    }
}

@Composable
private fun SheetHeader(title: String, subtitle: String?, closeLabel: String, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BrimText(title, BrimTheme.type.headline, modifier = Modifier.semantics { heading() })
            if (subtitle != null) BrimText(subtitle, BrimTheme.type.callout, color = BrimTheme.colors.ink2)
        }
        CircleIconButton(BrimIcons.Close, closeLabel, onClose, tint = BrimTheme.colors.ink2)
    }
}

/** A static copy of the sheet surface, for previews and screenshots where a dialog can't be captured. */
@Composable
fun SheetPreviewFrame(
    title: String,
    closeLabel: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = BrimTheme.colors
    Box(
        modifier
            .fillMaxSize()
            .background(colors.scrim)
    ) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .brimShadow(BrimShapes.sheet, BrimElevation.sheet(colors))
                .clip(BrimShapes.sheet)
                .background(colors.sheet)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                Modifier
                    .align(
                        Alignment.CenterHorizontally
                    )
                    .height(5.dp)
                    .size(width = 40.dp, height = 5.dp)
                    .clip(BrimShapes.full)
                    .background(colors.handle)
            )
            SheetHeader(title, subtitle, closeLabel, {})
            content()
        }
    }
}

private const val SCRIM_IN_MILLIS = 220
private const val EXIT_MILLIS = 200

/** How many sheets are up. Busy animations behind the scrim pause, so the sheet animates smoothly. */
object OpenSheets {
    var count by mutableIntStateOf(0)
        internal set

    val any: Boolean get() = count > 0
}
