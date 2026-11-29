package com.vipuljha.brim.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.vipuljha.brim.designsystem.components.Backdrop
import com.vipuljha.brim.designsystem.components.BrimBackground
import com.vipuljha.brim.designsystem.components.LocalNavigationPadding
import com.vipuljha.brim.designsystem.components.NavItem
import com.vipuljha.brim.designsystem.components.NavRail
import com.vipuljha.brim.designsystem.components.TabBar
import com.vipuljha.brim.designsystem.components.TabBarClearance
import com.vipuljha.brim.designsystem.components.backdropBlur
import com.vipuljha.brim.designsystem.components.backdropSource
import com.vipuljha.brim.designsystem.components.brimBackground
import com.vipuljha.brim.designsystem.components.rememberBackdrop
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.designsystem.theme.LocalBrimColors
import com.vipuljha.brim.designsystem.theme.LocalBrimMotion
import com.vipuljha.brim.designsystem.theme.LocalReducedMotion
import com.vipuljha.brim.ui.LocalSharedTransitionScope

/** Where each destination's content comes from. The app passes real routes; tests can pass fakes. */
interface BrimScreens {
    @Composable
    fun Onboarding(onFinished: () -> Unit)

    @Composable
    fun Home(navigator: Navigator)

    @Composable
    fun Dashboard(navigator: Navigator)

    @Composable
    fun History(navigator: Navigator)

    @Composable
    fun Settings(navigator: Navigator)

    @Composable
    fun Reminders(navigator: Navigator)

    @Composable
    fun ReminderStyle(navigator: Navigator)

    @Composable
    fun Reliability(navigator: Navigator)

    @Composable
    fun Privacy(navigator: Navigator)

    @Composable
    fun DesignLab(navigator: Navigator)
}

class Navigator(private val backStack: NavBackStack<NavKey>) {
    fun open(key: BrimKey) = backStack.push(key)

    /** With [from], pops only if that screen is still on top, so a double tap can't pop two screens. */
    fun back(from: NavKey? = null) {
        if (from != null && backStack.lastOrNull() != from) return
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun selectTab(destination: TopLevelDestination) = backStack.replaceWith(backStackFor(destination))
}

@Composable
fun BrimApp(screens: BrimScreens, onboardingCompleted: Boolean = true) {
    val backStack =
        rememberNavBackStack(BrimSavedStateConfiguration, *initialBackStack(onboardingCompleted).toTypedArray())
    val navigator = Navigator(backStack)
    val currentTab = backStack.currentTopLevel()
    val showNav = backStack.showsNavigation()
    val items = TopLevelDestination.entries.map { NavItem(stringResource(it.label), it.icon) }
    val backdrop = rememberBackdrop()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val rail = maxWidth >= 600.dp
        val navPadding = when {
            !showNav -> PaddingValues(0.dp)
            rail -> PaddingValues(start = 112.dp)
            else -> PaddingValues(bottom = TabBarClearance)
        }
        // The background and screens form the backdrop that the tab bar blurs.
        BrimBackground(
            Modifier
                .fillMaxSize()
                .backdropSource(backdrop)
        ) {
            CompositionLocalProvider(LocalNavigationPadding provides navPadding) {
                BrimNavDisplay(backStack, navigator, screens, onboardingFinished = {
                    navigator.selectTab(TopLevelDestination.HOME)
                })
            }
        }
        val motion = LocalBrimMotion.current
        if (backdrop != null) {
            EdgeBlur(backdrop, top = true)
            AnimatedVisibility(
                visible = showNav && !rail,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = fadeIn(motion.effects.spec()),
                exit = fadeOut(motion.effects.spec())
            ) { EdgeBlur(backdrop, top = false) }
        } else {
            StatusBarFade()
        }
        AnimatedVisibility(
            visible = showNav && !rail,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter =
                slideInVertically(motion.spatial.spec(IntOffset.VisibilityThreshold)) { it } +
                    fadeIn(motion.effects.spec()),
            exit =
                slideOutVertically(motion.spatial.spec(IntOffset.VisibilityThreshold)) { it } +
                    fadeOut(motion.effects.spec())
        ) {
            TabBar(
                items = items,
                selectedIndex = currentTab?.ordinal ?: -1,
                onSelect = { navigator.selectTab(TopLevelDestination.entries[it]) },
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .widthIn(max = 480.dp),
                backdrop = backdrop
            )
        }
        AnimatedVisibility(
            visible = showNav && rail,
            modifier = Modifier.align(Alignment.CenterStart),
            enter = fadeIn(motion.effects.spec()),
            exit = fadeOut(motion.effects.spec())
        ) {
            NavRail(
                items = items,
                selectedIndex = currentTab?.ordinal ?: -1,
                onSelect = { navigator.selectTab(TopLevelDestination.entries[it]) },
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(start = 16.dp)
            )
        }
    }
}

