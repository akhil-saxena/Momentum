# Momentum App Polish — Design Spec

**Goal:** Transform the working first-draft app into a polished, delightful experience by fixing broken features, adding missing UX feedback, completing half-built flows, and improving visual polish across all screens.

**Scope:** 8 screens + cross-cutting concerns (29 decisions)

---

## 0. Design Foundation — Theme & Branding

### 0.1 Color Identity & Aesthetic
- The app's identity is **rose / light pastel pink** — this is the primary brand color throughout.
- All screens, components, and accents must use this rose theme consistently (buttons, progress bars, chips, FAB, snackbars, selection states).
- Replace any leftover purple (#7C4DFF) references with the rose palette.
- Dark mode should use a darker rose accent, not a completely different palette.
- **Reference palette** (from React Native app): Rose accent `#E88D9B`, Rose light `#FDE8EC`, Rose dark `#E8567A`. Light surface `#FFFFFF` on background `#FAFAF8`. Dark surface `#1A1A1F` on background `#0D0D0F`.

### 0.1.1 Card & Component Aesthetic — Match React Native
The React Native app has a clean, card-based aesthetic. The Android app must match this feel:

**Task cards:**
- Currently tasks are flat rows with no visual boundary — they blend into the background.
- Change to **individual cards** per task: white surface background, subtle shadow (2-3.dp elevation), rounded corners (12.dp), 12-16.dp internal padding.
- Each task card should have: checkbox, title, due date/time, goal color dot + name, recurrence indicator.
- Cards should have slight vertical spacing between them (8.dp gap).
- Completed tasks: card at reduced opacity (0.6f), strikethrough title.

**Goal cards (already card-based, but polish):**
- Current MomentumCard uses 1.dp elevation — keep as-is, it's subtle and correct.
- Ensure goal icon (Feather icon, not text) + color dot are prominent in the card header.

**Bottom sheets / modals:**
- All bottom sheets should have rounded top corners (28.dp), consistent with Material3.
- Generous internal padding (24.dp horizontal, 16.dp vertical).

**General spacing:**
- Use the existing spacing system: xs=4, sm=8, md=12, lg=16, xl=20, xxl=24, xxxl=32.
- Consistent 16.dp horizontal screen margins throughout.
- 12.dp vertical gap between cards in lists.

### 0.2 Theming Architecture — Prepare for Customization
- All color values must be defined as **theme tokens** (MaterialTheme.colorScheme), never hardcoded hex values in composables.
- Extract a `MomentumColorScheme` that maps semantic names (primary, accent, surface, onSurface, etc.) to the rose palette.
- This ensures a future "custom accent/icon" feature can swap the entire palette by changing one scheme object.
- No composable should reference a color literal directly — always go through the theme.

### 0.3 App Icon
- The icon is a **mountain in an "M" shape with a flag on the right peak**.
- Create a vector drawable (ic_launcher_foreground.xml) matching this design in rose/pink tones.
- Adaptive icon with appropriate background color.
- Use the same icon for splash screen, launcher, widget header, and about screen.
- Generate all density PNGs from the vector for legacy support.

### 0.4 Feather Icons — Match React Native App
The original React Native app uses **Feather Icons** throughout. The Android app must match.

**Add Feather icon dependency** (compose-icons or similar library that provides Feather icon set).

**Bottom Navigation tabs** — match React Native exactly:
- Goals tab: Feather `target` (currently Material `FlagCircle` — change)
- Tasks tab: Feather `check-circle` (currently Material `CheckCircle` — similar, switch to Feather)
- Calendar tab: Feather `calendar` (currently Material `CalendarMonth` — switch to Feather)

**Goal icon palette** (ProjectDefaults.ICONS) — use Feather icon names, render as actual Feather icons (not text):
- `target`, `book`, `code`, `briefcase`, `activity`, `award`, `star`, `zap`, `heart`, `globe`, `music`, `pen-tool`
- These are already the correct names — just need to render them as Feather vector icons instead of showing `icon.take(2)` text.

**Badge icons** — use Feather names from React Native:
- `navigation` (First Step), `feather` (Getting Going), `zap` (Week Warrior), `trending-up` (Unstoppable), `award` (Legendary), `edit-3` (Consistent), `shield` (Dedicated), `star` (Centurion), `clock` (Time Keeper), `activity` (Marathon), `cpu` (Deep Worker), `layers` (Multi-tasker)

**UI icons** — use Feather throughout for consistency:
- `chevron-right`, `chevron-left` (navigation), `x` (close/dismiss), `plus` (add), `more-horizontal` (options menu), `trash-2` (delete), `check` (checkmark), `settings` (gear)

---

## 1. Goals Screen (Home Tab)

### 1.1 Delete/Archive Safety
- **Delete** (from ⋮ menu): Show confirmation dialog — "Delete '[goal name]' and all its logs? This can't be undone." with red "Delete" and "Cancel" buttons.
- **Archive** (from ⋮ menu): Archive immediately, show bottom snackbar "Goal archived — UNDO" for 5 seconds. Undo restores the goal.

### 1.2 Action Feedback (App-wide Pattern)
All create/modify/delete actions show a **snackbar** for text confirmation, PLUS **card animations**:
- **New goal created**: Card slides in from bottom of list.
- **Goal archived**: Card fades out + slides away.
- **Goal deleted** (after confirm): Card fades out.
- This pattern applies app-wide: tasks, logs, milestones — snackbar + contextual animation.

### 1.3 Daily Quote
- Quote stays at the top.
- **Pull-to-refresh** on the goals list picks a new random quote.
- **Daily auto-refresh**: On app launch, if the date has changed since the last quote was shown, pick a new random quote. Otherwise keep the same one.
- Store current quote + date in SettingsDao (keys: "current_quote", "quote_date"). If quote_date != today, pick new quote and update both keys.

### 1.4 Empty State with Goal Templates
- When no goals exist, show an engaging empty state:
  - Heading: "What do you want to achieve?"
  - Subtitle: "Track reading, fitness, learning — anything with measurable progress"
  - **Tappable template chips** with pre-fill values:
    - "📚 Read 12 Books" → name: "Read 12 Books", icon: 📚, unit: "books", target: 12
    - "🏃 Run 100km" → name: "Run 100km", icon: 🏃, unit: "km", target: 100
    - "✍️ Write 50 Essays" → name: "Write 50 Essays", icon: ✍️, unit: "essays", target: 50
    - "🧘 Meditate 100 Hours" → name: "Meditate 100 Hours", icon: 🧘, unit: "hours", target: 100
  - Tapping a template navigates to New Goal with fields pre-filled. User can edit before saving.
  - "Create Your First Goal" button below (opens blank New Goal form).

---

## 2. New Goal / Edit Goal

### 2.1 Form Layout Overhaul
The current form layout needs restructuring for clarity and polish:

**Icon & Color — move before goal name:**
- Currently: icon/color button sits next to the name field as an afterthought.
- New layout: **Large icon circle** (showing selected emoji in selected color) at the top of the form, centered. Tap to open IconColorPicker sheet.
- Below it: Goal name TextField.
- This makes the icon feel like the goal's identity, not a side option.

**Icon/Color Picker fixes:**
- Icons currently show `icon.take(2)` (text like "ta", "bo") — not the actual emoji. Fix to display proper emoji or Material icon for each entry.
- Color and icon grids currently overlap on smaller screens (both 80.dp fixed height in LazyVerticalGrid). Give each grid enough height to fit content, or use `wrapContentHeight()`.
- Icons should be visible on goal cards (GoalsScreen), goal detail header, and anywhere the goal is referenced — not just in the picker.

**Remove "More Options" expander:**
- Remove the collapsible toggle entirely. Always show all fields (start date, deadline, rest days, planning mode).
- The form is not long enough to need hiding. Expanding adds friction.

**Date range selector:**
- Replace the two separate OutlinedButtons (Start date / Deadline) with a single **Material3 DateRangePicker**.
- Shows "Start — End" as a single tappable row.
- Opens DateRangePickerDialog where user selects start and end in one flow.
- If only start is needed (no deadline), user can clear the end date.

**Planning mode — vertical layout with descriptions:**
- Replace the horizontal FilterChip row with **vertical radio-style cards**:
  - **Smart Planning** (recommended)
    - "Adapts your daily target based on progress, milestones, and deadline. If you fall behind, it recalculates. If you're ahead, it eases off."
  - **Fixed Planning**
    - "Splits your target evenly across remaining days. Same amount every day regardless of progress."
- Each option is a tappable card with a radio indicator, title, and 1-2 line description.
- "Smart" selected by default.

### 2.2 Inline Validation
- **Name field**: Red outline + "Name is required" when empty and field has been touched.
- **Target field**: "Must be greater than 0" if 0 or negative entered.
- **Deadline**: Warning text if date is in the past.
- Create/Save button stays disabled until validation passes.

### 2.3 Unsaved Changes Dialog
- If user has modified any field and taps back/navigate away, show dialog: "Discard changes?" with "Discard" / "Keep Editing" buttons.
- This includes fields pre-filled from goal templates (Section 1.4) — if user taps a template then immediately backs out, show the dialog.

### 2.4 Remove Duplicate Feature
- Remove the "Duplicate" button from Edit Goal screen entirely.
- Remove the duplicate action from GoalsScreen ⋮ menu.
- Remove `ProjectRepository.duplicate()` and related code.

### 2.5 Rest Days Configuration
- Show below the date range selector (no longer inside "More Options" — always visible).
- **Presets row**: "Every day" (default) / "Weekdays only" / "Custom"
- Selecting "Custom" reveals **day-of-week toggle chips**: S M T W T F S
- Selected chips = rest days (dimmed styling, won't break streak).
- Saved in ProjectEntity.restDays (existing field) using its current JSON array format (e.g., `"[0,6]"` where 0=Sunday).

---

## 3. Goal Detail

### 3.1 Confetti on 100% Completion
- Wire up the existing ConfettiOverlay composable.
- Trigger ONLY when total logged reaches or exceeds the project target (100% completion).
- **Fires once per goal**: Track via a `confettiShown` Boolean on ProjectEntity (default false, requires DB migration to add column). Set true after confetti displays. Subsequent logs above 100% do not re-trigger.
- ConfettiOverlay displays for 2.5 seconds, then auto-dismisses.
- No confetti for milestones, streaks, badges, or daily targets.

### 3.2 Timer — Remove Pomodoro
- Remove the Stopwatch/Pomodoro mode selector toggle.
- Keep Stopwatch only: Start → counts up → Stop → auto-logs elapsed time.
- Simplify TimerWidget to a single-mode component.
- Remove any Pomodoro-related code/UI.

### 3.3 Milestone Management
- **Tap** a milestone chip → opens edit bottom sheet (name, target date, and either target percentage or target units — inferred from which field is non-null on the MilestoneEntity, with a "By %" / "By Units" toggle matching AddMilestoneScreen).
- **Swipe left** on a milestone chip → red delete with undo snackbar "Milestone deleted — UNDO" (consistent with lightweight delete pattern).
- Missed milestones can be edited to a new date (recovery path).

### 3.4 Log Progress Feedback
When user submits a log via SmartLogModal:
- Modal closes.
- **Progress ring** animates from old percentage to new percentage (smooth arc fill, ~500ms).
- **"Today" card numbers** update with a counting animation (old value → new value).
- **Snackbar**: "Logged [amount] [unit] — [new %]% complete"
- **Haptic feedback**: Short vibration on successful log.
- **If daily target is now met**: Stronger haptic + snackbar text "Daily target hit! Logged [amount] [unit]"

### 3.5 Recent Logs — Tap to Edit
- Tap a log entry in the "Recent Logs" section → opens EditLogModal (amount + note).
- No swipe-to-delete on this screen (delete via Log History).
- Add "View All →" link at bottom of recent logs section → navigates to Log History.

### 3.6 Full Task Interaction
- **"+" button** in tasks section → opens QuickTaskSheet pre-linked to this goal (goal field pre-selected and locked).
- **Tap task** → opens TaskDetailSheet (same component as Tasks tab).
- **Checkbox** → toggle completion (with animation — see Tasks section).
- **"View All Tasks →"** link → navigates to Tasks tab filtered by this goal.

---

## 4. Tasks Tab

### 4.1 Due Date Editing in TaskDetailSheet
- Add a **date chip** (matching QuickTaskSheet style) showing current due date.
- Tap → Material3 DatePickerDialog.
- "Clear" option to remove due date.
- Chip shows "No due date" when unset.

### 4.2 Task Swipe Gestures
- **Swipe right** → complete task (green background reveal with check icon). Same completion animation as checkbox tap (strikethrough + fade + haptic).
- **Swipe left** → delete task (red background reveal with trash icon). Shows confirmation dialog (consistent with 4.3 below).
- Use `SwipeToDismissBox` (Material3) or equivalent.
- Swipe thresholds: ~30% of card width to trigger action.
- Background color + icon peek as user drags, snaps back if not past threshold.

### 4.3 Task Delete Confirmation
- Delete button in TaskDetailSheet OR swipe-left shows confirmation dialog: "Delete this task?" with "Delete" / "Cancel".
- Consistent with goal delete pattern.

### 4.4 Task Completion Animation
- **Checkbox** fills with animated check mark.
- **Title** gets animated strikethrough (line draws across, ~300ms).
- **Row** fades to 50% opacity.
- After ~1s delay, row **slides down** to "Completed" section with animation.
- **Haptic feedback**: Light tap on completion.
- Uncompleting: reverse animation (fade in, strikethrough removes, slides back to active).

### 4.5 Due Time Picker
- Add optional time field to QuickTaskSheet and TaskDetailSheet.
- Shows as a chip next to the date chip: "3:00 PM" or "No time".
- Tap → Material3 TimePickerDialog.
- Stored in TaskEntity.dueTime (existing field).
- Task display shows time when set: "Mar 20 at 3:00 PM".

### 4.6 Basic Task Recurrence
- Add recurrence selector to QuickTaskSheet and TaskDetailSheet.
- Options: **None** (default) / **Daily** / **Weekly** / **Monthly**
- Shown as a chip row.
- When a recurring task is completed:
  - Mark current instance complete.
  - Auto-create next occurrence with appropriate due date (tomorrow / next week / next month).
  - If original task has no due date, next occurrence also has no due date (user manually completes each time).
  - New task gets same title, notes, goal link, recurrence setting.
- Stored in TaskEntity.recurring (existing field — values: "none", "daily", "weekly", "monthly").
- Recurrence selector available regardless of whether due date is set.

---

## 5. Calendar

### 5.1 Today Indicator
- Small accent-colored dot rendered below today's date number in the calendar grid.
- Dot is visible regardless of whether the day has activity (doesn't conflict with progress circles).
- Only shown when viewing the current month.

### 5.2 DayDetailSheet — Read-only with Links
- Keep DayDetailSheet as read-only (current behavior).
- Add "Edit in Log History →" link for each goal's log entries.
- Tapping the link navigates to LogHistoryScreen filtered/scrolled to that date.
- Tasks in DayDetailSheet: checkbox toggles completion (already works).

### 5.3 Block Negative Log Values
- SmartLogModal and EditLogModal: validate amount > 0.
- Show inline error "Amount must be greater than 0" if user enters 0 or negative.
- Log button disabled until valid amount entered.
- Apply in all log entry points (SmartLogModal, EditLogModal, BatchLogModal is removed).

---

## 6. Log History

### 6.1 Log Delete — Undo Snackbar
- Tapping delete icon removes log immediately.
- Show bottom snackbar: "Log deleted — UNDO" for 5 seconds.
- Undo re-inserts the log entry.
- No confirmation dialog (logs are lightweight).

### 6.2 Remove BatchLogModal
- Remove the batch add icon from Log History header.
- Remove BatchLogModal composable and related ViewModel code.
- Users log day-by-day via Goal Detail or Calendar DayDetailSheet.

---

## 7. Settings

### 7.0 Settings Access — Global, Not Just Goals
- Currently the settings gear icon only appears on GoalsScreen top bar.
- **Move settings to bottom nav** or a persistent top-right icon on all three tabs.
- Recommended: Keep the gear icon in the top app bar, but show it on **all three tab screens** (Goals, Tasks, Calendar) — not just Goals.
- Same `navController.navigate("settings")` from each.

### 7.1 Settings Screen Structure — Clean & Minimal
Reorganize settings into clear sections with dividers. Remove clutter.

**Layout (top to bottom):**

**Appearance**
- Theme: System / Light / Dark (segmented button, single row)

**Notifications**
- Daily Reminder toggle + time (single row: "Daily Reminder · 8:00 PM" with toggle)

**Backup**
- Google Drive (shows account email if signed in, "Not connected" if not)
  - Tap → opens backup detail: last backup time, Backup Now, Restore, Sign Out
- Export Data (JSON) — single tap, share sheet
- Export Data (CSV) — single tap, share sheet

**Data**
- Delete All Data (red text, two-step confirmation)

**About**
- Version: 1.0.0 (build number)
- Terms of Service (tap → inline text screen)
- Privacy Policy (tap → inline text screen)

That's it. No more, no less.

### 7.2 Three-way Theme Selector
- Segmented button in the Appearance section: **System** / **Light** / **Dark**.
- Default: "System" (follows device setting).
- Store selection in SettingsDao (key: "theme_mode", values: "system", "light", "dark").
- Theme.kt reads from SettingsDao on startup and observes changes via Flow.
- **DAO change needed**: Add `@Query` returning `Flow<SettingsEntity?>` to SettingsDao (currently only has suspend functions).
- Theme changes apply immediately without app restart.

### 7.3 Google Drive Auto Backup + Manual Restore
> **Note:** This is the highest-complexity item in the spec. Requires Google Cloud Console setup (OAuth client, Drive API enabled), Google Sign-In integration, and WorkManager scheduling. Should be planned as its own dedicated task.

- **Google Sign-In** with Drive file scope (user's own Drive, visible folder).
- **Auto backup**:
  - Daily backup via WorkManager (PeriodicWorkRequest, 24h interval).
  - Also triggers on significant changes (e.g., new goal created, or 10+ logs added since last backup).
  - Uploads JSON backup to a "Momentum Backups" folder in user's Drive.
  - Filename: `momentum-backup-YYYY-MM-DD.json`
  - Keep last 7 backups, auto-delete older ones.
  - Settings shows "Last backup: [relative time]" (e.g., "2 hours ago").
- **Manual restore**:
  - "Restore from Drive" button → shows list of available backups with dates.
  - User picks one → confirmation dialog "This will replace all current data. Continue?"
  - Restores data, restarts app state.
- **Sign-out** option to disconnect Drive account.

### 7.4 Delete All Data — Two-step Confirmation
- First dialog: "This will permanently delete all goals, tasks, logs, milestones, and settings."
  - Buttons: "Continue" / "Cancel"
- Second dialog: "Are you really sure? This cannot be undone."
  - Buttons: red "Delete Everything" / "Cancel"

### 7.5 Notifications — Verify + Fix
- Verify NotificationUtils.scheduleDailyReminder() actually fires.
- Add runtime permission request for POST_NOTIFICATIONS (required Android 13+).
- Create proper notification channel ("Daily Reminders").
- Show current reminder time in settings row: "Daily Reminder · 8:00 PM".
- TimePicker shows current set time when opened (not default).
- Notification content: "Time to log your progress! You have [N] goals to work on today."

### 7.6 Terms of Service & Privacy Policy
- Add two simple screens accessible from About section.
- **Terms of Service**: Basic text covering: app is provided as-is, user data stays on device (unless backed up to their own Drive), no warranties, user is responsible for their data.
- **Privacy Policy**: Basic text covering: no data collection, no analytics, no third-party tracking, data stored locally on device, Google Drive backup only with user's explicit consent to their own account, no data shared with anyone.
- Both are plain scrollable text screens (no web views, no external links).
- Keep the text short and honest — this is a personal productivity app, not a SaaS platform.

---

## 8. Home Screen Widget

### 8.1 Polish Existing Widget
- Add LinearProgressIndicator per goal (Glance supports this).
- Show "Last updated: [time]" footer.
- Auto-refresh when app logs progress (send broadcast on log, widget receiver updates).
- Tap a specific goal → deep link to GoalDetailScreen (not just MainActivity).

### 8.2 Quick Log from Widget
- Small "+" button next to each goal on the widget.
- Tap → opens a minimal Activity/dialog (not full app): just amount TextField + "Log" button.
- Pre-selects the tapped goal.
- On save: logs progress, updates widget, shows brief toast "Logged [amount]".
- Activity finishes immediately — user stays on home screen.

---

## 9. Cross-cutting

### 9.1 Animated Splash Screen
- Use Android 12+ SplashScreen API with animated icon.
- Animation: progress ring filling (circular arc, 0→100%), max 1 second.
- Transitions to Goals screen.

### 9.2 High-res App Icon
- See Section 0.3 for icon design spec (mountain "M" with flag, rose tones).
- Replace all pixelated PNGs with vector-generated versions.
- Update splash screen to use the same high-res icon.

### 9.3 Swipe Between Tabs
- Use `HorizontalPager` (Compose Foundation) paired with the bottom `NavigationBar`.
- Swiping left/right on the main content area navigates between Goals ↔ Tasks ↔ Calendar tabs.
- Pager state syncs bidirectionally with bottom nav: tap a tab → pager animates to it; swipe pager → bottom nav indicator follows.
- Smooth animation on transition (default `HorizontalPager` spring).
- Each page is lazy-loaded (only compose adjacent pages).

### 9.4 App-wide Patterns (established by decisions)
- **Destructive delete** → confirmation dialog (goals, tasks).
- **Lightweight delete** → undo snackbar (archive, logs, milestones).
- **Success feedback** → snackbar + contextual animation + haptic where appropriate.
- **Negative values** → blocked with inline validation.
- **Unsaved changes** → discard dialog on back press.
- **Swipe gestures** → swipe-right to complete, swipe-left to delete (tasks, milestones).
