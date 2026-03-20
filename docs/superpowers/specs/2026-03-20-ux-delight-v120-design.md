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
| `countUp(from, to, duration)` | Animated number | Tween, configurable duration | Stat counters on appear |
| `progressFill` | Spring | Medium bouncy damping, low stiffness | Progress bars and rings |
| `bounce` | Overshoot spring | High damping, medium stiffness | Checkmarks, FABs, badges |
| `pulse` | Scale cycle | 1.0 → 1.05 → 1.0, 400ms | Attention/change indicator |

### 1.2 Composable Modifiers (`ui/animation/AnimatedModifiers.kt`)

| Modifier | Parameters | Behavior |
|----------|-----------|----------|
| `staggeredFadeIn(index, visible)` | Item index, visibility state | Fade + slide-up with stagger delay per index |
| `bounceOnClick()` | None | Scale 1.0 → 0.95 on press, spring back to 1.0 on release |
| `pulseOnChange(key)` | Key to observe | Pulse animation when key value changes |

### 1.3 Shared Element Transitions (`ui/animation/SharedTransitions.kt`)

Wraps Compose `SharedTransitionLayout` + `AnimatedContent` (available in Compose 1.7+ via current BOM).

| Component | Transition |
|-----------|-----------|
| `SharedGoalCard` | Progress ring + goal icon animate from list card position/size to detail header position/size |
| `SharedProgressRing` | Ring morphs size and position across screens |

**Integration:** `MomentumApp.kt` wraps the nav host with `SharedTransitionLayout`.

---

## 2. SoundManager — Audio Infrastructure

A Hilt singleton service (`ui/sound/`) managing sound playback with pack selection, volume control, and opt-out.

### 2.1 SoundManager (`ui/sound/SoundManager.kt`)

- Wraps Android `SoundPool` for low-latency playback
- Preloads all sounds for the active pack on initialization
- API: `play(event)`, `setPack(pack)`, `setVolume(0f..1f)`, `setEnabled(Boolean)`
- Reads/writes preferences via `SettingsDao` — persists pack choice, volume, and enabled state
- Respects system silent/vibrate mode automatically (checks `AudioManager.ringerMode`)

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

Options for creating the 15 sound files:
- Royalty-free from freesound.org (Soft pack)
- Generated with jsfxr/sfxr (Playful and Mechanical packs)
- All files must be short (<1s), low-bitrate `.ogg` format

---

## 3. Screen-by-Screen Application

### 3.1 Goals Screen (Dashboard)

| Element | Animation | Sound |
|---------|-----------|-------|
| Goal cards on load | `staggeredFadeIn` with 40ms delay per card | — |
| Progress bars | Switch from tween to `progressFill` spring | — |
| Total logged / daily target / streak | `countUp` from 0 to value on appear | — |
| Quote card | Fade-in + slight upward drift on load and refresh | — |
| Tag chips | `bounceOnClick` modifier on selection | — |
| Badge earned | `bounce` animation on new badge | `BADGE_EARNED` |

### 3.2 Goal Detail Screen

| Element | Animation | Sound |
|---------|-----------|-------|
| Screen entry | Shared element transition from goal card (ring + icon) | — |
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
| Month switch | Crossfade between months (not instant swap) | — |
| Today's cell | `pulseOnChange` when data updates | — |
| Day detail sheet | `enterScreen` slide-up | — |

### 3.5 Settings Screen — Sound Section

New section added below the existing Theme section:

| Control | Behavior |
|---------|----------|
| Sound toggle | On/off switch, default: on |
| Sound pack picker | Radio group: Soft / Playful / Mechanical |
| Preview button | Per-pack button that plays all 5 sounds with 300ms gaps |
| Volume slider | 0%–100%, plays sample sound on release |

---

## 4. File Structure

### 4.1 New Files

```
ui/animation/
├── MotionPresets.kt          # Spring specs, tween curves, stagger logic, countUp
├── AnimatedModifiers.kt      # staggeredFadeIn, bounceOnClick, pulseOnChange
└── SharedTransitions.kt      # SharedGoalCard, SharedProgressRing wrappers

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
| `ui/screens/goals/GoalDetailScreen.kt` | Shared element transitions, spring ring, count-up stats |
| `ui/screens/tasks/TasksScreen.kt` | Staggered entry, completion bounce |
| `ui/screens/calendar/CalendarScreen.kt` | Month crossfade, day cell pulse |
| `ui/screens/settings/SettingsScreen.kt` | Sound section UI (toggle, pack picker, volume slider) |
| `ui/screens/settings/SettingsViewModel.kt` | Sound preference state management |
| `ui/components/AnimatedProgressBar.kt` | Replace tween with spring animation |
| `ui/components/ProgressRing.kt` | Replace tween with spring, add pulse on change |
| `ui/components/TaskCard.kt` | Add checkmark bounce animation |
| `ui/components/ConfettiOverlay.kt` | Pair confetti with streak milestone sound trigger |
| `ui/MomentumApp.kt` | Wrap nav host with `SharedTransitionLayout` |
| `di/AppModule.kt` | Provide SoundManager singleton |

### 4.3 Dependencies

**No new library dependencies.** All features use existing framework APIs:
- `SoundPool` — Android framework
- `SharedTransitionLayout` — Compose 1.7+ (available via current BOM 2024.12.01)
- Spring/tween animations — Compose animation APIs already in use

---

## 5. Constraints & Edge Cases

- **Silent/vibrate mode:** `SoundManager` checks `AudioManager.ringerMode` before playing. No sound in silent or vibrate mode regardless of app setting.
- **Sound preloading:** Only the active pack's 5 files are loaded into `SoundPool` at a time. Switching packs unloads the old set and loads the new one.
- **Stagger cap:** Stagger delay capped at 400ms (10 items) to prevent long waits on large goal/task lists.
- **Shared transitions fallback:** If a goal card scrolls offscreen before detail loads, transition gracefully degrades to standard `enterScreen` slide-up.
- **countUp precision:** Uses `formatNum()` for display — integers stay integers, decimals get one decimal place.
- **Accessibility:** Animations respect `Settings.Global.ANIMATOR_DURATION_SCALE`. If user has "Remove animations" enabled in Android settings, all motion collapses to instant. Sounds remain unaffected (they're audio, not visual).
- **Performance:** SoundPool limited to 5 simultaneous streams (more than enough — at most 1 event fires at a time). Animation overhead is negligible — Compose recomposition-based.

---

## 6. Release Plan

**Version:** 1.2.0
**Release order (Layered, Bottom Up):**

1. AnimationKit module (MotionPresets, AnimatedModifiers, SharedTransitions)
2. SoundManager module (SoundManager, SoundEvent, SoundPack, sound assets)
3. Apply to Goals Screen + Goal Detail Screen (highest impact first)
4. Apply to Tasks Screen
5. Apply to Calendar Screen
6. Settings UI for sound controls
7. Integration testing across all screens
8. Version bump to 1.2.0
