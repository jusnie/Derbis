package com.yasuda.derbis.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yasuda.derbis.ui.theme.DerbisIsPixel
import com.yasuda.derbis.ui.theme.DerbisIsPrism
import com.yasuda.derbis.ui.theme.DerbisIsTidal
import androidx.compose.ui.platform.LocalDensity

// Shared chrome primitives must not load the monolithic app/player destination.
// Keep the same values and algorithms for every caller, including artist rendering.
internal val LocalAnimationsEnabled = compositionLocalOf { true }
internal val LocalPixelNavigationHeight = compositionLocalOf<MutableState<Dp>?> { null }
internal val LocalNavDockExtraClearance = compositionLocalOf { 0.dp }

internal val DerbisTabBarHeight = 76.dp
internal val DerbisTabBarCompactHeight = 54.dp
internal val DerbisMiniPlayerHeight = 77.dp
internal val DerbisBottomContentGap = 16.dp

@Composable
internal fun tabBarBottomContentInset(miniPlayerVisible: Boolean, animationsEnabled: Boolean): Dp {
    val navigationBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    if (DerbisIsTidal) {
        val miniHeight = tidalDockMiniHeight(LocalDensity.current.fontScale).dp
        return animatedBottomContentInset(
            collapsed = TidalDockNavigationHeight + 16.dp + navigationBarInset + DerbisBottomContentGap,
            expanded = TidalDockNavigationHeight + miniHeight + 16.dp + navigationBarInset + DerbisBottomContentGap,
            miniPlayerVisible = miniPlayerVisible,
            animationsEnabled = animationsEnabled
        ) + LocalNavDockExtraClearance.current
    }
    val navigationHeight = when {
        com.yasuda.derbis.ui.theme.DerbisIsAppleMusic -> appleNavigationContentHeightDp(LocalDensity.current.fontScale).dp + 6.dp
        DerbisIsPixel -> (LocalPixelNavigationHeight.current?.value ?: 64.dp) + 1.dp
        DerbisIsPrism -> LocalPixelNavigationHeight.current?.value ?: 80.dp
        else -> DerbisTabBarCompactHeight
    }
    val collapsed = navigationHeight + navigationBarInset + DerbisBottomContentGap + LocalNavDockExtraClearance.current
    val miniPlayerExtra = if (com.yasuda.derbis.ui.theme.DerbisIsAppleMusic) {
        (appleMiniContentHeightDp(LocalDensity.current.fontScale).dp + 16.dp).coerceAtLeast(84.dp)
    } else if (DerbisIsPrism) {
        84.dp
    } else if (DerbisIsPixel) {
        98.dp
    } else if (derbisWindowIsCompactLandscape()) {
        (DerbisMiniPlayerHeight - DerbisTabBarHeight).coerceAtLeast(0.dp)
    } else {
        DerbisMiniPlayerHeight
    }
    return animatedBottomContentInset(
        collapsed = collapsed,
        expanded = collapsed + miniPlayerExtra,
        miniPlayerVisible = miniPlayerVisible,
        animationsEnabled = animationsEnabled
    )
}

@Composable
internal fun derbisTabContentBottomPadding(miniPlayerVisible: Boolean): Dp =
    tabBarBottomContentInset(miniPlayerVisible, LocalAnimationsEnabled.current) + 16.dp

@Composable
internal fun animatedBottomContentInset(
    collapsed: Dp,
    expanded: Dp,
    miniPlayerVisible: Boolean,
    animationsEnabled: Boolean
): Dp {
    val effectiveAnimationsEnabled = animationsEnabled && LocalAnimationsEnabled.current
    val inset by animateDpAsState(
        targetValue = if (miniPlayerVisible) expanded else collapsed,
        animationSpec = if (effectiveAnimationsEnabled) {
            tween(durationMillis = 260, easing = FastOutSlowInEasing)
        } else {
            snap()
        },
        label = "bottomContentInset"
    )
    return inset
}

