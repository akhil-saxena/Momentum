# Momentum Design System Spec

**Goal:** Define a single source of truth for all visual tokens and shared composables, then apply it across every screen so the app looks and feels like one cohesive, production-grade product.

**Approach:** Primitives (tokens) + reusable composables. RN values as baseline, adjusted for Material3/Android conventions.

---

## 1. Design Tokens

All tokens live in `app/src/main/java/com/momentum/app/ui/theme/`. No screen file should ever contain a raw `RoundedCornerShape(16.dp)` or `elevation = 4.dp` — always reference the token.

### 1.1 Spacing (exists — keep as-is)

```kotlin
object Spacing {
    val xs = 4.dp    // tight gaps, indicator spacing
    val sm = 8.dp    // between related items
    val md = 12.dp   // between list items, chip gaps
    val lg = 16.dp   // section padding, screen margins
    val xl = 20.dp   // between sections
    val xxl = 24.dp  // sheet internal padding
    val xxxl = 32.dp // large separations
}
```

### 1.2 Radius (new)

```kotlin
object Radius {
    val sm = 8.dp    // small elements (icon circles in inputs)
    val md = 12.dp   // inputs, mini cards, outlined buttons
    val lg = 16.dp   // cards, settings groups, dialogs
    val xl = 20.dp   // chips (full pill)
    val xxl = 24.dp  // primary buttons, bottom sheet corners
    val full = 100.dp // circles (FAB, avatar)
}
```

**Mapping to components:**
- TextField → `Radius.md` (12dp)
- MiniCard → `Radius.md` (12dp)
- Card → `Radius.lg` (16dp)
- Chip → `Radius.xl` (20dp)
- Button (primary) → `Radius.xxl` (24dp)
- OutlinedButton → `Radius.md` (12dp)
- BottomSheet → `Radius.xxl` (24dp top corners)
- Dialog → `Radius.lg` (16dp)
- FAB → `Radius.full`
- Settings group card → `Radius.lg` (16dp)

### 1.3 Elevation (new)

```kotlin
object Elevation {
    val none = 0.dp
    val miniCard = 1.dp   // list items (logs, tasks in detail)
    val card = 4.dp       // goal cards, today card, settings groups
    val sheet = 8.dp      // bottom sheets, tab bar
    val fab = 6.dp        // floating action button
    val dialog = 16.dp    // alert dialogs
}
```

### 1.4 IconSize (new)

```kotlin
object IconSize {
    val xs = 12.dp   // inline indicators (recurrence)
    val sm = 16.dp   // chip leading icons, clear buttons
    val md = 20.dp   // standard icons, checkboxes, badge icons
    val lg = 24.dp   // navigation icons, FAB icons, section actions
    val xl = 28.dp   // goal detail header icon
    val xxl = 32.dp  // empty state icons
}
```

### 1.5 ComponentSize (new)

```kotlin
object ComponentSize {
    val buttonHeight = 48.dp        // primary/outlined buttons
    val chipHeight = 32.dp          // filter chips (implicit via padding)
    val iconButtonSize = 48.dp      // minimum touch target for icon buttons
    val inputHeight = 56.dp         // text fields (Material3 default)
    val miniCardPaddingH = 12.dp    // horizontal padding inside mini cards
    val miniCardPaddingV = 10.dp    // vertical padding inside mini cards
    val cardPadding = 16.dp         // padding inside standard cards
    val sectionHeaderHeight = 40.dp // section header row
    val goalIconSize = 40.dp        // icon circle in goal name row
    val goalIconInnerSize = 20.dp   // icon inside the circle
    val progressRingSize = 140.dp   // progress ring diameter
    val progressRingStroke = 10.dp  // progress ring stroke width
}
```

### 1.6 Anim (new)

```kotlin
object Anim {
    val fast = 150    // ms — chip selection, toggle, ripple
    val normal = 300  // ms — strikethrough, fade, card transitions
    val slow = 500    // ms — progress ring fill, page transitions
    val spring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessLow,
    )
}
```

### 1.7 Colors (exists — minor additions)

Add to `MomentumColors`:
```kotlin
val Success = Color(0xFF4CAF50)   // swipe-to-complete green
val TextTertiary = Color(0xFFA3A3A3) // placeholder, disabled text
```

Add to color schemes:
```kotlin
// Currently missing from both LightColors and DarkColors:
surfaceContainerHighest  // for filled input backgrounds (slightly darker than surfaceVariant)
```

---

## 2. Shared Composables

All shared composables live in `app/src/main/java/com/momentum/app/ui/components/`.

### 2.1 MomentumTextField

Replaces ALL `OutlinedTextField` usage (~20 instances).

