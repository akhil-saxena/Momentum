# v1.2.0 UX & Delight — Design Spec

**Date:** 2026-03-20
**Approach:** Layered Polish (Bottom Up) — build shared animation/sound infrastructure first, then apply to every screen for a consistent, polished end result.
**Scope:** Micro-animations, shared element transitions, sound packs with settings controls.

---

## 1. AnimationKit — Motion Infrastructure

A shared module (`ui/animation/`) that standardizes all motion in the app. Extends the existing `Anim` object in `Tokens.kt` into a full motion system.

### 1.1 Motion Presets (`ui/animation/MotionPresets.kt`)

| Preset | Type | Spec | Usage |
|--------|------|------|-------|
| `enterScreen` | Slide-up + fade | 300ms, EaseOutCubic | Screen entry transitions |
| `exitScreen` | Slide-down + fade | 200ms, EaseInCubic | Screen exit transitions |
| `staggerDelay(index)` | Computed delay | 40ms per item, capped at 400ms | List item staggered entry |
| `countUp(from, to, duration)` | Animated number | Tween, configurable duration. Uses `Animatable` + `LaunchedEffect(targetValue)` — animates from old value to new value on every change. On configuration change (rotation), snaps to current value via `rememberSaveable`. | Stat counters on value changes |
| `progressFill` | Spring | Medium bouncy damping, low stiffness | Progress bars and rings |
| `bounce` | Overshoot spring | High damping, medium stiffness | Checkmarks, FABs, badges |
| `pulse` | Scale cycle | 1.0 → 1.05 → 1.0, 400ms | Attention/change indicator |

### 1.2 Composable Modifiers (`ui/animation/AnimatedModifiers.kt`)

| Modifier | Parameters | Behavior |
|----------|-----------|----------|
| `staggeredFadeIn(index, visible)` | Item index, visibility state | Fade + slide-up with stagger delay per index |
| `bounceOnClick()` | None | Scale 1.0 → 0.95 on press, spring back to 1.0 on release. Uses `pointerInput` with `awaitPointerEventScope` to detect press/release without consuming click events — additive to existing `clickable`/`onClick` modifiers. Apply before `clickable` in the modifier chain. |
| `pulseOnChange(key)` | Key to observe | Pulse animation when key value changes |

### 1.3 Screen Transitions (`ui/animation/ScreenTransitions.kt`)

**Note:** True shared element transitions between GoalsScreen and GoalDetailScreen are architecturally incompatible with the current navigation structure. GoalsScreen lives inside a `HorizontalPager` page, not as a direct `NavHost` composable destination, so Compose's `SharedTransitionLayout` cannot track elements across the pager boundary and the `NavHost` push.

Instead, we use polished enter/exit transitions on the `NavHost` destinations:

| Transition | Spec | Usage |
|------------|------|-------|
| `goalDetailEnter` | Slide-up from bottom + fade-in, 300ms EaseOutCubic | Goal detail screen entry |
| `goalDetailExit` | Slide-down + fade-out, 200ms EaseInCubic | Goal detail screen pop |
| `settingsEnter` | Slide-in from right + fade-in, 250ms EaseOutCubic | Settings screen entry |
| `settingsExit` | Slide-out to right + fade-out, 200ms EaseInCubic | Settings screen pop |

**Integration:** Apply `enterTransition` / `exitTransition` / `popEnterTransition` / `popExitTransition` on each `composable()` route in `MomentumApp.kt`'s `NavHost`. No `SharedTransitionLayout` wrapper needed.

---

## 2. SoundManager — Audio Infrastructure

A Hilt singleton service (`ui/sound/`) managing sound playback with pack selection, volume control, and opt-out.

### 2.1 SoundManager (`ui/sound/SoundManager.kt`)

- Wraps Android `SoundPool` for low-latency playback
- Preloads all sounds for the active pack on initialization
- API: `play(event)`, `setPack(pack)`, `setVolume(0f..1f)`, `setEnabled(Boolean)`
- Reads/writes preferences via `SettingsDao` — persists pack choice, volume, and enabled state
- Respects system silent/vibrate mode automatically (checks `AudioManager.ringerMode`)
- **Lifecycle:** As a Hilt `@Singleton`, lives for the application process lifetime. `SoundPool` is reclaimed by the OS on process death — no explicit `release()` needed. Optionally call `release()` in a `ProcessLifecycleOwner` `ON_DESTROY` callback for clean shutdown.
- **Async loading:** `SoundPool` loading is asynchronous. Uses `SoundPool.setOnLoadCompleteListener` to track loaded sound IDs. `play()` calls for not-yet-loaded sounds are silently ignored (fire-and-forget) — SoundPool handles this gracefully.

