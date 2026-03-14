# Design System Phase 1: Tokens + Composables Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Create a single source of truth for all visual tokens and shared composables so every screen references token objects instead of hardcoded dp/ms values, and all interactive elements use standardised composables.

**Architecture:** A new `Tokens.kt` file defines Radius, Elevation, IconSize, ComponentSize, and Anim objects alongside the existing `Spacing` object in the theme package. New composables wrap Material3 primitives (TextField, Button, FilterChip, AlertDialog, etc.) with token-backed defaults. Existing composables are updated to replace hardcoded values with token references.

**Tech Stack:** Kotlin, Jetpack Compose, Material3, Hilt

**Spec:** `docs/superpowers/specs/2026-03-15-design-system.md` --- Sections 1, 2, and 4

---

## File Structure

| Action | File | Responsibility |
|--------|------|---------------|
| Create | `app/src/main/java/com/momentum/app/ui/theme/Tokens.kt` | Radius, Elevation, IconSize, ComponentSize, Anim token objects |
| Modify | `app/src/main/java/com/momentum/app/ui/theme/Theme.kt` | Add Success + TextTertiary to MomentumColors; add surfaceContainerHighest to both color schemes |
| Create | `app/src/main/java/com/momentum/app/ui/components/MomentumTextField.kt` | Rounded filled text input with token-backed shape, padding, keyboard defaults |
| Create | `app/src/main/java/com/momentum/app/ui/components/MomentumButton.kt` | MomentumButton (primary pill), MomentumOutlinedButton, MomentumTextButton |
| Create | `app/src/main/java/com/momentum/app/ui/components/MomentumIconButton.kt` | 48dp touch-target icon button wrapper |
| Modify | `app/src/main/java/com/momentum/app/ui/components/MomentumCard.kt` | Replace hardcoded 16.dp shape/elevation/padding with Radius.lg, Elevation.card, ComponentSize.cardPadding |
| Create | `app/src/main/java/com/momentum/app/ui/components/MomentumMiniCard.kt` | Smaller card for list items with Radius.md, Elevation.miniCard |
| Modify | `app/src/main/java/com/momentum/app/ui/components/BottomSheetModal.kt` | Replace hardcoded 24.dp corners with Radius.xxl |
| Create | `app/src/main/java/com/momentum/app/ui/components/MomentumChip.kt` | Pill chip with Radius.xl, token-backed colors |
| Create | `app/src/main/java/com/momentum/app/ui/components/MomentumDialog.kt` | Standard + danger alert dialog variants |
| Create | `app/src/main/java/com/momentum/app/ui/components/MomentumSectionHeader.kt` | Section title row with optional trailing action |
| Create | `app/src/main/java/com/momentum/app/ui/components/MomentumDivider.kt` | Thin divider with token-backed color/spacing |
| Create | `app/src/main/java/com/momentum/app/ui/components/CollapsibleSection.kt` | Animated expand/collapse section with rotating chevron |
| Modify | `app/src/main/java/com/momentum/app/ui/components/EmptyState.kt` | Replace hardcoded dp values with tokens; add fade-in animation |
| Modify | `app/src/main/java/com/momentum/app/ui/components/AnimatedProgressBar.kt` | Replace inline spring spec with Anim.spring; replace hardcoded shape with Radius.full |
| Modify | `app/src/main/java/com/momentum/app/ui/components/ChipRow.kt` | Replace inline FilterChip with MomentumChip; replace hardcoded spacing with Spacing tokens |

---

## Task 1: Create `Tokens.kt`

**Files:**
- Create: `app/src/main/java/com/momentum/app/ui/theme/Tokens.kt`

- [ ] **Step 1: Create Tokens.kt with all token objects**

Create `app/src/main/java/com/momentum/app/ui/theme/Tokens.kt`:

```kotlin
package com.momentum.app.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.dp

object Radius {
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val full = 100.dp
}

object Elevation {
    val none = 0.dp
    val miniCard = 1.dp
    val card = 4.dp
    val sheet = 8.dp
    val fab = 6.dp
    val dialog = 16.dp
}

object IconSize {
    val xs = 12.dp
    val sm = 16.dp
    val md = 20.dp
    val lg = 24.dp
    val xl = 28.dp
    val xxl = 32.dp
}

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

object Anim {
    val fast = 150
    val normal = 300
    val slow = 500
    val spring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessLow,
    )
}
```

