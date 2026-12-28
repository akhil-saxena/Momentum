# Play Store listing

Text for **Grow users → Store presence → Main store listing**. Character counts are checked
against Play's limits.

## App name (30/30)

```
Momentum: Goals, Habits, Tasks
```

Alternative, closer to the current name (30/30):

```
Momentum: Goal & Habit Tracker
```

## Short description (80/80)

```
Plan your day, build habits and reach your goals, with notes and a daily journal
```

## Full description (2152/4000)

```
Momentum brings your day together: the tasks you need to do, the habits you are building and the goals you are working towards, in one calm list.

ONE LIST FOR THE DAY
Open the app and see what today holds. Tick off a task, check in a habit or log progress on a goal without hunting through tabs. A small pixel landscape at the top follows the time of day, from sunrise to a starry night.

HABITS THAT STICK
• Daily habits, or only on the days you choose
• One tap to check in, or count up (8 glasses of water)
• Streaks, reminders at the time you pick, and a view of which weekdays you keep best
• Check in straight from the notification or the home-screen widget

GOALS YOU CAN MEASURE
• Set a target and a deadline: 400 km, 12 books, 40 hours
• See how much to do today to stay on track
• Progress charts, milestones, streaks and a projected finish date

TASKS IN THE ORDER YOU WANT
• Due dates, times, repeats and alerts before a task is due
• Flag what is important and break a task into a checklist
• Drag tasks, habits and goals into the order that suits you
• Link tasks to the goal they serve

NOTES AND A PRIVATE JOURNAL
• Quick notes with checklists, pinned to the top or linked to a goal
• A journal entry for each day, with your mood and a photo
• See your mood over the month and what you wrote on this day a year ago
• Lock the journal behind your fingerprint or screen lock
• Export the journal as a PDF or plain text

LOOK BACK AND PLAN AHEAD
• A calendar showing goals, tasks and habits on every day
• A weekly review of what got done and how the days felt
• Search across tasks, goals, habits, notes and the journal

MADE FOR EVERY SCREEN
• Layouts for phones, foldables and tablets, in portrait and landscape
• Light and dark themes
• Home-screen widgets for tasks, goals, habits, notes and quick actions

YOUR DATA STAYS YOURS
Everything you write is stored on your device. Back up to a file or to your own Google Drive whenever you like, and restore on a new phone. No account is needed.

Momentum is built to be quiet and encouraging: soft colours, gentle sounds you can switch off, and small celebrations when you clear the day.
```

## Graphics

| Slot | File | Size |
| --- | --- | --- |
| App icon | `ic_launcher-playstore.png` | 512 x 512 |
| Feature graphic | `feature-graphic.png` | 1024 x 500 |
| Phone screenshots | `screenshots/phone/` (8) | 1080 x 2160 |
| Foldable, unfolded 1:1 | `screenshots/foldable/unfolded-1x1-*.png` (3) | 2000 x 2000 |
| Foldable, unfolded 4:3 | `screenshots/foldable/unfolded-4x3-*.png` (3) | 2400 x 1800 |
| Foldable, folded portrait 10:16 | `screenshots/foldable/folded-10x16-*.png` (3) | 1200 x 1920 |
| 7-inch tablet screenshots | `screenshots/tablet/` (reuse) | 2560 x 1600 |
| 10-inch tablet screenshots | `screenshots/tablet/` (5) | 2560 x 1600 |

Play asks for at least one unfolded screenshot at 1:1 and one at 4:3, and one folded portrait
screenshot at 10:16; the foldable set has three of each, at exactly those shapes. Phone
screenshots are 2:1, the tallest Play accepts, with a 20:9 screen framed inside.

The screenshots are composed by `tools/compose_store_screenshots.py` from the captures in
`screenshots/raw/`.