```
Appearance: Rounded filled (Radius.md), surfaceVariant background, no border unfocused,
            primary border on focus, Spacing.lg horizontal padding
Parameters: value, onValueChange, label, modifier, isError, supportingText,
            keyboardOptions, keyboardActions, singleLine, trailingIcon, enabled
Keyboard:   imeAction defaults to ImeAction.Next (overridable)
```

### 2.2 MomentumButton

Replaces ALL primary CTA `Button` usage (~12 instances).

```
Appearance: Pill shape (Radius.xxl), ComponentSize.buttonHeight, primary container color,
            SemiBold text, full width by default
Parameters: text, onClick, modifier, enabled, loading (shows CircularProgressIndicator)
Haptic:     Short vibration on click
```

### 2.3 MomentumOutlinedButton

Replaces secondary `OutlinedButton` (~6 instances).

```
Appearance: Radius.md, outlineVariant border (1dp), surface background
Parameters: text, onClick, modifier, leadingIcon, enabled
```

### 2.4 MomentumTextButton

Replaces `TextButton` (~10 instances).

```
Appearance: No background, primary text color, Medium weight
Parameters: text, onClick, modifier, color (default primary)
```

### 2.5 MomentumIconButton

Replaces ALL `IconButton` (20 instances). Enforces 48dp minimum touch target.

```
Appearance: 48dp touch target (Modifier.size(ComponentSize.iconButtonSize)),
            icon rendered at caller-specified size (default IconSize.lg)
Parameters: icon (ImageVector), onClick, contentDescription, modifier, iconSize, tint
Haptic:     Optional haptic on click (default false)
```

### 2.6 MomentumCard (update existing)

Used for goal cards, today card, settings groups.

```
Appearance: Radius.lg, Elevation.card, surface containerColor, cardPadding internal
Parameters: modifier, padding (default ComponentSize.cardPadding), content
```

### 2.7 MomentumMiniCard

New. Used for list items: recent logs, tasks in goal detail, log history entries.

```
Appearance: Radius.md, Elevation.miniCard, surface containerColor,
            miniCardPaddingH / miniCardPaddingV internal padding
Parameters: modifier, onClick (optional — adds ripple if provided), content
```

### 2.8 MomentumBottomSheet (update existing)

```
Appearance: Radius.xxl top corners, surface containerColor, drag handle visible,
            Spacing.xxl horizontal + Spacing.lg vertical internal padding
Parameters: visible, onDismiss, content
```

### 2.9 MomentumChip

Replaces ALL `FilterChip` usage (~30 instances).

```
Appearance: Radius.xl (pill), 13.sp Medium weight text
Selected:   primaryContainer background, primary text
Unselected: outlineVariant background, onSurfaceVariant text
Parameters: selected, onClick, label, modifier, leadingIcon (optional)
```

### 2.10 MomentumDialog

Replaces ALL `AlertDialog` (13 instances).

```
Appearance: Radius.lg, surface containerColor
Variants:
  - standard: title, text, confirm button (primary), dismiss button
  - danger: title, text, confirm button (error color), dismiss button
Parameters: title, text, confirmText, dismissText, onConfirm, onDismiss,
            isDanger (default false)
```

### 2.11 MomentumSectionHeader

Replaces scattered section header text patterns (~10 instances).

```
Appearance: titleMedium, SemiBold, with optional trailing action (TextButton)
Parameters: title, modifier, action (optional composable slot — e.g., "View All")
```

### 2.12 MomentumDivider

Replaces `HorizontalDivider` (11 instances).

```
Appearance: 0.5dp thickness, outlineVariant color, Spacing.sm vertical padding
Variant:    thinDivider (for inside grouped cards) — no vertical padding, 0.5dp
Parameters: modifier, withPadding (default true)
```

### 2.13 MomentumEmptyState (update existing)

```
Appearance: Centered column, icon (IconSize.xxl), title (titleMedium SemiBold),
            subtitle (bodyMedium onSurfaceVariant), optional CTA button
Animation:  Fade in on first appearance
Parameters: icon, title, subtitle, ctaText, onCta, modifier
```

### 2.14 CollapsibleSection

Used in TasksScreen for Completed/Upcoming.

```
Appearance: SectionHeader with chevron icon that rotates on expand/collapse.
            Content wrapped in AnimatedVisibility with slide + fade.
Parameters: title, count (shown in header), expanded (default false), content
```

---

## 3. Application Rules

### 3.1 No Hardcoded Design Values

