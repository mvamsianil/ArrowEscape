<img src="app/src/test/.../LevelGeneratorTest.kt  # Solvability, determinism, difficulty-curve tests
docs/icon-512.png" width="96" align="left" alt="Arrow Escape icon">

# Arrow Escape

![Version](https://img.shields.io/badge/version-2.1.0-4ECDC4)
![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-FFD166)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-9B8CFF)

A minimalist arrow puzzle game for Android. Tap an arrow to send it flying off the board, but only if its path is clear. The levels are generated and can always be solved. The game has hearts, hints, star ratings and synthesized sound effects. It's written in pure Kotlin and uses no third-party libraries.

<br clear="left">

**Current version: 2.1.0** · [Download the APK](releases/ArrowEscape.v2.1.0.apk) · Developer: **Vamsi** ([mvamsianil@gmail.com](mailto:mvamsianil@gmail.com))

---

## Screenshots

| Main menu | Gameplay | Blocked move |
|:---:|:---:|:---:|
| <img src="docs/screenshots/01-menu.png" width="240"> | <img src="docs/screenshots/02-gameplay.png" width="240"> | <img src="docs/screenshots/03-blocked.png" width="240"> |
| Level, stars, difficulty · developer credits | Each arrow flies the way it points | The blocker flashes red and you lose a heart |

| Arrow escapes | In-game menu | Paused | Level cleared |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/04-flying.png" width="180"> | <img src="docs/screenshots/05-menu-dropdown.png" width="180"> | <img src="docs/screenshots/06-paused.png" width="180"> | <img src="docs/screenshots/07-cleared.png" width="180"> |
| A burst as the arrow leaves | Mute / Vibration / Pause / Exit | Resume or exit | Stars depend on your mistakes |

| Hard level (level 20) |
|:---:|
| <img src="docs/screenshots/08-hard-level.png" width="240"> |
| 52 arrows; a 14-round chain of dependencies |

---

## How to play

1. Each tile on the board has an arrow pointing **up, down, left or right**.
2. Tap an arrow. If nothing is between it and the edge of the board, it **flies away**.
3. If another arrow is in the way, the move is **blocked**. The blocking arrow flashes red and you **lose a heart**.
4. Clear every arrow to finish the level. You have **3 hearts** per level.

**Stars:** 3 stars for no mistakes, 2 stars for one mistake, 1 star for two mistakes.

**Hint** (3 per level) highlights an arrow you can tap safely. **Restart** resets the current level.

### Sample play: level 1

<img src="docs/screenshots/02-gameplay.png" width="220" align="right">

Columns are numbered 1–4 from the left and rows 1–4 from the top:

1. The red arrow at row 1, column 2 points **right** into an empty row. Tap it and it escapes.
2. The teal arrow at row 2, column 4 points **left**, but the teal arrow at column 3 is in its way. Tapping column 4 first costs a heart (see the *Blocked move* screenshot). Tap **column 3 first**, then column 4.
3. The two yellow **up** arrows in row 3 now have clear columns above them. Tap both.
4. The red **right** arrow at row 3, column 4 is on the edge, so it escapes.
5. The two purple **down** arrows in row 4 are on the bottom edge. Tap both and the level is **Cleared!**

<br clear="right">

---

## Features

