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

## Full description (2890/4000)

```
Momentum brings your day together: the tasks you need to do, the habits you are building and the goals you are working towards, in one calm list.

ONE LIST FOR THE DAY
Open the app and see what today holds. Tick off a task, check in a habit or log progress on a goal from the same list. Swipe sideways to look at yesterday or tomorrow. A small pixel landscape at the top follows the time of day, from sunrise to a starry night.

EVERYTHING ONE TAP AWAY
A bar at the bottom holds Today, Tasks, Habits and Goals. Pull it up for Notes, Journal, Calendar, Search and Settings, and arrange both rows the way you like. The plus button starts a task, habit, goal, note or journal entry from anywhere.

HABITS THAT STICK
• Daily habits, or only on the days you choose
• One tap to check in, or count up (8 glasses of water)
• Streaks, reminders at the time you pick, and a view of which weekdays you keep best
• Check in straight from the reminder or the home-screen widget

GOALS YOU CAN MEASURE
• Set a target and a deadline: 400 km, 12 books, 40 hours
• See how much to do today to stay on track
• Progress charts, milestones, streaks and a likely finish date

TASKS IN THE ORDER YOU WANT
• Due dates, times, repeats and reminders before a task is due
• Flag what is important and break a task into a checklist
• Move late tasks to today in one tap, or push one to tomorrow from its reminder
• Drag tasks, habits and goals into the order that suits you

NOTES, YOUR WAY
• Headings, bullets and numbered lists, with an optional checklist
• Colours to tell notes apart, a photo, and an archive for the ones you are done with
• Pin a note, link it to a goal, or turn it into a task

A PRIVATE JOURNAL
• An entry for each day, with your mood, photos, tags and where you were
• See what you got done that day beside what you wrote
• A month of moods, your writing streak, and what you wrote on this day a year ago
• Lock the journal behind your fingerprint or screen lock

LOOK BACK AND PLAN AHEAD
• A calendar showing goals, tasks and habits on every day
• A weekly review of what got done and how the days felt
• Search across tasks, goals, habits, notes and the journal

MADE FOR EVERY SCREEN
• Layouts for phones, foldables, tablets and Chromebooks, in portrait and landscape
• Two looks, each light or dark: Meadow, under a painted sky, and Rose, the original in white or black with pink
• Home-screen widgets for tasks, goals, habits, notes and shortcuts

YOUR DATA STAYS YOURS
Everything you write is stored on your device. Back up to a file or to your own Google Drive, with or without photos, and restore on a new phone. Export your journal or goal progress to read elsewhere. Deleting something offers an undo. No account is needed.

Momentum is built to be quiet: soft colours, gentle sounds and touch feedback you can turn down or off, and a small pixel celebration when you reach a goal.
```

## Release notes for 1.4.0 (437/500)

```
What's new in 1.4.0

• The original look is back: Rose, in white or black with pink. Choose it in Settings, under Theme
• A new theme menu with previews; both looks can follow your phone's light and dark
• Logging from a widget opens as a drawer
• The plus button moves out of the way as you scroll
• The first card in a list is no longer faded
• Likely finish dates are easier to read, with an explanation
• Midnight is replaced by Dark
```

## Release notes for 1.3.2 (195/500)

```
What's new in 1.3.2

• When everything in Tasks, Habits, Goals or Notes is archived, the page now says so
• Archived tasks can always be opened and brought back, even when no other tasks are left
```

## Release notes for 1.3.1 (387/500)

```
What's new in 1.3.1

• Google Drive keeps one backup and updates it, instead of adding a new file each day
• The daily backup runs even if you have not opened Settings, and "Last backup" stays up to date
• If Drive access is missing, Momentum asks for it and carries on
• Clearer messages when a backup or restore does not work
• No more flicker behind the bottom bar when you pull it up
```

## Release notes for 1.3.0 (496/500)

```
What's new in 1.3.0

• A new bottom bar: pull it up for Notes, Journal, Calendar, Search and Settings, and arrange it your way
• The plus button now creates a task, habit, goal, note or journal entry
• Notes gain lists, colours, photos and an archive
• The journal gains tags, places, several photos and insights
• Swipe Today's list to change day; long-press anything for more
• Undo after deleting; move late tasks to today in one tap
• Simpler Settings, quieter touch feedback, clearer wording
```

## Graphics

| Slot | File | Size |
| --- | --- | --- |
| App icon | `ic_launcher-playstore.png` | 512 x 512 |
| Feature graphic | `feature-graphic.png` | 1024 x 500 |
| Phone screenshots | `screenshots/phone/1` to `9` (Play takes 8) | 1080 x 2160 |
| Foldable, unfolded 1:1 | `screenshots/foldable/unfolded-1x1-*.png` (3) | 2000 x 2000 |
| Foldable, unfolded 4:3 | `screenshots/foldable/unfolded-4x3-*.png` (3) | 2400 x 1800 |
| Foldable, folded portrait 10:16 | `screenshots/foldable/folded-10x16-*.png` (3) | 1200 x 1920 |
| 7-inch tablet screenshots | `screenshots/tablet/` (reuse) | 2560 x 1600 |
| 10-inch tablet screenshots | `screenshots/tablet/` (5) | 2560 x 1600 |
| Chromebook screenshots | `screenshots/desktop/` (5) | 1920 x 1080 |

Play asks for at least one unfolded screenshot at 1:1 and one at 4:3, and one folded portrait
screenshot at 10:16; the foldable set has three of each, at exactly those shapes. Phone
screenshots are 2:1, the tallest Play accepts, with a 20:9 screen framed inside. Play takes at most
eight of them, so `9-rose.png` goes in place of one of the others (`8-review.png` is the one to drop).
`10-rose-page.png` shows six Rose screens on one page (1920 x 3200) and is meant for sharing.

The screenshots are composed by `tools/compose_store_screenshots.py` from the captures in
`screenshots/raw/`.

## Changes to declare in Play Console for 1.3.0

- **Privacy policy:** `privacy-policy.md` changed (places in the journal, photos on notes, the
  choice to leave photos out of backups). Publish the new text wherever the policy is hosted.
- **Permissions:** the app now asks for location, approximate (`ACCESS_COARSE_LOCATION`) or
  precise (`ACCESS_FINE_LOCATION`), only when someone taps "My area" or "My exact place" on a
  journal entry. It is used in the foreground only, and only the resulting place name is
  kept, on the device.
- **Data safety:** nothing new leaves the device, so the answers do not change. If Play asks
  about location because of the permission: it is not collected or shared; it is processed on
  the device to name a place.
