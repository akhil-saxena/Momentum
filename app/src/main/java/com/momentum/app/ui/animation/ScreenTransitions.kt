package com.momentum.app.ui.animation

import androidx.compose.animation.*
import androidx.compose.animation.core.EaseInCubic
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween

/**
 * Predefined screen transitions for NavHost composable routes.
 * Apply via enterTransition / exitTransition / popEnterTransition / popExitTransition.
 */
object ScreenTransitions {

    val goalDetailEnter: EnterTransition = slideInVertically(
        initialOffsetY = { fullHeight -> fullHeight / 4 },
        animationSpec = tween(MomentumMotion.ENTER_DURATION, easing = EaseOutCubic),
    ) + fadeIn(animationSpec = tween(MomentumMotion.ENTER_DURATION, easing = EaseOutCubic))

    val goalDetailExit: ExitTransition = slideOutVertically(
        targetOffsetY = { fullHeight -> fullHeight / 4 },
        animationSpec = tween(MomentumMotion.EXIT_DURATION, easing = EaseInCubic),
    ) + fadeOut(animationSpec = tween(MomentumMotion.EXIT_DURATION, easing = EaseInCubic))

    val slideInFromRight: EnterTransition = slideInHorizontally(
        initialOffsetX = { fullWidth -> fullWidth / 4 },
        animationSpec = tween(250, easing = EaseOutCubic),
    ) + fadeIn(animationSpec = tween(250, easing = EaseOutCubic))

    val slideOutToRight: ExitTransition = slideOutHorizontally(
        targetOffsetX = { fullWidth -> fullWidth / 4 },
        animationSpec = tween(MomentumMotion.EXIT_DURATION, easing = EaseInCubic),
    ) + fadeOut(animationSpec = tween(MomentumMotion.EXIT_DURATION, easing = EaseInCubic))

    val fadeEnter: EnterTransition = fadeIn(animationSpec = tween(MomentumMotion.ENTER_DURATION))
    val fadeExit: ExitTransition = fadeOut(animationSpec = tween(MomentumMotion.EXIT_DURATION))
}
