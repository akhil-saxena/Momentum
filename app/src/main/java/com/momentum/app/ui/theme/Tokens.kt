package com.momentum.app.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.dp

/** Corner radius tokens for shapes throughout the app. */
object Radius {
    val sm = 10.dp
    val md = 16.dp
    val lg = 24.dp
    val xxl = 28.dp
    val full = 100.dp
}

/** Standardized icon dimension tokens from xs (12dp) to xxl (32dp). */
object IconSize {
    val xs = 12.dp
    val sm = 16.dp
    val md = 20.dp
    val lg = 24.dp
    val xl = 28.dp
    val xxl = 32.dp
}

/** Fixed dimensions and padding values for specific UI components. */
object ComponentSize {
    /** The circle that ticks a task or a habit; one size, so a mixed list lines up. */
    val check get() = if (AppLook.classic) 26.dp else 30.dp
    val buttonHeight = 52.dp
    val chipHeight = 36.dp
    val pillButtonHeight = 48.dp
    val bottomBarHeight = 68.dp
    val iconButtonSize = 48.dp
    val inputHeight = 56.dp
    val miniCardPaddingH = 16.dp
    val miniCardPaddingV = 12.dp
    val cardPadding = 20.dp
    val sectionHeaderHeight = 40.dp
    val goalIconSize = 40.dp
    val goalIconInnerSize = 20.dp
    val progressRingSize = 140.dp
    val progressRingStroke = 10.dp
}

/** Animation duration constants (ms) and shared spring specs. */
object Anim {
    val fast = 150
    val normal = 300
    val slow = 500
    val spring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessLow,
    )
}
