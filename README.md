<p align="center"><img src="store-listing/ic_launcher-playstore.png" width="96" alt=""></p>

<h1 align="center">Momentum</h1>

<p align="center">Tasks, habits, goals, notes and a private journal, in one calm Android app.</p>

<p align="center">
  <a href="https://github.com/akhil-saxena/Momentum/releases/latest">Download</a> ·
  <a href="ARCHITECTURE.md">Architecture</a> ·
  <a href="https://momentum-488506.web.app/privacy">Privacy</a>
</p>

<p align="center">
  <a href="https://github.com/akhil-saxena/Momentum/actions/workflows/ci.yml"><img src="https://github.com/akhil-saxena/Momentum/actions/workflows/ci.yml/badge.svg?branch=master" alt="Build status"></a>
</p>

<p align="center">
  <img src="store-listing/screenshots/phone/1-today.png" width="23%" alt="Today: the day's tasks, habits and goals in one list">
  <img src="store-listing/screenshots/phone/2-habits.png" width="23%" alt="Habits">
  <img src="store-listing/screenshots/phone/4-goals.png" width="23%" alt="Goals">
  <img src="store-listing/screenshots/phone/5-journal.png" width="23%" alt="Journal">
</p>

## What it does

- **Today.** The day's tasks, habits and goals in one list. Swipe to change day.
- **Goals.** Set a target and a deadline, and see how much to do today to stay on track. The daily target adapts as you get ahead or fall behind.
- **Habits.** Daily or on chosen days, once or counted, with streaks and reminders.
- **Tasks.** Due dates, repeats, checklists and reminders.
- **Notes.** Headings, lists, colours, photos and an archive.
- **Journal.** One entry a day, with mood, photos, tags and places, behind your fingerprint if you like.
- **Everywhere.** Home-screen widgets, light and dark themes, and layouts for phones, foldables, tablets and Chromebooks.

Everything you write stays on your device. Backups go to a file, or to your own Google Drive if you turn that on. The app uses Firebase Analytics for anonymous usage events, and never sends anything you write.

## Build it

You need JDK 17 and the Android SDK (API 36). The app runs on Android 8.0 and later.

```
git clone https://github.com/akhil-saxena/Momentum.git
cd Momentum
cp app/google-services.example.json app/google-services.json
./gradlew :app:assembleDebug
```

The example Firebase file has no working keys. The app builds and runs with it, but Google Drive sign-in and analytics need a Firebase project of your own.

Run the unit tests with `./gradlew :app:testDebugUnitTest`. To sign a release build, copy `keystore.properties.example` to `keystore.properties` and fill it in.

## How it is built

Kotlin, Jetpack Compose and Material 3, with Room, Hilt and WorkManager. The rules for targets, streaks, habits and milestones live in an engine layer of plain Kotlin with no Android code, so they are tested without a device. [ARCHITECTURE.md](ARCHITECTURE.md) explains the rest.

| Folder | What is in it |
|---|---|
| `app/` | The app and its tests |
| `docs/` | A sample backup and font license |
| `store-listing/` | Play Store text, images and the privacy policy |
| `tools/` | Scripts that make the icons, sounds, store images and privacy page |
| `web/` | The hosted privacy page |

## Contributing

Bug reports and ideas are welcome as [issues](https://github.com/akhil-saxena/Momentum/issues). For a code change, open an issue first if it is more than a small fix, keep the pull request to one thing, and run the unit tests before sending it.

## License

[MIT](LICENSE). The bundled font, Plus Jakarta Sans, is under the [SIL Open Font License](docs/licenses/PlusJakartaSans-OFL.txt). The line icons of the Rose themes are [Feather](docs/licenses/Feather-MIT.txt) (MIT), with a few from [Lucide](docs/licenses/Lucide-ISC.txt) (ISC).