- [ ] **Step 2: Build verification**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/theme/Tokens.kt
git commit -m "feat: add design system tokens (Radius, Elevation, IconSize, ComponentSize, Anim)"
```

---

## Task 2: Add Success + TextTertiary colors to Theme.kt

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/theme/Theme.kt`

- [ ] **Step 1: Add Success and TextTertiary to MomentumColors**

In `Theme.kt`, after the `Error` line inside `object MomentumColors`, add:

```kotlin
    val Success = Color(0xFF4CAF50)
    val TextTertiary = Color(0xFFA3A3A3)
```

So the full `MomentumColors` object becomes:

```kotlin
object MomentumColors {
    val Rose = Color(0xFFE88D9B)
    val RoseLight = Color(0xFFFDE8EC)
    val RoseDark = Color(0xFFE8567A)
    val LightBackground = Color(0xFFFAFAF8)
    val LightSurface = Color(0xFFFFFFFF)
    val LightOnSurface = Color(0xFF1A1A1A)
    val LightOutline = Color(0xFFE8E4E0)
    val LightOutlineVariant = Color(0xFFF2EFEC)
    val DarkBackground = Color(0xFF0D0D0F)
    val DarkSurface = Color(0xFF1A1A1F)
    val DarkOnSurface = Color(0xFFF0F0F0)
    val DarkOutline = Color(0xFF2C2C35)
    val DarkOutlineVariant = Color(0xFF1F1F28)
    val Error = Color(0xFFE05252)
    val Success = Color(0xFF4CAF50)
    val TextTertiary = Color(0xFFA3A3A3)
}
```

- [ ] **Step 2: Add surfaceContainerHighest to LightColors**

In the `LightColors` color scheme, after the `onSurfaceVariant` line, add:

```kotlin
    surfaceContainerHighest = Color(0xFFE8E4E0),
```

- [ ] **Step 3: Add surfaceContainerHighest to DarkColors**

In the `DarkColors` color scheme, after the `onSurfaceVariant` line, add:

```kotlin
    surfaceContainerHighest = Color(0xFF2C2C35),
```

The full updated `Theme.kt` should be:

```kotlin
package com.momentum.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object MomentumColors {
    val Rose = Color(0xFFE88D9B)
    val RoseLight = Color(0xFFFDE8EC)
    val RoseDark = Color(0xFFE8567A)
    val LightBackground = Color(0xFFFAFAF8)
    val LightSurface = Color(0xFFFFFFFF)
    val LightOnSurface = Color(0xFF1A1A1A)
    val LightOutline = Color(0xFFE8E4E0)
    val LightOutlineVariant = Color(0xFFF2EFEC)
    val DarkBackground = Color(0xFF0D0D0F)
    val DarkSurface = Color(0xFF1A1A1F)
    val DarkOnSurface = Color(0xFFF0F0F0)
    val DarkOutline = Color(0xFF2C2C35)
    val DarkOutlineVariant = Color(0xFF1F1F28)
    val Error = Color(0xFFE05252)
    val Success = Color(0xFF4CAF50)
    val TextTertiary = Color(0xFFA3A3A3)
}

val LightColors = lightColorScheme(
    primary = MomentumColors.Rose,
    onPrimary = Color.White,
    primaryContainer = MomentumColors.RoseLight,
    onPrimaryContainer = MomentumColors.RoseDark,
    secondary = MomentumColors.Rose,
    background = MomentumColors.LightBackground,
    surface = MomentumColors.LightSurface,
    onBackground = MomentumColors.LightOnSurface,
    onSurface = MomentumColors.LightOnSurface,
    outline = MomentumColors.LightOutline,
    outlineVariant = MomentumColors.LightOutlineVariant,
    error = MomentumColors.Error,
    onError = Color.White,
    surfaceVariant = MomentumColors.LightOutlineVariant,
    onSurfaceVariant = Color(0xFF6B6B6B),
    surfaceContainerHighest = Color(0xFFE8E4E0),
)

val DarkColors = darkColorScheme(
    primary = MomentumColors.Rose,
    onPrimary = Color.White,
    primaryContainer = MomentumColors.RoseDark,
    onPrimaryContainer = MomentumColors.RoseLight,
    secondary = MomentumColors.Rose,
    background = MomentumColors.DarkBackground,
    surface = MomentumColors.DarkSurface,
    onBackground = MomentumColors.DarkOnSurface,
    onSurface = MomentumColors.DarkOnSurface,
    outline = MomentumColors.DarkOutline,
    outlineVariant = MomentumColors.DarkOutlineVariant,
    error = MomentumColors.Error,
    onError = Color.White,
    surfaceVariant = MomentumColors.DarkOutlineVariant,
    onSurfaceVariant = Color(0xFF9E9E9E),
    surfaceContainerHighest = Color(0xFF2C2C35),
)

@Composable
fun MomentumTheme(
    themeMode: String = "system",
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MomentumTypography,
        content = content,
    )
}

object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
}

object ProjectDefaults {
    val COLORS = listOf(
        "#E88D9B", "#F0A8B8", "#B8A9C9", "#89CFF0",
        "#77DD77", "#FFB347", "#E06B63", "#AEC6CF",
        "#8B9A8B", "#D4A843", "#CB99C9", "#836953",
    )
    val ICONS = listOf(
        "target", "book", "code", "briefcase",
        "activity", "award", "star", "zap",
        "heart", "globe", "music", "pen-tool",
    )
}
```