Every screen must use tokens or shared composables. Specifically:
- `RoundedCornerShape(...)` → use `Radius.*`
- `elevation = N.dp` → use `Elevation.*`
- `Modifier.size(N.dp)` on icons → use `IconSize.*`
- `Modifier.height(48.dp)` on buttons → use `ComponentSize.buttonHeight`
- `tween(300)` → use `Anim.normal`
- `padding(16.dp)` → use `Spacing.lg`
- Raw `OutlinedTextField` → use `MomentumTextField`
- Raw `Button` → use `MomentumButton`
- Raw `FilterChip` → use `MomentumChip`
- Raw `AlertDialog` → use `MomentumDialog`
- Raw `IconButton` → use `MomentumIconButton`

### 3.2 Accessibility Minimums

- All interactive elements: 48dp minimum touch target (enforced by `MomentumIconButton`)
- All icons: `contentDescription` required (enforced by component parameters)
- All images/progress: semantic descriptions via `Modifier.semantics`
- Color-only indicators must have text alternatives

### 3.3 Animation Standards

- List items: use `animateItem()` modifier on LazyColumn/LazyRow items
- State changes: use `AnimatedVisibility` with fade + slide for sections
- Progress values: use `animateFloatAsState()` for ring/bar progress
- Content swaps: use `AnimatedContent` for value changes (timer display, stat counters)
- Entrance: stagger fade-in for multi-item sections

### 3.4 Keyboard Handling

- First text field on a form screen: auto-focus via `FocusRequester` + `LaunchedEffect(Unit)`
- Sequential fields: `imeAction = ImeAction.Next` + `focusRequester` chain
- Last field: `imeAction = ImeAction.Done` + keyboard hide
- Numeric fields: `keyboardType = KeyboardType.Decimal`

### 3.5 Haptic Feedback

- Primary button tap: short vibration
- Task completion (checkbox/swipe): confirm vibration
- Destructive action confirm: strong vibration
- Chip selection: light tap
- Timer start/stop: medium vibration
- Log progress: confirm vibration
- NOT on navigation, scroll, or passive interactions

### 3.6 Loading & Feedback

- Data-loading screens: show shimmer placeholder while loading (not blank)
- Button actions: `MomentumButton` has `loading` parameter that shows spinner
- Destructive actions: `MomentumDialog(isDanger = true)` with error-colored confirm
- Success actions: snackbar with undo where applicable

---

## 4. File Structure

```
app/src/main/java/com/momentum/app/ui/theme/
├── Theme.kt          — MomentumColors, LightColors, DarkColors, MomentumTheme
├── Type.kt           — MomentumTypography
├── Tokens.kt         — NEW: Radius, Elevation, IconSize, ComponentSize, Anim
├── FeatherIcons.kt   — icon name → ImageVector mapping

app/src/main/java/com/momentum/app/ui/components/
├── MomentumTextField.kt     — NEW
├── MomentumButton.kt        — NEW (Button, OutlinedButton, TextButton)
├── MomentumIconButton.kt    — NEW
├── MomentumCard.kt          — UPDATE (use tokens)
├── MomentumMiniCard.kt      — NEW
├── MomentumChip.kt          — NEW
├── MomentumDialog.kt        — NEW
├── MomentumSectionHeader.kt — NEW
├── MomentumDivider.kt       — NEW
├── CollapsibleSection.kt    — NEW
├── BottomSheetModal.kt      — UPDATE (use tokens)
├── EmptyState.kt            — UPDATE (use tokens, add animation)
├── TaskCard.kt              — UPDATE (use tokens + new components)
├── AnimatedProgressBar.kt   — UPDATE (use tokens)
├── ConfettiOverlay.kt       — keep
├── ChipRow.kt               — UPDATE (use MomentumChip internally)
```

---

## 5. Migration Strategy

### Phase 1: Create tokens + composables
1. Create `Tokens.kt` with Radius, Elevation, IconSize, ComponentSize, Anim
2. Create all new composables (TextField, Button, Chip, Dialog, etc.)
3. Update existing composables (Card, BottomSheet, EmptyState) to use tokens

### Phase 2: Migrate screens
For each screen file, replace:
- Every raw `OutlinedTextField` → `MomentumTextField`
- Every raw `Button` → `MomentumButton`
- Every raw `FilterChip` → `MomentumChip`
- Every raw `AlertDialog` → `MomentumDialog`
- Every raw `IconButton` → `MomentumIconButton`
- Every raw shape/elevation/size → token reference
- Add `animateItem()` to all LazyColumn/LazyRow items
- Add keyboard handling (focus requesters, ime actions)
- Add haptic feedback per rules

### Phase 3: Verify
- Visual regression check on every screen
- Accessibility audit (touch targets, content descriptions)
- Animation smoothness check
