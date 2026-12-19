# RepsRox

An Android app for tracking workouts and reps.

## Getting Started

### Prerequisites

- [Android Studio](https://developer.android.com/studio) (latest stable)
- JDK 17+
- Android SDK

### Setup

1. Clone the repository:
   ```
   git clone <repo-url>
   cd RepsRox
   ```
2. Open the project folder in Android Studio.
3. Let Gradle sync and download dependencies.
4. Run the app on an emulator or physical device (see below for options).

## Tech Stack

- **Kotlin** + **Jetpack Compose** (Material 3)
- **Room** and **DataStore** for storage, on the device; there is no server
- Gradle version catalog (`gradle/libs.versions.toml`)
- Min SDK 26, Target/Compile SDK 35

## Design

The UI follows the "bold athletic" redesign: dark-only, a true-black ground
(`#0A0A0A`) with dark-grey cards, and one volt accent (`#D7FF3C`). Volt is the
fill of the single main action on a screen and the mark of anything banked or
done; text on volt is black. Screen titles and headline numbers use Oswald at
its heaviest with a slant (`display()` in `Type.kt`), Inter for everything else.
Those decisions live in `ui/theme/`; screens take colour and type from there
rather than hard-coding values.

Fonts are the Oswald and Inter **variable** files, bundled in `res/font/`. Each
`FontWeight` registered in `Type.kt` pins the `wght` axis to its own instance.

## Project Structure

```
RepsRox/
├── app/
│   ├── schemas/                            # Exported Room schemas, one per version
│   └── src/
│       ├── main/
│       │   ├── java/com/repsrox/app/
│       │   │   ├── MainActivity.kt
│       │   │   ├── data/                     # Models, repositories, and the Room database (db/)
│       │   │   └── ui/
│       │   │       ├── RepsRoxApp.kt       # Top bar, screen switch, bottom nav
│       │   │       ├── RepsRoxViewModel.kt # Session/timer state + clock formatting
│       │   │       ├── *ViewModel.kt       # Plan, Fuel, Body and Profile state
│       │   │       ├── Screen.kt           # The nine screens and their nav grouping
│       │   │       ├── components/         # Mark, Panel, Meter, fields, calendar, icons
│       │   │       ├── screens/            # One file per screen
│       │   │       └── theme/              # Colour, type, theme
│       │   ├── res/                        # fonts, strings, themes, icons
│       │   └── AndroidManifest.xml
│       ├── test/                           # JVM unit tests
│       └── androidTest/                    # Instrumented tests
├── specs/                                  # Feature specs, plans and task lists
├── .claude/                                # Shared Claude Code agents and /sdd-* commands
├── gradle/
│   ├── libs.versions.toml                  # Dependency version catalog
│   └── wrapper/gradle-wrapper.properties
├── build.gradle.kts    # Project-level build configuration
└── settings.gradle.kts # Gradle project settings
```

### Screens

`Today`, `The week`, `New session`, `Session` (live strength logging), `Run`,
`Fuel`, `Body`, `Summary` and `Profile`. Four bottom-bar destinations own them in
groups — Today and Fuel stand alone; Train covers the week, the session builder,
live session, run and summary; You covers profile and body. Back retraces a
followed link, then walks out to the group's root.

The week, saved weeks, weigh-ins and workouts in progress are kept in Room;
finished sessions, meals, the rolling plan and the profile are kept in DataStore.

### Building a larger feature

Larger features are written down before they are coded, with four Claude Code
commands: `/sdd-spec <idea>`, `/sdd-plan NNN`, `/sdd-tasks NNN` and
`/sdd-implement NNN`. Each feature gets a folder in `specs/`, started from
`specs/_template/`. `CLAUDE.md` says when to use them and lists the project's
rules.

### Plan documents

The week exports as a Markdown document (Train → Export) that can be edited by
hand and read back in. Two sections are applied on import:

- `## Sessions` — a table of exercises per dated strength session. A date with
  no matching session on the plan is dropped, since there is nothing to attach
  the edit to.
  A document whose dates run over two weeks (up to four) becomes a repeating
  cycle: the earliest week is week 1, and the plan alternates from there.
  Sets and reps can be separate columns or one `Sets × reps` column (`4 × 10`).
- `## Meals` — a table of meals per date, repeated every week from then on. Dates
  over two weeks (up to four) become a cycle, as they do for sessions, counted
  from the earliest week; the two sections keep their own cycles, so one week of
  sessions can sit beside two of meals. A weekday missing from one week is
  filled from the earliest week that has it. A date the document carries replaces
  whatever that day held; dates it leaves out are untouched, and a meal day does
  not need a session on it. Check-ins are never exported and survive a re-import,
  because the document plans what you will eat rather than recording what you ate.

`## Context` (recent training and weigh-ins) is printed for reference and always
ignored on the way back in. Meals are also yours to add, edit and remove on the
Fuel screen, a day at a time; only meals you have checked in count towards the
day's macros.

## Running on a Device/Emulator

- **Android Studio's built-in emulator (AVD)** — default option, works out of the box.
- **Genymotion** — faster boot, free personal tier, good for UI iteration.
- **Physical device** — via USB or wireless debugging; recommended for testing
  real touch targets and outdoor/gym screen legibility.

## License

TBD