- [ ] **Step 4: Build verification**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/theme/Theme.kt
git commit -m "feat: add Success, TextTertiary colors and surfaceContainerHighest to theme"
```

---

## Task 3: Create `MomentumTextField.kt`

**Files:**
- Create: `app/src/main/java/com/momentum/app/ui/components/MomentumTextField.kt`

- [ ] **Step 1: Create MomentumTextField.kt**

Create `app/src/main/java/com/momentum/app/ui/components/MomentumTextField.kt`:

```kotlin
package com.momentum.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing

@Composable
fun MomentumTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    supportingText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Next),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ComponentSize.inputHeight),
        isError = isError,
        supportingText = supportingText?.let { { Text(it) } },
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        trailingIcon = trailingIcon,
        enabled = enabled,
        shape = RoundedCornerShape(Radius.md),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            errorContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            cursorColor = MaterialTheme.colorScheme.primary,
        ),
        textStyle = MaterialTheme.typography.bodyLarge,
    )
}
```

- [ ] **Step 2: Build verification**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/components/MomentumTextField.kt
git commit -m "feat: add MomentumTextField composable with token-backed shape and colors"
```

---

## Task 4: Create `MomentumButton.kt`

**Files:**
- Create: `app/src/main/java/com/momentum/app/ui/components/MomentumButton.kt`

- [ ] **Step 1: Create MomentumButton.kt with all three button variants**

Create `app/src/main/java/com/momentum/app/ui/components/MomentumButton.kt`:

```kotlin
package com.momentum.app.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import androidx.compose.material3.Icon

@Composable
fun MomentumButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val view = LocalView.current
    Button(
        onClick = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            } else {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            }
            onClick()
        },
        modifier = modifier
            .fillMaxWidth()
            .height(ComponentSize.buttonHeight),
        enabled = enabled && !loading,
        shape = RoundedCornerShape(Radius.xxl),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(IconSize.lg),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
            )
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun MomentumOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(ComponentSize.buttonHeight),
        enabled = enabled,
        shape = RoundedCornerShape(Radius.md),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(IconSize.md),
            )
            Spacer(Modifier.width(Spacing.sm))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
fun MomentumTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = color,
        )
    }
}
```

