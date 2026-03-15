package com.momentum.app.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.dp

/** Corner radius tokens for shapes throughout the app. */
object Radius {
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val full = 100.dp
}

/** Shadow elevation tokens for cards, sheets, and dialogs. */
object Elevation {
    val none = 0.dp
    val miniCard = 1.dp
    val card = 4.dp
    val sheet = 8.dp
    val fab = 6.dp
    val dialog = 16.dp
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
    val buttonHeight = 48.dp
    val chipHeight = 32.dp
    val iconButtonSize = 48.dp
    val inputHeight = 56.dp
    val miniCardPaddingH = 12.dp
    val miniCardPaddingV = 10.dp
    val cardPadding = 16.dp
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