- **Generated levels that can always be solved.** Each level comes from a fixed seed, so level *N* is always the same board. Boards grow from 4×4 up to 9×12 and get fuller and harder as you go.
- **A rising difficulty curve.** Each level is built to need a target number of solving rounds, and is labelled **Easy**, **Medium**, **Hard** or **Expert** on the menu and in the game.
- **You can never get stuck.** Whatever order you tap in, the board can still be cleared (see [How levels are generated](#how-levels-are-generated)).
- **Progress is saved.** Unlocked levels, your best stars per level and the level you're in the middle of are stored on the device.
- **In-game menu (☰):**
  - **Mute / Unmute** turns all sound effects off or on. The label shows the action you can take. The setting is saved.
  - **Vibration: On / Off** turns vibration off or on. The setting is saved.
  - **Pause** shows a pause screen with Resume and Exit.
  - **Exit** returns to the main menu.
- **Auto-pause** when the app goes into the background.
- **Sound effects** are generated in code at startup, so the app has no audio files. There is a pop when an arrow escapes (with slight pitch variation), a buzz when one is blocked, a win tune, a lose tune, and button clicks.
- **Polish:** tiles pop in at the start of a level, arrows accelerate as they fly with a motion trail, blocked arrows bump forward, particle bursts, win confetti, and vibration for a wrong move or a cleared level.
- **Developer credits** at the bottom of the home screen.
- **Custom app icon:** a coral arrow tile on navy. It's an adaptive icon on Android 8+, with PNG copies for every screen density.
- **Full-screen and notch-aware,** portrait layout that scales to tablets, foldables and split screen.
- **Screen reader support.** TalkBack can read and activate every arrow and button, and announces the result of each move.

---

## How levels are generated

The generator builds each board **in reverse removal order**. Arrows are placed one at a time, and a new arrow can only face a direction whose path to the edge is **clear of every arrow already placed**.

So if arrow **B** blocks arrow **A**, then B was placed *after* A. The "blocked by" relationship always points to a newer arrow, which means it can never form a loop. There is always at least one free arrow, and removing arrows never blocks anything new, so **the board can be solved from every state the player can reach**.

### Measuring difficulty

A board's difficulty is measured by solving a copy of it. In each **round**, every arrow that is currently free is removed:

- **Rounds:** the number of rounds needed to clear the board. This is the length of the longest chain of dependencies (C must go before B, which must go before A). It's the main difficulty measure.
- **Free at start:** how many arrows are safe to tap at the beginning. A lower share means more traps.

| Rounds | Label |
|---|---|
| ≤ 3 | Easy |
| 4–7 | Medium |
| 8–14 | Hard |
| 15+ | Expert |

### Building long chains (v1.2.0)

While building a board, the generator records for each empty cell how long a chain of arrows would end up waiting for an arrow placed there. With probability `chainBias` (which grows with the level), the next arrow goes on the cell with the **longest waiting chain**. That makes the chain one step longer. Otherwise a random cell is used, which keeps boards varied.

For every level, **16 candidate boards** are built from the level's seed. The generator keeps the one whose round count is closest to the target, `3 + (level-1)/2`. Ties go to the board with the fewest arrows that are safe at the start.

Other settings:
- **Board size:** columns = `4 + (level-1)/4` (max 9), and rows grow a little faster (max 12).
- **Fill:** `50% + 2.5% per level` of the cells (max 90%).
- **Chain bias:** `10% + 3.5% per level` (max 85%).
- **Long-path bias:** arrows tend to point along their longest clear path. Longer paths give later arrows more chances to block them.

| Level | Board | Arrows | Rounds (target) | Free at start | Label | Rounds before v1.2.0 |
|---|---|---|---|---|---|---|
| 1 | 4×4 | 8 | 3 (3) | 3 | Easy | 2 |
| 5 | 5×5 | 15 | 5 (5) | 6 | Medium | 3 |
| 10 | 6×7 | 31 | 7 (7) | 10 | Medium | 5 |
| 15 | 7×9 | 43 | 10 (10) | 19 | Hard | 7 |
| 20 | 8×11 | 52 | 14 (12) | 21 | Hard | 6 |
| 30 | 9×12 | 67 | 19 (17) | 29 | Expert | 7 |
| 50 | 9×12 | 69 | 27 (27) | 23 | Expert | 7 |

Before v1.2.0, difficulty stopped rising at about 7 rounds. Now it keeps rising with the level.

---

## Tech stack

| | |
|---|---|
| Language | Kotlin 2.0.21 |
| UI | One custom `View` drawn on a `Canvas`. No XML layouts, Compose or game engine. |
| Audio | `SoundPool` playing WAV files generated at runtime |
| Storage | `SharedPreferences` |
| Dependencies | **None.** Only the Android framework and the Kotlin stdlib. |
| Min SDK | 26 (Android 8.0) |
| Target / Compile SDK | 34 (Android 14) |
| Build | Gradle 8.9, Android Gradle Plugin 8.7.3 |
| Tests | JUnit 4: level generator tests (`app/src/test`) |
| APK size | ~850 KB |

## Project structure

```
app/src/main/
├── AndroidManifest.xml
├── java/com/arrowescape/game/
│   ├── MainActivity.kt   # Full-screen activity; forwards back, pause and destroy events
│   ├── GameView.kt       # Rendering, animation, input, menus, pause, progress saving
│   ├── Board.kt          # Grid model, blocker check, difficulty analysis, level generator
│   ├── SavedGame.kt      # Stores and restores a level in progress
│   ├── GameAccessibility.kt  # Describes the canvas to TalkBack
│   ├── BackHandler.kt    # Back button on Android 13+
│   ├── Haptics.kt        # Vibration patterns + on/off state
│   └── Sfx.kt            # Synthesized sound effects + mute state
└── res/                  # Theme, colors, launcher icon (adaptive vector + PNG per density)
app/src/test/.../LevelGeneratorTest.kt  # Solvability, determinism, difficulty-curve tests
docs/icon-512.png         # 512×512 icon (store listing / README)
docs/screenshots/         # README images
releases/                 # Prebuilt APKs, one per version: ArrowEscape.v<version>.apk
```

---

## Install the APK

1. Download [`releases/ArrowEscape.v2.1.0.apk`](releases/ArrowEscape.v2.1.0.apk) to your Android phone (Android 8.0 or later).
2. Open it and allow **Install unknown apps** for your browser or file manager when asked.

Or install it from a computer with USB debugging turned on:

```bash
adb install releases/ArrowEscape.v2.1.0.apk
```

> The APK is signed with a debug key and is meant for testing and sideloading. A Play Store build needs a release signing key (see [Roadmap](#roadmap)).

## Build from source

**Requirements**
- Android SDK with **Platform 34** (Android Studio installs this)
- **JDK 17–21** to run Gradle

> ⚠️ Recent Android Studio versions bundle **JDK 25**, which Gradle 8.9 can't run on. The build fails with an error that only shows a Java version string.
> In Android Studio, go to **Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK** and choose a JDK 17 or 21.
> On the command line, set `JAVA_HOME` to a JDK 17 or 21.

**Android Studio:** File → Open → select this folder → Run ▶.

**Command line (Windows):**
```powershell
$env:JAVA_HOME = "C:\path\to\jdk-21"
.\gradlew.bat assembleDebug
# Output: app\build\outputs\apk\debug\ArrowEscape.v2.1.0.apk
```

**Command line (macOS / Linux):**
```bash
export JAVA_HOME=/path/to/jdk-21
./gradlew assembleDebug
```

**Run the tests:**
```bash
./gradlew testDebugUnitTest      # Windows: .\gradlew.bat testDebugUnitTest
```
The tests check that levels 1–300 can all be solved, that levels are the same every time, that tapping free arrows in a random order never gets stuck (levels 1–120), and that difficulty rises with the level. They also print the difficulty table above.

`local.properties` (which holds your SDK path) is git-ignored. Android Studio creates it automatically. If you only use the command line, create it yourself:
```
sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
```

## Configuration

| Setting | Where | Default |
|---|---|---|
| App version | `appVersion` in `app/build.gradle.kts` (also sets the APK file name) | `2.1.0` |
| Version code | `appVersionCode` in `app/build.gradle.kts` (+1 on every release) | `5` |
| Developer credits | `DEVELOPER`, `DEVELOPER_EMAIL` in `GameView.kt` | Vamsi |
| Hearts per level | `MAX_HEARTS` in `GameView.kt` | 3 |
| Hints per level | `HINTS_PER_LEVEL` in `GameView.kt` | 3 |
| Board size / fill / chain bias | `LevelGenerator.generate()` in `Board.kt` | see above |
| Target rounds per level | `LevelGenerator.targetRounds()` in `Board.kt` | `3 + (level-1)/2` |
| Candidates per level | `CANDIDATES` in `Board.kt` | 16 |
| Difficulty labels | `Difficulty.label` in `Board.kt` | ≤3 / ≤7 / ≤14 / 15+ |
| Colors | `companion object` and `tileColor()` in `GameView.kt` | dark navy theme |
| Sounds | `Sfx.kt` (frequencies, durations, volume) | — |

Saved player data (`SharedPreferences`, file `arrow_escape`): `unlocked`, `stars_<level>`, `muted`, `vibration`, `game` (level in progress).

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
2. Build it. The APK is named `ArrowEscape.v<version>.apk`. Copy it into `releases/`.
3. Add an entry to the changelog below and update the version badge and download links.
4. Commit with a message in this format, then tag `v<version>`:

```
YYYY-MM-DD: Commit Details: v<version> - <summary>
```

For example: `2026-12-22: Commit Details: v1.1.0 - Developer credits, PNG launcher icons, versioned APK naming`

## Changelog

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
- APKs are now named `ArrowEscape.v<version>.apk`. The 1.0.0 APK was renamed to match.
- Every commit now bumps the version, and commit messages follow a set format.

### 1.0.0 (2026-12-22)
- First release.
- Core arrow-escape gameplay with generated levels that can always be solved.
- Hearts, hints, restart, 1–3 star ratings, saved progress, level select.
- In-game menu with Mute/Unmute, Pause and Exit. Auto-pause when the app goes to the background.
- Synthesized sound effects, haptics, animations and particles.

## Roadmap

- Release signing and a Play Store build (AAB)
- Arrows that span several cells
- Timed and move-limited challenge modes
- Daily puzzle
- Tablet and landscape layouts
