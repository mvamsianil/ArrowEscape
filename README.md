<img src="docs/icon-512.png" width="96" align="left" alt="Skedarrow icon">

# Skedarrow

![Version](https://img.shields.io/badge/version-5.3.0-4ECDC4)
![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-FFD166)
![Kotlin](https://img.shields.io/badge/Kotlin-2.3.0-9B8CFF)

A minimalistic, completely free to play arrow puzzle game for Android. Tap an arrow to send it flying off the board, but only if its path is clear. The levels are generated and can always be solved. The game has hearts, hints, star ratings and synthesized sound effects. It's written in pure Kotlin. The only library is Google's, for the ads.

<br clear="left">

**Current version: 5.3.0** · [Download the APK](releases/Skedarrow.v5.3.0.apk) · Developer: **Vamsi** ([mvamsianil@gmail.com](mailto:mvamsianil@gmail.com))

---

## Screenshots

| Main menu | Gameplay | Blocked move |
|:---:|:---:|:---:|
| <img src="docs/screenshots/01-menu.png" width="240"> | <img src="docs/screenshots/02-gameplay.png" width="240"> | <img src="docs/screenshots/03-blocked.png" width="240"> |
| Level, stars, points · daily puzzle | Level 3 brings the first paper planes | The blocker flashes red and you lose a heart |

| Paper plane jumps | In-game menu | Paused | Level cleared |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/04-flying.png" width="180"> | <img src="docs/screenshots/05-menu-dropdown.png" width="180"> | <img src="docs/screenshots/06-paused.png" width="180"> | <img src="docs/screenshots/07-cleared.png" width="180"> |
| It flies over one piece in its way | Sound, theme, pause, skip, main menu, help and privacy policy | Resume or go to the main menu | Stars depend on your mistakes |

| All levels | Daily puzzle | Zoomed in | Super Extreme (level 500) |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/09-levels.png" width="180"> | <img src="docs/screenshots/11-daily.png" width="180"> | <img src="docs/screenshots/10-zoom.png" width="180"> | <img src="docs/screenshots/08-hard-level.png" width="180"> |
| Stars and difficulty of every level | Cleared dates, and any you missed | Pinch or tap the magnifier | 228 pieces and one life |

| Blocks and paper planes | Hold to see the path |
|:---:|:---:|
| <img src="docs/screenshots/23-night.png" width="240"> | <img src="docs/screenshots/12-path.png" width="240"> |
| Planes can jump over one piece, blocks need a clear path | Holding an arrow never costs a heart |

| Modes | Strict | Trophies | A new trophy |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/24-modes.png" width="180"> | <img src="docs/screenshots/25-strict.png" width="180"> | <img src="docs/screenshots/26-trophies.png" width="180"> | <img src="docs/screenshots/27-trophy.png" width="180"> |
| Pictures, Zen, Timer, Strict and trophies | One wrong tap ends the board | One for each month of daily puzzles | Silver takes 20 puzzles in a month |

| Album | A picture in progress | In the album | Timer |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/28-album.png" width="180"> | <img src="docs/screenshots/29-picture.png" width="180"> | <img src="docs/screenshots/30-picture-cleared.png" width="180"> | <img src="docs/screenshots/31-timer.png" width="180"> |
| 30 pictures on four pages | Every piece has the colour of its pixel | The name stays a surprise until the end | A wrong tap costs 2 seconds |

| How to play | Privacy policy | New life |
|:---:|:---:|:---:|
| <img src="docs/screenshots/15-how-to-play.png" width="240"> | <img src="docs/screenshots/17-privacy-policy.png" width="240"> | <img src="docs/screenshots/16-new-life.png" width="240"> |
| In the ⚙ menu. It also explains the difficulty colours | Also in the ⚙ menu, and in [PRIVACY.md](PRIVACY.md) | Use a free heart, an ad or 10 points to carry on from the same board |

### Themes

Tap **Theme** in the ⚙ menu, on the home screen or during a level, to change the theme. The colour of an arrow shows its direction.

| Night | Light | Ocean | Forest |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/23-night.png" width="180"> | <img src="docs/screenshots/18-light.png" width="180"> | <img src="docs/screenshots/14-ocean.png" width="180"> | <img src="docs/screenshots/19-forest.png" width="180"> |

| Sunset | Candy | Midnight | Colour-blind (Okabe-Ito) |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/20-sunset.png" width="180"> | <img src="docs/screenshots/21-candy.png" width="180"> | <img src="docs/screenshots/22-midnight.png" width="180"> | <img src="docs/screenshots/13-colour-blind.png" width="180"> |

---

## How to play

1. The board is full of blocks with arrows pointing **up, down, left or right**.
2. Tap one. If nothing is between it and the edge of the board, it **flies away**.
   A **paper plane** can jump over one piece in its way, even one that points straight at it. Two in the way block it.
3. If another arrow is in the way, the move is **blocked**. The blocking arrow flashes red and you **lose a heart**.
   Not sure? **Hold** the arrow to see its path without tapping it.
4. Clear every arrow to finish the level. You have **3 hearts** per level, or just **1** on Extreme and Super Extreme levels.

**Stars:** 3 stars for no mistakes, 2 stars for one mistake, 1 star for two mistakes.

**Time:** a timer runs while you play. Your fastest clear on each difficulty is your **Personal Best (PB)** for it.

**Hint** (3 per level, 1 on Extreme and Super Extreme) highlights an arrow you can tap safely. **Pause** stops the timer. **Restart** resets the current level, after asking you to confirm.

---

## Features

- **5,000 levels that can always be solved.** Each level comes from a fixed seed, so level *N* is always the same board.
- **Paper planes.** From level 3 on, some pieces are planes that can jump over one other piece. Nearly every board needs at least one jump.
- **Six difficulty tiers:** Easy, Medium, Hard, Super Hard, Extreme and Super Extreme, on boards from 7×7 to 15×19 (see [Difficulty tiers](#difficulty-tiers)).
- **Leave a level at any time.** The back button pauses it. **Main menu** keeps it, and the home screen offers **Continue**. Restart asks first, so a stray tap can't wipe a level in progress.
- **You can never get stuck.** Whatever order you tap in, the board can still be cleared (see [How levels are generated](#how-levels-are-generated)).
- **Timer and personal bests.** Each difficulty has one PB, shown next to the timer, on the menu and when you clear a level. Any level of that difficulty can beat it, replays included. Daily puzzles have no timer and no PB. The clock stops on the Pause screen, in confirmation popups and when you leave the app, and the arrows are hidden meanwhile.
- **Zoom.** Pinch to zoom in up to 3×, and drag to move around. On boards from 10×10 up, the magnifier button does it with one tap.
- **Daily puzzle, calendar and streak.** Each date has one of the first 500 levels as its puzzle. It's the same for everyone and picked on the device, so it works offline. Mondays are Easy and it builds up to Extreme on Sundays, and a puzzle only comes back after 50 weeks or more. The calendar shows the dates you've cleared, with their stars. You can play any date back to the start of the month in which you installed the game. Clear puzzles on consecutive days to build a streak. Catching up on older dates marks them as cleared, but doesn't add to the streak. A puzzle you leave halfway is kept, and tapping its date lets you continue or restart it. A cleared one can be replayed.
- **Pictures.** 30 pictures of fruits, animals, vehicles and objects. Every piece is a pixel in its colour, and a faint picture stays behind when the pieces leave. Cleared ones go into the album with their stars. You have 3 hearts and 3 hints, and new lives work as in levels.
- **Timer.** One board against the clock, at a difficulty you choose. The time is your own average per piece at that difficulty plus 15%, or a standard time until you have 3 timed wins there. Wins in levels and in Timer both count for your average. A wrong tap costs 2 seconds.
- **Zen.** Boards without hearts, a timer, stars or points. A wrong tap only nudges the piece. Hints are unlimited, there are three sizes, and **New** brings another board at once.
- **Strict.** Super Hard boards with one heart, no hints and no new lives. 3 wins earn the first free heart, and 5 wins every later one. They don't have to be in a row, and losing a board costs no wins.
- **Free hearts.** Use one when your hearts run out in a level or a picture. All hearts come back, 3 stars are possible again and the win streak goes on. You can hold 3.
- **Monthly trophies.** Bronze for 10 daily puzzles in a month, silver for 20 and gold for all of them. Puzzles you clear later count too.
- **Reminder.** If you turn it on, a notification comes at about 8 PM when the daily puzzle is still open. It names your next goal, such as "2 more puzzles for your silver trophy". After 7 reminders without a visit it stops until you play again.
- **Help for new players.** Levels 1 and 3 show a tip until you clear them, and **How to play** is in the ⚙ menu.
- **Win streak.** Every new level you clear in a row adds 1, however many hearts you have left. It ends if you restart after losing a heart, give up when your hearts run out, or skip a level. Restart, Skip and leaving after your hearts run out warn you first. Replays and daily puzzles don't count. Tap the flame to see what it means, and tap it again to close the message.
- **New lives.** When you run out of hearts, watch an ad or use 10 points, as often as you need. You carry on from the same board with one heart, and the win streak goes on. A level finished that way earns 1 star.
- **Points.** Each daily puzzle gives 1 point the first time you clear it, missed dates included. You can hold up to 20, enough for two lives. Tap the balance on the home screen or in the calendar to see how points work.
- **Ads.** One is shown after every 3 finished games, when you leave the result. A game counts when it's cleared, or left after the hearts run out; daily puzzles and boards in Modes count too. In Zen the ads are also at least 5 minutes apart. The other kind is the one you choose to watch for a new life. The game works offline, and an ad that can't be loaded is shown at the next chance.
- **Guide lines.** Hold an arrow to see a line along its path to the edge. Letting go doesn't tap it.
- **Eight themes:** Night, Light, Ocean, Forest, Sunset, Candy, Midnight and Colour-blind. An arrow's colour shows its direction. **Theme** in both ⚙ menus changes them, and the choice is saved.
- **Level list.** *All levels* on the home screen shows 50 levels per page with their stars and difficulty. Tap one to play it, and swipe or use the arrows to change page. The double arrows jump 500 levels.
- **Skip a level** you're stuck on, from the ⚙ menu or after running out of hearts. You can have 3 skipped levels at a time. Clearing one gives the skip back.
- **Progress is saved.** Unlocked levels, your best stars per level, your PBs and the level you're in the middle of (with its time) are stored on the device.
- **Home menu (⚙)** with Sound, Vibration and Reminder switches, the theme, How to play, the privacy policy and the version. Back on the home screen closes the app.
- **In-game menu (⚙),** also with How to play, the privacy policy and the version:
  - **Mute / Unmute** turns all sound effects off or on. The label shows the action you can take. The setting is saved.
  - **Vibration: On / Off** turns vibration off or on. The setting is saved.
  - **Theme** changes to the next theme. The menu stays open, so you can try them one after another.
  - **Pause** shows a pause screen with Resume and Main menu, like the button below the board.
  - **Skip** unlocks the next level without clearing this one.
  - **Main menu** returns to the home screen and keeps the level, with its time and hearts. From a daily puzzle it goes to the calendar. The replay of a cleared puzzle isn't kept.
- **Auto-pause** when the app goes into the background.
- **Sound effects** are generated in code at startup, so the app has no audio files. There is a pop when an arrow flies off (with slight pitch variation), a buzz when one is blocked, a win tune, a lose tune, and button clicks.
- **Polish:** arrows pop in at the start of a level, arrows accelerate as they fly with a motion trail, blocked arrows bump forward, particle bursts, win confetti, and vibration for a wrong move or a cleared level.
- **Custom app icon:** a gold arrow taking off with teal trails on deep blue. It's an adaptive icon with a single-colour version for themed icons on Android 13+. Three other designs are in [`docs/icons`](docs/icons).
- **Full-screen and notch-aware,** portrait layout that scales to tablets, foldables and split screen.
- **Screen reader support.** TalkBack can read and activate every arrow and button, and announces the result of each move.

---

## How levels are generated

A block can leave when every cell between it and the edge is empty, and a paper plane when at most one piece is in the way. Removing a piece never blocks anything new, so if a board can be cleared in one order, **it can be solved from every state the player can reach**. Boards are built in three steps:

1. **Base:** about half the board is filled **in reverse removal order**. A new arrow can only go where the path in front of it is clear, so it can only be blocked by newer ones.
2. **Filling:** the remaining holes get arrows that can point anywhere, as long as nothing in their path has to wait for them. Then free arrows are turned to face something, where that's possible.
3. **Planes:** 12 to 18% of the blocks become paper planes, preferably facing another piece. The board is solved again after each one, and a plane that would make it impossible is not used.

### Difficulty tiers

| Tier | In the first 500 levels | Board | Hearts | Hints | Pieces (avg) | Safe at the start (avg) | Rounds (avg) |
|---|---|---|---|---|---|---|---|
| Easy | 60 | 7×7 | 3 | 3 | 29 | 14 | 6 |
| Medium | 100 | 8×9 | 3 | 3 | 51 | 8 | 22 |
| Hard | 120 | 10×11 | 3 | 3 | 80 | 8 | 33 |
| Super Hard | 110 | 12×14 | 3 | 3 | 122 | 8 | 48 |
| Extreme | 80 | 14×17 | **1** | 1 | 178 | **7** | 65 |
| Super Extreme | 30 | 15×19 | **1** | 1 | 228 | **8** | 79 |

- **Safe at the start:** arrows you can tap without losing a heart. The fewer there are, the harder they are to find.
- **Rounds:** how many rounds it takes to clear the board if every free arrow is removed each round. This is the length of the longest chain of dependencies.

The tiers come in a random order that is the same for every player, with these rules (`LevelPlan` in `Board.kt`). The first 500 build up:

- Levels 1–5 are Easy and levels 496–500 are Super Extreme.
- No Extreme in the first 75 levels, and no Super Extreme in the first 300.
- No Easy from level 376 on.
- Only Super Hard, Extreme and Super Extreme from level 476 on.
- Never more than two levels of the same tier in a row, apart from the fixed ones at each end.

Later levels of a tier are harder than earlier ones.

From level 501 to 5000, every 25 levels hold 2 Easy, 5 Medium, 5 Hard, 6 Super Hard, 4 Extreme and 3 Super Extreme ones in a random order, again with no more than two of the same tier in a row. They start halfway up the difficulty range of their tier and reach the top at level 5000. The table above is for the first 500 levels.

### Making boards hard

- **Layouts:** each level has one of five, which decide what part of the base is cleared last: a spot away from the middle, several clusters, a sweep from one side, two opposite halves, or a random landscape. Two levels in a row never share one, and none of them is simply cleared from the outside in.
- **Traps:** with a probability that rises from 0% (first Easy level) to 100% (Super Extreme), an arrow is placed where it blocks the most free arrows, preferably ones far away, instead of at random.
- **Best candidate:** from Medium up, several boards are built (5 for Extreme and Super Extreme). The one kept has few safe moves and the least link between the clearing order and the distance from the edge.

---

## Tech stack

| | |
|---|---|
| Language | Kotlin 2.3.0 |
| UI | One custom `View` drawn on a `Canvas`. No XML layouts, Compose or game engine. |
| Audio | `SoundPool` playing WAV files generated at runtime |
| Storage | `SharedPreferences` |
| Dependencies | Google Mobile Ads and its consent form, only for the ads. The game itself only uses the Android framework and the Kotlin stdlib. |
| Min SDK | 26 (Android 8.0) |
| Target / Compile SDK | 36 (Android 16) |
| Build | Gradle 8.11.1, Android Gradle Plugin 8.10.1 |
| Tests | JUnit 4: level generator, modes, pictures, trophies, reminder, daily puzzle, zoom, theme contrast, win streak, saved games and timer (`app/src/test`) |
| APK size | ~2.8 MB, mostly the ad library |

## Project structure

```
app/src/main/
├── AndroidManifest.xml
├── java/com/skedarrow/game/
│   ├── MainActivity.kt   # Full-screen activity; forwards back, pause and destroy events
│   ├── GameView.kt       # Rendering, animation, input, menus, pause, progress saving
│   ├── Board.kt          # Grid model, blocker check, difficulty analysis, level generator
│   ├── BoardCamera.kt    # Fits, zooms and moves the board
│   ├── Daily.kt          # Puzzle of the day, cleared dates and streaks
│   ├── Modes.kt          # Boards of the modes, free hearts, trophies, time for Timer
│   ├── Pictures.kt       # The 30 pictures and their boards
│   ├── Reminder.kt       # Notification for the daily puzzle at 8 PM
│   ├── Theme.kt          # Colour themes
│   ├── InfoDialog.kt     # How to play and privacy policy pages
│   ├── GameAds.kt        # The AdMob ads: for a new life, and between games
│   ├── SavedGame.kt      # Stores and restores a level in progress
│   ├── WinStreak.kt      # New levels cleared in a row
│   ├── GameAccessibility.kt  # Describes the canvas to TalkBack
│   ├── BackHandler.kt    # Back button on Android 13+
│   ├── Haptics.kt        # Vibration patterns + on/off state
│   ├── GameClock.kt      # Level timer and time formatting
│   └── Sfx.kt            # Synthesized sound effects + mute state
└── res/                  # Theme, colors, launcher icon (adaptive, PNG per density)
app/src/test/             # Unit tests
docs/icon-512.png         # 512×512 icon (store listing / README)
docs/icons/               # All four icon designs
docs/screenshots/         # README images
requirements/             # What each version has to do
releases/                 # Prebuilt APKs, one per version: Skedarrow.v<version>.apk (FlyArrow before 3.4.0), and app bundles for Google Play
```

---

## Install the APK

1. Download [`releases/Skedarrow.v5.3.0.apk`](releases/Skedarrow.v5.3.0.apk) to your Android phone (Android 8.0 or later).
2. Open it and allow **Install unknown apps** for your browser or file manager when asked.

Or install it from a computer with USB debugging turned on:

```bash
adb install releases/Skedarrow.v5.3.0.apk
```

> Skedarrow installs next to Fly Arrow (3.3.1 and earlier), because it has a new app ID. Progress doesn't carry over, and you can uninstall Fly Arrow whenever you like.

## Build from source

**Requirements**
- Android SDK with **Platform 36** (Android Studio installs this)
- **JDK 17–21** to run Gradle

> ⚠️ Recent Android Studio versions bundle **JDK 25**, which Gradle 8.11 can't run on. The build fails with an error that only shows a Java version string.
> In Android Studio, go to **Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK** and choose a JDK 17 or 21.
> On the command line, set `JAVA_HOME` to a JDK 17 or 21.

**Android Studio:** File → Open → select this folder → Run ▶.

**Command line (Windows):**
```powershell
$env:JAVA_HOME = "C:\path\to\jdk-21"
.\gradlew.bat assembleRelease
# Output: app\build\outputs\apk\release\Skedarrow.v5.0.0.apk
```

**Command line (macOS / Linux):**
```bash
export JAVA_HOME=/path/to/jdk-21
./gradlew assembleRelease
```

### Ads

Release builds show real ads with the IDs in `gradle.properties`. If you build your own version, replace them: without IDs every build shows Google's test ads, which earn nothing. Create the app, a **rewarded interstitial** ad unit (new life, not the plain rewarded format) and an **interstitial** ad unit (between games) in [AdMob](https://admob.google.com) and put the three IDs in `gradle.properties`:

```
admobAppId=ca-app-pub-...~...
admobRewardedId=ca-app-pub-.../...
admobInterstitialId=ca-app-pub-.../...
```

Only release builds use them. Debug builds always show test ads. Never tap real ads in your own app, because Google can close the account for it.

### Release signing

The release key is **not** in this repository. The build looks for it in `.flyarrow` in your user folder:

```
.flyarrow/
├── flyarrow-release.jks
└── keystore.properties    # storeFile, storePassword, keyAlias, keyPassword
```

| File | Signed with | Installs on a phone |
|---|---|---|
| `Skedarrow.v<version>.apk` | release key | Yes |
| `Skedarrow.v<version>-debug.apk` | debug key | Yes, for development |
| `Skedarrow.v<version>-unsigned.apk` | nothing, because the key wasn't found | No |

The folder keeps the game's earlier name. Keep a private backup of it. Without the key, updates can't be installed over the existing app.

### Play Store bundle

```
gradlew bundleRelease
# Output: app/build/outputs/bundle/release/Skedarrow.v<version>-release.aab
```

Google Play takes this `.aab` file. It can't be installed on a phone directly. A copy of each version is in `releases/`, from 3.3.0. The store text and images are in [`docs/store`](docs/store/listing.md), and the steps left are in [`PlayStoreRequirements.md`](PlayStoreRequirements.md).

**Run the tests:**
```bash
./gradlew testDebugUnitTest      # Windows: .\gradlew.bat testDebugUnitTest
```
The tests check that all 5,000 levels can be solved, that no two are the same, that the first 500 never change, that levels are the same every time, that tapping free arrows in a random order never gets stuck, that the order of the tiers follows the rules, that boards can't simply be cleared from the outside in, that each tier is harder than the one before, that saved games are restored correctly, and that the win streak, points and the ad counter follow the rules. They also print a difficulty table.

`local.properties` (which holds your SDK path) is git-ignored. Android Studio creates it automatically. If you only use the command line, create it yourself:
```
sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
```

## Configuration

| Setting | Where | Default |
|---|---|---|
| App version | `appVersion` in `app/build.gradle.kts` (also sets the APK file name) | `5.3.0` |
| Version code | `appVersionCode` in `app/build.gradle.kts` (+1 on every release) | `34` |
| Number of levels | `TOTAL_LEVELS` in `Board.kt`. Don't change the first 500 (`LevelPlan.CORE`): the daily puzzles use them | 5000 |
| Board size, hearts and hints per tier | `Tier` in `Board.kt` | see [Difficulty tiers](#difficulty-tiers) |
| Order of the tiers | `LevelPlan` in `Board.kt` | see [Difficulty tiers](#difficulty-tiers) |
| Fill, traps and candidates per tier | `LevelGenerator.spec()` in `Board.kt` | — |
| Points per daily puzzle, price of a life, most points | `Daily.kt` | 1, 10, 20 |
| Finished games between ads | `AdBreak.GAMES` in `GameAds.kt` | 3 |
| Strict wins per free heart, most hearts, puzzles per trophy | `FreeHearts` and `Trophy` in `Modes.kt` | 3, then 5; 3; 10, 20, all |
| Extra time, cost of a wrong tap and standard pace in Timer | `Countdown` in `Modes.kt` | 15%; 2 seconds; 1.8 to 3.3 seconds per piece |
| Pictures | `Pictures.kt`. Add new ones at the end, because their place is saved | 30 |
| Time of the reminder | `Reminder.HOUR` in `Reminder.kt` | 8 PM |
| AdMob IDs | `gradle.properties` | Skedarrow's own. Empty shows test ads |
| Colors | `Theme.kt` | Night |
| Sounds | `Sfx.kt` (frequencies, durations, volume) | — |

Saved player data (`SharedPreferences`, file `skedarrow`): `unlocked`, `stars_<level>`, `muted`, `vibration`, `theme`, `best_<difficulty>` (ms), `pace_<difficulty>` (ms per piece of the last 10 timed wins), `picture_<place>` (best stars), `timer_tier`, `timer_<difficulty>` (next board), `timer_run_<difficulty>` (time allowed and lost in the current one), `zen_size`, `zen_<size>` and `strict` (next board), `strict_wins`, `free_hearts`, `free_hearts_earned`, `reminder`, `reminder_asked`, `reminder_last`, `reminder_ignored`, `ad_shown` (time of the last ad between games), `daily_first` (first day in the calendar, as days since 1970), `daily_<day>` (stars, negative if cleared too late for the streak), `game` (level on screen when the app was left), `level_game_<level>` (level left for the main menu), `daily_game_<day>` (daily puzzle in progress), `daily_open` (daily puzzle on screen when the app was left), `points`, `win_streak`, `win_best`, `ad_games` (finished games since the last ad).

---

## Versioning & commits

The project uses [Semantic Versioning](https://semver.org). **Every commit bumps the version:**

| Bump | When | Example |
|---|---|---|
| **MAJOR** | Breaking changes, such as a reworked game rule or a save-data reset | 1.4.2 → 2.0.0 |
| **MINOR** | New features or screens | 1.0.0 → 1.1.0 |
| **PATCH** | Bug fixes, tweaks, docs | 1.1.0 → 1.1.1 |

For each version:
1. Update `appVersion` and `appVersionCode` (+1) in `app/build.gradle.kts`.
2. Build it with `assembleRelease`. The signed APK is named `Skedarrow.v<version>.apk`. Copy it into `releases/`.
3. Add an entry to the changelog below and update the version badge and download links.
4. Commit with a message in this format, then tag `v<version>`:

```
YYYY-MM-DD: Commit Details: v<version> - <summary>
```

For example: `2026-12-22: Commit Details: v1.1.0 - Developer credits, PNG launcher icons, versioned APK naming`

## Changelog

### 5.3.0 (2026-12-26)
- **Pictures:** 30 hidden pictures to clear and collect in an album, in Modes. Fruits, animals, vehicles and objects.
- **Timer:** one board against the clock, in Modes. The time follows your own pace, and a wrong tap costs 2 seconds.
- **The Modes screen is a list now.** Zen, Timer and Strict open a popup where you choose the board.
- The home screen no longer names the developer.

### 5.2.0 (2026-12-26)
- **Modes,** a new button on the home screen. Normal levels and your progress stay as they are.
- **Zen:** no hearts, no timer and unlimited hints, in three sizes. The boards never run out.
- **Strict:** Super Hard boards where one wrong tap ends the board. 3 wins earn your first free heart, and 5 wins every later one, in total and not in a row.
- **Free hearts** give back all hearts when they run out in a level, and 3 stars are possible again.
- **Monthly trophies** for daily puzzles: bronze for 10, silver for 20 and gold for the whole month. Puzzles you cleared before count, and so do the ones you clear later.
- **A reminder at 8 PM** if the daily puzzle is still open. It's off until you turn it on.
- **The calendar opens the whole month in which you installed the game,** so the first month can have a gold trophy too.
- The game keeps your time per piece for the last 10 wins of each difficulty, for a Timer mode later.
- The privacy policy explains the reminder.

### 5.1.0 (2026-12-26)
- **Themes are in the ⚙ menu now,** on the home screen and during a level. The menu stays open while you try them.
- **Tap your points to see how they work,** as with the win streak. Both messages close after 4 seconds, or when you tap again. Points needed a long press before, and the messages stayed for 5 and 3 seconds.
- **Leaving a replay of a daily puzzle takes one popup less.** Calendar in the Paused popup goes straight to the calendar.
- The ⚙ menu is a little more compact.
- New screenshots of the home screen and the menu.

### 5.0.0 (2026-12-26)
- **Blocks are back.** Long and bent arrows are gone, and every piece takes one cell again.
- **Paper planes,** a new piece from level 3 on. A plane can jump over one piece in its way, even one that points straight at it. Two in the way block it.
- **New boards for all levels and daily puzzles,** which are still not simply cleared from the outside in. Boards are a little smaller, so the pieces are bigger, and from Medium up they have more pieces.
- Level 3 has a tip about planes, and How to play explains them.
- New screenshots here and for the Play Store, and a new store banner.
- Personal bests start again, because they were set on the old boards. Stars, points, streaks and unlocked levels are kept. A level in progress with long arrows starts again.

### 4.1.3 (2026-12-26)
- New screenshots for the README and the Play Store, with long and bent arrows and all eight themes.
- New Play Store banner background and description: six difficulties, long arrows and the themes.
- No changes to the game.

### 4.1.2 (2026-12-26)
- **Thinner arrows.** The lines are about 30% thinner and the heads a little narrower, so crowded boards are easier to read.

### 4.1.1 (2026-12-26)
- **"Watch an ad" for a new life works again.** The game asked for a rewarded ad, but the ad unit in AdMob is a rewarded interstitial, so Google refused every request. It now asks for the right format, from a new ad unit.
- **An ad after every 3 finished games** instead of 5. It still only comes when you leave the result, never during a level.

### 4.1.0 (2026-12-26)
- **Arrows without blocks.** Each arrow is drawn in the colour of its direction, straight on the board.
- **Four new themes:** Forest, Sunset, Candy and Midnight. Light has darker arrow colours, so they stand out on white.
- The home screen and the game show the level without the total of 5000.
- The colours of the difficulties are explained in How to play, not above the level list.
- The home screen names the developer.

### 4.0.0 (2026-12-26, released as part of 4.1.0)
- **Long and bent arrows,** up to 12 cells. They move like a snake, so only the path in front of the head has to be clear.
- **New boards for all levels and daily puzzles.** They can no longer be cleared simply from the outside in.
- **Super Extreme,** a sixth difficulty, from level 301 on.
- Boards are taller, and Easy levels have almost twice as many arrows.
- Personal bests start again, because they were set on the old boards. Stars, points, streaks and unlocked levels are kept, and a level in progress can be continued.

### 3.9.1 (2026-12-25)
- **Real ads:** release builds now use Skedarrow's own AdMob ads instead of Google's test ads.
- New screenshots with 5,000 levels, here and for the Play Store.
- Links point to the repository's new name, SkedArrow.

### 3.9.0 (2026-12-25)
- **5,000 levels,** up from 500. The first 500 and all daily puzzles are the same as before. If you had cleared level 500, level 501 is now open.
- The level list has double arrows that jump 500 levels.
- **Watch an ad for a new life as often as you need.** The limit of one or two per try is gone, so mistakes no longer have to end your win streak.
- **An ad after every 5 finished games,** shown when you leave the result, never during a level.
- **Hold your points** on the home screen or in the calendar to see how they work.
- The email address is no longer on the home screen.
- Ads are set up after the screen, to prevent a rare crash at launch.
- The privacy policy covers the new ads, names the developer in the Contact section, and says that saving progress with a Google account may come later.

### 3.8.0 (2026-12-23)
- **Win streak:** clear new levels in a row, with any number of hearts left. It's on the home screen and during levels, and your best one is above the level list.
- **Watch an ad for a new life** when you run out of hearts, once per try on Easy and Medium and twice on harder levels. Points work as before. Both keep your win streak going.
- Tap the flame to see what the win streak means. The message closes by itself after 3 seconds.
- **Pause button** below the board, between Hint and Restart.
- You can hold up to 20 points. At 20 the display says "Full", and daily puzzles add no more until you use some.
- The game warns you before a restart, a skip or leaving after your hearts run out ends your streak.
- **The back button pauses the level.** On the home screen it closes the game.
- **Main menu replaces Exit** in the Paused popup and the in-game menu. The level is kept, and the home screen and level list let you continue it.
- The privacy policy explains the ads and the data Google collects for them.
- Built with Kotlin 2.3.0. The app is about 2.8 MB, up from 0.3 MB, because of Google's ad library.

### 3.7.1 (2026-12-23)
- **Clearer privacy policy,** in numbered sections, in the app and in [PRIVACY.md](PRIVACY.md).
- **The privacy policy and How to play have a new page design** in the colours of your theme.

### 3.7.0 (2026-12-23)
- **How to play** in both ⚙ menus: arrows, hearts, hints, stars, zoom, skips, the daily puzzle and points. The timer stops while you read it.
- **A tip on level 1** for new players, until they clear it.
- New screenshots here and for Google Play.

### 3.6.0 (2026-12-23)
- **The daily puzzle always starts from the calendar,** and leaving a puzzle takes you back there.
- **Continue or restart a daily puzzle** you left halfway. Its date shows a pause sign. A cleared puzzle can be replayed.
- **Points:** each daily puzzle gives 1 point the first time you clear it. Your balance is on the home screen and the calendar.
- **New life:** when you run out of hearts, spend 10 points to carry on from the same board with one heart, in daily puzzles and normal levels. That level then earns 1 star.
- Daily puzzles no longer have a timer or a Personal Best. A Personal Best that could only have come from a daily puzzle is removed.

### 3.5.0 (2026-12-23)
- **Daily puzzle calendar:** see which dates you've cleared and how many stars you got.
- **Play the ones you missed,** back to the day you installed the game. They're marked as cleared, but only today's and yesterday's puzzles count for the streak.
- **Daily puzzles now come from the 500 levels.** Each date has its own, and none comes back for at least 50 weeks.
- **Sundays are now Extreme** instead of Super Hard.
- **The menu has a gear icon,** and the privacy policy and version moved into it, on the home screen and during a level.
- Simpler home screen, without the two lines of instructions.

### 3.4.0 (2026-12-23)
- **The game is now called Skedarrow.** Google Play already has a very similar puzzle called Arrow Fly.
- **New app ID:** `com.skedarrow.game`. The code package, saved data file, project name and APK names changed with it. Older files in `releases/` keep the Fly Arrow name.
- **Android treats this as a new app.** It installs next to Fly Arrow and starts at level 1.
- The name is on one line on the home screen, and the Play Store banner and listing are updated.

### 3.3.1 (2026-12-22)
- New Play Store banner that matches the app icon. Nothing changes in the game itself.

### 3.3.0 (2026-12-22)
- **New app icon:** a gold arrow taking off with teal trails. It also supports themed icons on Android 13+.
- **Menu on the home screen** with Sound and Vibration switches.
- **Back on the home screen closes the app.** If the menu is open, it closes the menu first.
- Fixed: Exit could lead back to the Paused popup instead of closing the app, when two copies of the game were open. Now only one can be.
- Fixed: Keep playing in the Exit popup went back to Paused. It now goes back to the level.

### 3.2.0 (2026-12-22)
- **Targets Android 16** (API 36), as Google Play requires.
- **Privacy policy** in the app, on the home screen, and in [PRIVACY.md](PRIVACY.md).
- Signed app bundle (AAB) for Google Play.
- Store listing text, banner and screenshots, and a Play Store checklist.

### 3.1.0 (2026-12-22)
- **Signed release APK,** built with the project's own release key. It's also about 10× smaller, because unused code is removed.
- Debug and unsigned builds now say so in their file name, so an APK that can't be installed isn't mistaken for the release.
- Note: uninstall Fly Arrow 3.0.0 or 3.0.1 before installing this one, because the signing key changed.

### 3.0.1 (2026-12-22)
- Removed the last mentions of the game's old name. Nothing changes in the game itself.

### 3.0.0 (2026-12-22)
- **New app ID:** `com.flyarrow.game`, to match the name Fly Arrow. The code package, saved data file and project name changed with it.
- APKs are now named `FlyArrow.v<version>.apk`. The older ones in `releases/` were renamed too, but still install the old app.
- **Breaking:** Android treats this as a new app. It installs next to the old one and starts at level 1.

### 2.7.0 (2026-12-22)
- **The game is now called Fly Arrow,** in the launcher, on the home screen and in TalkBack. It installs as an update, so progress is kept.
- Fixed the broken icon at the top of this README.

### 2.6.0 (2026-12-22)
- **Themes:** Night, Light, Ocean and Colour-blind, chosen on the home screen.
- **Guide lines:** hold an arrow to see its path. It never costs a heart.
- Tests check that text and arrows are readable in every theme.

### 2.5.0 (2026-12-22)
- **Daily puzzle:** a new board every day, the same for everyone, with no internet needed. Easy on Monday, Medium on Tuesday and Wednesday, Hard on Thursday and Friday, Super Hard at the weekend.
- **Streaks** for clearing it on consecutive days. A puzzle started before midnight still counts for its day if it's finished the next day.
- Daily puzzles have the timer and hints, and can set the Personal Best of their difficulty.

### 2.4.0 (2026-12-22)
- **Zoom:** pinch to zoom in up to 3× and drag to move the board. A magnifier button appears on boards from 10×10 up. Hints bring the arrow into view.
- **Level list:** *All levels* on the home screen shows every level with its stars and difficulty.
- **Skip level:** move on from a level you're stuck on, with up to 3 skipped levels at a time.
- Arrows now react when you lift your finger, so a pinch or a drag never costs a heart. Tapping with two thumbs works.
- The home screen fits short screens better.

### 2.3.0 (2026-12-22)
- **Timer** on every level. It pauses on the Pause screen, in the Restart, Main menu and Exit popups, and when the app goes to the background. It's saved with the level and continues where it stopped.
- **Personal Best per difficulty,** shown during the game, on the menu, on the Pause screen and when you clear a level.
- The arrows are hidden while the timer is stopped, so pausing gives no extra time to think.
- Note: a level saved by an older version has no time, so it shows `--:--` and can't set a PB until it's restarted.

### 2.2.0 (2026-12-22)
- **500 levels,** with the total shown on the menu and in the game (for example "LEVEL 20 / 500").
- **Five difficulty tiers:** Easy (6×6), Medium (8×8), Hard (10×10), Super Hard (12×12) and Extreme (15×15). They replace Easy / Medium / Hard / Expert, and come in a mixed order that starts Easy and ends Extreme.
- **Extreme levels** allow a single mistake-free run: one life, one hint, and usually only one or two safe arrows at the start.
- **Restart, Main menu and Exit ask for confirmation,** and so does the back button during a level.
- **Exit closes the app** and saves the level. The new **Main menu** item goes back to the home screen.
- The app version is shown on the home screen, below the email address.
- New level generator that builds much harder boards.
- Note: the boards for every level number are new. Unlocked levels, stars and a level in progress are kept.

### 2.1.0 (2026-12-22)
- **Vibration for a wrong move:** two strong pulses when you tap a blocked arrow.
- **Vibration for a cleared level:** three pulses along with the win tune.
- **Vibration on/off switch** in the in-game menu, below Mute. The setting is saved.
- The developer email on the home screen is now plain text and no longer opens a mail app.

### 2.0.0 (2026-12-22)
- **Back button** uses the current Android back system on Android 13+, so it keeps working when the app targets Android 16.
- **A level in progress is saved** when you leave the app, and comes back paused if Android closed it.
- **Smoother:** levels and sound effects are generated in the background instead of on the main thread.
- **Tablets, foldables and split screen:** the app is marked as a game, the layout scales with the window, and resizing no longer restarts the screen.
- **TalkBack support** for every arrow, button and menu, with spoken results for each move.

### 1.2.0 (2026-12-22)
- **Harder puzzles.** The generator now builds long chains of dependencies on purpose, and picks the best of 16 candidate boards to match a difficulty target that rises with the level. Late levels need up to 4× more solving rounds than before.
- **Difficulty labels** (Easy / Medium / Hard / Expert) on the menu's level selector and in the in-game header.
- **Unit tests** for the generator: every level can be solved, levels are the same every time, random play never gets stuck, and difficulty rises with the level.
- Note: the boards for every level number are new. Unlocked levels and earned stars are kept.

### 1.1.0 (2026-12-22)
- Developer credits (name and a tappable email) at the bottom of the home screen.
- Launcher icon now also ships as PNGs for every density (mdpi–xxxhdpi) plus a round variant, so a custom icon shows in launchers, installers and file managers instead of the default one.
- 512×512 icon added in `docs/`.
- APKs are now named `FlyArrow.v<version>.apk`. The 1.0.0 APK was renamed to match.
- Every commit now bumps the version, and commit messages follow a set format.

### 1.0.0 (2026-12-22)
- First release.
- Core arrow puzzle gameplay with generated levels that can always be solved.
- Hearts, hints, restart, 1–3 star ratings, saved progress, level select.
- In-game menu with Mute/Unmute, Pause and Exit. Auto-pause when the app goes to the background.
- Synthesized sound effects, haptics, animations and particles.

## Roadmap

- Google Play release (see [PlayStoreRequirements.md](PlayStoreRequirements.md))
- Arrows that span several cells
- Timed and move-limited challenge modes
- Tablet and landscape layouts