@Composable
private fun BrimNavDisplay(
    backStack: NavBackStack<NavKey>,
    navigator: Navigator,
    screens: BrimScreens,
    onboardingFinished: () -> Unit
) {
    val motion = BrimTheme.motion
    val reduced = LocalReducedMotion.current
    val push: () -> ContentTransform = {
        if (reduced) {
            fadeIn(motion.effectsFast.spec()) togetherWith fadeOut(motion.effectsFast.spec())
        } else {
            (
                slideInHorizontally(motion.spatial.spec(IntOffset.VisibilityThreshold)) { it / 16 } +
                    fadeIn(motion.effects.spec())
                ) togetherWith
                (
                    slideOutHorizontally(motion.spatial.spec(IntOffset.VisibilityThreshold)) { -it / 16 } +
                        fadeOut(motion.effectsFast.spec())
                    )
        }
    }
    val pop: () -> ContentTransform = {
        if (reduced) {
            fadeIn(motion.effectsFast.spec()) togetherWith fadeOut(motion.effectsFast.spec())
        } else {
            (
                slideInHorizontally(motion.spatial.spec(IntOffset.VisibilityThreshold)) { -it / 16 } +
                    fadeIn(motion.effects.spec())
                ) togetherWith
                (
                    slideOutHorizontally(motion.spatial.spec(IntOffset.VisibilityThreshold)) { it / 16 } +
                        fadeOut(motion.effectsFast.spec())
                    )
        }
    }
    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            NavDisplay(
                backStack = backStack,
                onBack = { navigator.back() },
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator()
                ),
                transitionSpec = { push() },
                popTransitionSpec = { pop() },
                predictivePopTransitionSpec = { _ ->
                    fadeIn(motion.effects.spec()) togetherWith
                        (scaleOut(motion.spatial.spec(), targetScale = 0.92f) + fadeOut(motion.effects.spec()))
                },
                entryProvider = entryProvider {
                    entry<BrimKey.Onboarding> { screens.Onboarding(onboardingFinished) }
                    entry<BrimKey.Home> { screens.Home(navigator) }
                    entry<BrimKey.Dashboard> { screens.Dashboard(navigator) }
                    entry<BrimKey.History> { screens.History(navigator) }
                    entry<BrimKey.Settings> { screens.Settings(navigator) }
                    entry<BrimKey.Reminders> { screens.Reminders(navigator) }
                    entry<BrimKey.ReminderStyle> { screens.ReminderStyle(navigator) }
                    entry<BrimKey.Reliability> { screens.Reliability(navigator) }
                    entry<BrimKey.Privacy> { screens.Privacy(navigator) }
                    entry<BrimKey.DesignLab> { screens.DesignLab(navigator) }
                }
            )
        }
    }
}

/**
 * Progressive blur where content scrolls under the system bars: strongest at the screen edge,
 * sharp where it meets the content, using Compose's native gradient blur. A light tint of the
 * background keeps the status bar icons and the tab bar readable over busy content.
 */
@Composable
private fun BoxScope.EdgeBlur(backdrop: Backdrop, top: Boolean) {
    val colors = LocalBrimColors.current
    val height = if (top) {
        with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() } + 28.dp
    } else {
        with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() } + TabBarClearance
    }
    val tint = if (top) colors.backgroundTop else colors.backgroundBottom
    val edge = 0.6f
    // The bottom band is fully blurred from just above the tab bar, so the bar needs no blur of its own.
    val solidFrom = if (top) 0f else (BAND_FADE / height).coerceIn(0f, 1f)
    Box(
        Modifier
            .align(if (top) Alignment.TopCenter else Alignment.BottomCenter)
            .fillMaxWidth()
            .height(height)
            .backdropBlur(
                backdrop,
                blur = if (top) EdgeBlurTop else EdgeBlurBottom,
                fade = if (top) {
                    Brush.verticalGradient(listOf(Color.Black, Color.Black, Color.Transparent))
                } else {
                    Brush.verticalGradient(0f to Color.Transparent, solidFrom to Color.Black, 1f to Color.Black)
                }
            )
            .background(
                Brush.verticalGradient(
                    if (top) {
                        listOf(tint.copy(alpha = edge), Color.Transparent)
                    } else {
                        listOf(Color.Transparent, tint.copy(alpha = edge))
                    }
                )
            )
    )
}

/**
 * Content scrolls under the status bar. Redrawing the app background over that strip, with a
 * soft lower edge, keeps the clock readable and leaves no visible band over the glow.
 */
@Composable
private fun BoxScope.StatusBarFade() {
    val colors = LocalBrimColors.current
    val density = LocalDensity.current
    val bar = WindowInsets.statusBars.getTop(density).toFloat()
    val edge = with(density) { 16.dp.toPx() }
    Box(
        Modifier
            .matchParentSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                clipRect(bottom = bar + edge) { this@drawWithContent.drawContent() }
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.Black,
                        bar / (bar + edge) to Color.Black,
                        1f to Color.Transparent,
                        endY = bar + edge
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
            .brimBackground(colors.backgroundTop, colors.backgroundBottom, colors.backgroundGlow)
    )
}

private val EdgeBlurTop = BlurRadiusSpec.uniform(20.dp)
private val EdgeBlurBottom = BlurRadiusSpec.uniform(40.dp)
private val BAND_FADE = 14.dp