### 2.2 Sound Events (`ui/sound/SoundEvent.kt`)

| Event | Trigger |
|-------|---------|
| `TASK_COMPLETE` | Task checkbox toggled on |
| `GOAL_LOGGED` | Log entry submitted |
| `STREAK_MILESTONE` | Streak reaches 7, 14, 30, 50, 100 |
| `BADGE_EARNED` | New badge unlocked |
| `MILESTONE_HIT` | Goal milestone achieved |

### 2.3 Sound Packs (`ui/sound/SoundPack.kt`)

| Pack | Default | Vibe | Example Sounds |
|------|---------|------|---------------|
| `SOFT` | Yes | Gentle, ambient | Soft chime, warm ding, quiet bell |
| `PLAYFUL` | No | Bouncy, game-like | Pop, bubble, coin-collect |
| `MECHANICAL` | No | Tactile, precise | Click, typewriter ding, ratchet |

Each pack = 5 short `.ogg` files in `res/raw/` (15 files total, ~50KB total).

Sound always pairs with existing haptic feedback — they fire together at the same trigger points.

### 2.4 Sound Asset Sourcing

| Pack | Source | License |
|------|--------|---------|
| `SOFT` | freesound.org | CC0 (public domain) only — no attribution-required files |
| `PLAYFUL` | Generated with jsfxr | Public domain (jsfxr output is unencumbered) |
| `MECHANICAL` | Generated with jsfxr | Public domain |

All files: short (<1s), mono, low-bitrate `.ogg` format.

---

## 3. Screen-by-Screen Application

### 3.1 Goals Screen (Dashboard)

| Element | Animation | Sound |
|---------|-----------|-------|
| Goal cards on load | `staggeredFadeIn` with 40ms delay per card | — |
| Progress bars | Already using `Anim.spring` — no change needed | — |
| Total logged / daily target / streak | `countUp` from 0 to value on appear | — |
| Quote card | Fade-in + slight upward drift on load and refresh | — |
| Tag chips | `bounceOnClick` modifier on selection | — |
| Badge earned | `bounce` animation on new badge | `BADGE_EARNED` |

### 3.2 Goal Detail Screen

| Element | Animation | Sound |
|---------|-----------|-------|
| Screen entry | `goalDetailEnter` slide-up + fade transition (see Section 1.3) | — |
| Progress ring | Switch to spring, `pulseOnChange` on new log | — |
| Today's stats | `countUp` on enter (logged, remaining, streak) | — |
| Milestone cards | `staggeredFadeIn`, `bounce` on achievement | `MILESTONE_HIT` |
| Log button | `bounceOnClick` | `GOAL_LOGGED` on submit |
| Confetti overlay | Existing particle system (no change) | Paired with `STREAK_MILESTONE` |

### 3.3 Tasks Screen

| Element | Animation | Sound |
|---------|-----------|-------|
| Task cards on load | `staggeredFadeIn` | — |
| Task completion | Existing strikethrough + checkmark `bounce` | `TASK_COMPLETE` |
| Swipe-to-complete | Spring snap-back if cancelled | — |
| FAB | `bounce` on appear, scale-down on press | — |

### 3.4 Calendar Screen

| Element | Animation | Sound |
|---------|-----------|-------|
| Month switch (arrow buttons) | Crossfade between months on programmatic arrow-button navigation. Existing `HorizontalPager` swipe transition remains unchanged. | — |
| Today's cell | `pulseOnChange` when data updates | — |
| Day detail sheet | `enterScreen` slide-up | — |

### 3.5 Settings Screen — Sound Section

New section added below the existing Theme section:

| Control | Behavior |
|---------|----------|
| Sound toggle | On/off switch, default: on |
| Sound pack picker | Radio group: Soft / Playful / Mechanical |
| Preview button | Per-pack button that plays one characteristic sound for that pack (the `TASK_COMPLETE` sound — the most frequently heard) |
| Volume slider | 0%–100%, plays sample sound on release |

---

## 4. File Structure

### 4.1 New Files