- [ ] **Step 2: Build verification**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/components/MomentumButton.kt
git commit -m "feat: add MomentumButton, MomentumOutlinedButton, MomentumTextButton composables"
```

---

## Task 5: Create `MomentumIconButton.kt`

**Files:**
- Create: `app/src/main/java/com/momentum/app/ui/components/MomentumIconButton.kt`

- [ ] **Step 1: Create MomentumIconButton.kt**

Create `app/src/main/java/com/momentum/app/ui/components/MomentumIconButton.kt`:

```kotlin
package com.momentum.app.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.IconSize

@Composable
fun MomentumIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    iconSize: Dp = IconSize.lg,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    haptic: Boolean = false,
) {
    val view = LocalView.current
    IconButton(
        onClick = {
            if (haptic) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                } else {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                }
            }
            onClick()
        },
        modifier = modifier.size(ComponentSize.iconButtonSize),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
            tint = tint,
        )
    }
}
```

- [ ] **Step 2: Build verification**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/components/MomentumIconButton.kt
git commit -m "feat: add MomentumIconButton composable with 48dp touch target"
```

---

## Task 6: Update `MomentumCard.kt`

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/components/MomentumCard.kt`

- [ ] **Step 1: Replace full content of MomentumCard.kt with token-backed version**

Replace the full content of `app/src/main/java/com/momentum/app/ui/components/MomentumCard.kt`:

```kotlin
package com.momentum.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.Elevation
import com.momentum.app.ui.theme.Radius

@Composable
fun MomentumCard(
    modifier: Modifier = Modifier,
    padding: Dp = ComponentSize.cardPadding,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.lg),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = Elevation.card),
    ) {
        Column(
            modifier = Modifier.padding(padding),
            content = content,
        )
    }
}
```

- [ ] **Step 2: Build verification**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/components/MomentumCard.kt
git commit -m "refactor: update MomentumCard to use Radius.lg, Elevation.card, ComponentSize.cardPadding tokens"
```

---

## Task 7: Create `MomentumMiniCard.kt`

**Files:**
- Create: `app/src/main/java/com/momentum/app/ui/components/MomentumMiniCard.kt`

- [ ] **Step 1: Create MomentumMiniCard.kt**

Create `app/src/main/java/com/momentum/app/ui/components/MomentumMiniCard.kt`:

```kotlin
package com.momentum.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.Elevation
import com.momentum.app.ui.theme.Radius

@Composable
fun MomentumMiniCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick)
                else Modifier
            ),
        shape = RoundedCornerShape(Radius.md),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = Elevation.miniCard),
    ) {
        Box(
            modifier = Modifier.padding(
                horizontal = ComponentSize.miniCardPaddingH,
                vertical = ComponentSize.miniCardPaddingV,
            ),
        ) {
            content()
        }
    }
}
```

- [ ] **Step 2: Build verification**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/components/MomentumMiniCard.kt
git commit -m "feat: add MomentumMiniCard composable for list items"
```

---

## Task 8: Update `BottomSheetModal.kt`

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/components/BottomSheetModal.kt`

- [ ] **Step 1: Replace full content of BottomSheetModal.kt with token-backed version**

Replace the full content of `app/src/main/java/com/momentum/app/ui/components/BottomSheetModal.kt`:

```kotlin
package com.momentum.app.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import com.momentum.app.ui.theme.Radius

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MomentumBottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (visible) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            shape = RoundedCornerShape(topStart = Radius.xxl, topEnd = Radius.xxl),
            dragHandle = { BottomSheetDefaults.DragHandle() },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            content()
        }
    }
}
```

- [ ] **Step 2: Build verification**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/components/BottomSheetModal.kt
git commit -m "refactor: update MomentumBottomSheet to use Radius.xxl token"
```

---

## Task 9: Create `MomentumChip.kt`

**Files:**
- Create: `app/src/main/java/com/momentum/app/ui/components/MomentumChip.kt`

- [ ] **Step 1: Create MomentumChip.kt**

Create `app/src/main/java/com/momentum/app/ui/components/MomentumChip.kt`:

```kotlin
package com.momentum.app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius

@Composable
fun MomentumChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        },
        modifier = modifier,
        leadingIcon = leadingIcon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    modifier = Modifier.size(IconSize.sm),
                )
            }
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.primary,
            containerColor = MaterialTheme.colorScheme.outlineVariant,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        shape = RoundedCornerShape(Radius.xl),
    )
}
```

- [ ] **Step 2: Build verification**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/components/MomentumChip.kt
git commit -m "feat: add MomentumChip composable with Radius.xl pill shape"
```

---

## Task 10: Create `MomentumDialog.kt`

**Files:**
- Create: `app/src/main/java/com/momentum/app/ui/components/MomentumDialog.kt`

- [ ] **Step 1: Create MomentumDialog.kt**

Create `app/src/main/java/com/momentum/app/ui/components/MomentumDialog.kt`:

```kotlin
package com.momentum.app.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import com.momentum.app.ui.theme.Radius

@Composable
fun MomentumDialog(
    title: String,
    text: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDanger: Boolean = false,
) {
    val confirmColor = if (isDanger) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(Radius.lg),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = confirmColor,
                ),
            ) {
                Text(
                    text = confirmText,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = dismissText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}
```

- [ ] **Step 2: Build verification**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/components/MomentumDialog.kt
git commit -m "feat: add MomentumDialog composable with standard and danger variants"
```

---

## Task 11: Create `MomentumSectionHeader.kt`

**Files:**
- Create: `app/src/main/java/com/momentum/app/ui/components/MomentumSectionHeader.kt`

- [ ] **Step 1: Create MomentumSectionHeader.kt**

Create `app/src/main/java/com/momentum/app/ui/components/MomentumSectionHeader.kt`:

```kotlin
package com.momentum.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.momentum.app.ui.theme.ComponentSize

@Composable
fun MomentumSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ComponentSize.sectionHeaderHeight),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (action != null) {
            action()
        }
    }
}
```

- [ ] **Step 2: Build verification**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/components/MomentumSectionHeader.kt
git commit -m "feat: add MomentumSectionHeader composable with optional trailing action"
```

---

## Task 12: Create `MomentumDivider.kt`

**Files:**
- Create: `app/src/main/java/com/momentum/app/ui/components/MomentumDivider.kt`

- [ ] **Step 1: Create MomentumDivider.kt**

Create `app/src/main/java/com/momentum/app/ui/components/MomentumDivider.kt`:

```kotlin
package com.momentum.app.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.Spacing

@Composable
fun MomentumDivider(
    modifier: Modifier = Modifier,
    withPadding: Boolean = true,
) {
    HorizontalDivider(
        modifier = modifier.then(
            if (withPadding) Modifier.padding(vertical = Spacing.sm)
            else Modifier
        ),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}
```

- [ ] **Step 2: Build verification**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/components/MomentumDivider.kt
git commit -m "feat: add MomentumDivider composable with token-backed color and spacing"
```

---

## Task 13: Create `CollapsibleSection.kt`

**Files:**
- Create: `app/src/main/java/com/momentum/app/ui/components/CollapsibleSection.kt`

- [ ] **Step 1: Create CollapsibleSection.kt**

Create `app/src/main/java/com/momentum/app/ui/components/CollapsibleSection.kt`:

```kotlin
package com.momentum.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import com.momentum.app.ui.theme.Anim
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.IconSize

@Composable
fun CollapsibleSection(
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    content: @Composable () -> Unit,
) {
    var isExpanded by rememberSaveable { mutableStateOf(expanded) }

    val rotationAngle by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = Anim.normal),
        label = "chevronRotation",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ComponentSize.sectionHeaderHeight)
                .clickable { isExpanded = !isExpanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$title ($count)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = if (isExpanded) "Collapse $title" else "Expand $title",
                modifier = Modifier
                    .size(IconSize.lg)
                    .rotate(rotationAngle),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(
                animationSpec = tween(durationMillis = Anim.normal),
            ) + fadeIn(
                animationSpec = tween(durationMillis = Anim.normal),
            ),
            exit = shrinkVertically(
                animationSpec = tween(durationMillis = Anim.normal),
            ) + fadeOut(
                animationSpec = tween(durationMillis = Anim.normal),
            ),
        ) {
            content()
        }
    }
}
```

- [ ] **Step 2: Build verification**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/components/CollapsibleSection.kt
git commit -m "feat: add CollapsibleSection composable with animated chevron and expand/collapse"
```

