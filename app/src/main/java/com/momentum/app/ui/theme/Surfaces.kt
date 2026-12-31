package com.momentum.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The one way surfaces lift off the page: a single soft, diffuse shadow tinted with the
 * page's own green-grey, never black. Apply before the surface so it is not clipped.
 *
 * The classic look is flat: there nothing lifts, and the hairline alone marks a card's edge.
 *
 * @param elevation 10.dp for cards; 2–4.dp for buttons and small controls.
 */
fun Modifier.raised(shape: Shape, elevation: Dp = 10.dp): Modifier = if (AppLook.classic) this else shadow(
    elevation = elevation,
    shape = shape,
    clip = false,
    ambientColor = Color(0xFF1E3A30).copy(alpha = 0.08f),
    spotColor = Color(0xFF1E3A30).copy(alpha = 0.14f),
)

/** Hairline outline of cards; on dark themes, where shadows do not show, it separates them. */
@Composable
fun cardBorder(): BorderStroke = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

/** Outline of quiet (outlined) buttons and pills. */
@Composable
fun pillBorder(): BorderStroke = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