```
ui/animation/
├── MotionPresets.kt          # Spring specs, tween curves, stagger logic, countUp
├── AnimatedModifiers.kt      # staggeredFadeIn, bounceOnClick, pulseOnChange
└── ScreenTransitions.kt      # NavHost enter/exit/pop transition specs

ui/sound/
├── SoundManager.kt           # SoundPool wrapper, pack loading, volume, enable/disable
├── SoundEvent.kt             # Enum of 5 trigger events
└── SoundPack.kt              # Enum of 3 packs + file mappings

res/raw/
├── soft_task_complete.ogg
├── soft_goal_logged.ogg
├── soft_streak_milestone.ogg
├── soft_badge_earned.ogg
├── soft_milestone_hit.ogg
├── playful_task_complete.ogg
├── playful_goal_logged.ogg
├── playful_streak_milestone.ogg
├── playful_badge_earned.ogg
├── playful_milestone_hit.ogg
├── mechanical_task_complete.ogg
├── mechanical_goal_logged.ogg
├── mechanical_streak_milestone.ogg
├── mechanical_badge_earned.ogg
└── mechanical_milestone_hit.ogg
```

### 4.2 Modified Files

| File | Changes |
|------|---------|
| `ui/theme/Tokens.kt` | Extend `Anim` object with new motion specs (additive, non-breaking) |
| `ui/screens/goals/GoalsScreen.kt` | Staggered card entry, count-up stats, bounce chips |
| `ui/screens/goals/GoalDetailScreen.kt` | Spring ring, count-up stats, pulse on new log |
| `ui/screens/tasks/TasksScreen.kt` | Staggered entry, completion bounce |
| `ui/screens/calendar/CalendarScreen.kt` | Month crossfade, day cell pulse |
| `ui/screens/settings/SettingsScreen.kt` | Sound section UI (toggle, pack picker, volume slider) |
| `ui/screens/settings/SettingsViewModel.kt` | Sound preference state management |
| `ui/components/AnimatedProgressBar.kt` | Already using spring — verify no change needed |
| `ui/screens/goals/ProgressRing.kt` | Replace tween(800) with spring, add pulse on change |
| `ui/components/TaskCard.kt` | Add checkmark bounce animation |
| `ui/components/ConfettiOverlay.kt` | Pair confetti with streak milestone sound trigger |
| `ui/MomentumApp.kt` | Add `enterTransition`/`exitTransition` specs to `NavHost` composable routes |
| `di/SoundModule.kt` | **New file** — Hilt module providing SoundManager singleton (follows project pattern: one module per concern) |

### 4.3 Dependencies

**No new library dependencies.** All features use existing framework APIs:
- `SoundPool` — Android framework
- `navigation-compose` animation support — `enterTransition`/`exitTransition` on `composable()` routes (already available in navigation-compose 2.8.5)
- Spring/tween animations — Compose animation APIs already in use

---

## 5. Constraints & Edge Cases

- **Silent/vibrate mode:** `SoundManager` checks `AudioManager.ringerMode` before playing. No sound in silent or vibrate mode regardless of app setting.
- **Sound preloading:** Only the active pack's 5 files are loaded into `SoundPool` at a time. Switching packs unloads the old set and loads the new one.
- **Stagger cap:** Stagger delay capped at 400ms (10 items) to prevent long waits on large goal/task lists.
- **Stagger on list changes:** `staggeredFadeIn` applies only on first composition (initial screen load). Items added dynamically after load (e.g., new goal created) use a single fade-in without stagger delay.
- **countUp precision:** Uses `formatNum()` for display — integers stay integers, decimals get one decimal place.
- **Accessibility / Reduced motion:** Compose animations do NOT automatically honor `Settings.Global.ANIMATOR_DURATION_SCALE`. `MotionPresets.kt` exposes `isReducedMotion(context): Boolean` which reads `Settings.Global.getFloat(contentResolver, ANIMATOR_DURATION_SCALE, 1f)` and returns `true` when the value is `0f`. All `AnimatedModifiers` check this flag — when true, animations snap instantly (duration = 0). Sounds remain unaffected (they're audio, not visual).
- **Performance:** SoundPool limited to 5 simultaneous streams (more than enough — at most 1 event fires at a time). Animation overhead is negligible — Compose recomposition-based.

---

## 6. Release Plan

**Version:** 1.2.0
**Release order (Layered, Bottom Up):**

1. AnimationKit module (MotionPresets, AnimatedModifiers, ScreenTransitions)
2. SoundManager module (SoundManager, SoundEvent, SoundPack, sound assets)
3. Apply to Goals Screen + Goal Detail Screen (highest impact first)
4. Apply to Tasks Screen
5. Apply to Calendar Screen
6. Settings UI for sound controls
7. Integration testing across all screens
8. Version bump to 1.2.0