---

## Task 14: Update `EmptyState.kt`

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/components/EmptyState.kt`

- [ ] **Step 1: Replace full content of EmptyState.kt with token-backed version + fade-in animation**

Replace the full content of `app/src/main/java/com/momentum/app/ui/components/EmptyState.kt`:

```kotlin
package com.momentum.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.momentum.app.ui.theme.Anim
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    ctaText: String? = null,
    onCta: (() -> Unit)? = null,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = Anim.normal),
        label = "emptyStateFadeIn",
    )

    LaunchedEffect(Unit) {
        visible = true
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Spacing.lg)
            .alpha(alpha),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(IconSize.xxl),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (ctaText != null && onCta != null) {
            Spacer(modifier = Modifier.height(Spacing.sm))
            Button(
                onClick = onCta,
                modifier = Modifier.height(ComponentSize.buttonHeight),
                shape = RoundedCornerShape(Radius.xxl),
            ) {
                Text(ctaText, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
```

- [ ] **Step 2: Build verification**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/components/EmptyState.kt
git commit -m "refactor: update EmptyState to use tokens and add fade-in animation"
```

---

## Task 15: Update `AnimatedProgressBar.kt`

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/components/AnimatedProgressBar.kt`

- [ ] **Step 1: Replace full content of AnimatedProgressBar.kt with token-backed version**

Replace the full content of `app/src/main/java/com/momentum/app/ui/components/AnimatedProgressBar.kt`:

```kotlin
package com.momentum.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.Anim
import com.momentum.app.ui.theme.Radius

@Composable
fun AnimatedProgressBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = Anim.spring,
        label = "progress",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(Radius.full))
            .background(trackColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animatedProgress)
                .clip(RoundedCornerShape(Radius.full))
                .background(color),
        )
    }
}
```

- [ ] **Step 2: Build verification**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/components/AnimatedProgressBar.kt
git commit -m "refactor: update AnimatedProgressBar to use Anim.spring and Radius.full tokens"
```

---

## Task 16: Update `ChipRow.kt`

**Files:**
- Modify: `app/src/main/java/com/momentum/app/ui/components/ChipRow.kt`

- [ ] **Step 1: Replace full content of ChipRow.kt to use MomentumChip internally**

Replace the full content of `app/src/main/java/com/momentum/app/ui/components/ChipRow.kt`:

```kotlin
package com.momentum.app.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.momentum.app.ui.theme.Spacing

data class ChipItem(
    val id: String,
    val label: String,
)

@Composable
fun ChipRow(
    chips: List<ChipItem>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        MomentumChip(
            selected = selectedId == null,
            onClick = { onSelect(null) },
            label = "All",
        )
        chips.forEach { chip ->
            MomentumChip(
                selected = selectedId == chip.id,
                onClick = { onSelect(if (selectedId == chip.id) null else chip.id) },
                label = chip.label,
            )
        }
    }
}
```

- [ ] **Step 2: Build verification**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew assembleDebug 2>&1 | tail -5
```

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/momentum/app/ui/components/ChipRow.kt
git commit -m "refactor: update ChipRow to use MomentumChip and Spacing tokens"
```

---

## Task 17: Build Verification

- [ ] **Step 1: Full clean build to verify all files compile together**

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)" && cd /Users/akhilsaxena/Documents/Repositories/momentum-android && ./gradlew clean assembleDebug 2>&1 | tail -10
```

- [ ] **Step 2: Verify no hardcoded dp values remain in updated component files**

Manually check that none of the modified/created component files contain raw `RoundedCornerShape(N.dp)` or `elevation = N.dp` patterns. All should reference `Radius.*`, `Elevation.*`, `Spacing.*`, `ComponentSize.*`, `IconSize.*`, or `Anim.*` tokens.

- [ ] **Step 3: Final commit (only if any fixups were needed)**

```bash
git add -A
git commit -m "fix: resolve any remaining build issues from design system phase 1"
```
