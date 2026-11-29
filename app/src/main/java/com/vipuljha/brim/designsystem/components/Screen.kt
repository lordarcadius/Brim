package com.vipuljha.brim.designsystem.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.designsystem.icons.BrimIcons
import com.vipuljha.brim.designsystem.theme.BrimSpacing
import com.vipuljha.brim.designsystem.theme.BrimTheme

/**
 * Extra space screens leave at the bottom (and start) for the floating tab bar or rail.
 * The app shell provides it; standalone previews get zero.
 */
val LocalNavigationPadding = compositionLocalOf { PaddingValues(0.dp) }

/** Space a phone screen reserves under its content for the floating tab bar (72 + 16 + 16 dp). */
val TabBarClearance: Dp = 104.dp

/** A scrolling screen column with Brim's gutters, safe-area padding and room for navigation. */
@Composable
fun ScreenColumn(
    modifier: Modifier = Modifier,
    spacing: Dp = BrimSpacing.section,
    maxWidth: Dp = 640.dp,
    scrollState: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit
) {
    val nav = LocalNavigationPadding.current
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                )
            )
            .padding(nav)
            .padding(horizontal = BrimSpacing.gutter)
            .padding(top = 16.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(Modifier.widthIn(max = maxWidth), verticalArrangement = Arrangement.spacedBy(spacing), content = content)
    }
}

/**
 * [ScreenColumn] for long lists: only the visible items are composed. Items are centred and capped
 * at [maxWidth], with the same insets and spacing.
 */
@Composable
fun ScreenLazyColumn(
    modifier: Modifier = Modifier,
    spacing: Dp = BrimSpacing.section,
    maxWidth: Dp = 640.dp,
    state: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit
) {
    val nav = LocalNavigationPadding.current
    val insets = WindowInsets.safeDrawing.only(
        WindowInsetsSides.Top + WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
    ).asPaddingValues()
    val direction = LocalLayoutDirection.current
    val padding = PaddingValues(
        start = insets.calculateStartPadding(direction) + nav.calculateStartPadding(direction) + BrimSpacing.gutter,
        end = insets.calculateEndPadding(direction) + nav.calculateEndPadding(direction) + BrimSpacing.gutter,
        top = insets.calculateTopPadding() + nav.calculateTopPadding() + 16.dp,
        bottom = insets.calculateBottomPadding() + nav.calculateBottomPadding() + 24.dp
    )
    LazyColumn(
        modifier.fillMaxSize(),
        state = state,
        contentPadding = padding,
        verticalArrangement = Arrangement.spacedBy(spacing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        content()
    }
}

/** Caps a [ScreenLazyColumn] item at the screen's content width. */
fun Modifier.screenItem(maxWidth: Dp = 640.dp): Modifier = widthIn(max = maxWidth).fillMaxWidth()

/** A top-level screen title ("Dashboard", "History"). */
@Composable
fun ScreenTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleModifier: Modifier = Modifier
) {
    Column(modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BrimText(title, BrimTheme.type.title2, modifier = titleModifier.semantics { heading() })
        if (subtitle != null) BrimText(subtitle, BrimTheme.type.callout, color = BrimTheme.colors.ink2)
    }
}

/** Back button above a large title, for pushed screens (Reminders, Reliability). */
@Composable
fun BackHeader(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleModifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CircleIconButton(BrimIcons.Back, backLabel, onBack, container = BrimTheme.colors.glass)
        ScreenTitle(title, subtitle = subtitle, titleModifier = titleModifier)
    }
}
