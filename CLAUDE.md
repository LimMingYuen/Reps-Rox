# CLAUDE.md — RepsRox

RepsRox is an offline Android app for planning and logging training: the week's sessions, live strength and run tracking, meals, weigh-ins. One Gradle module, package `com.repsrox.app`. `README.md` describes the screens, the design and the plan document format.

## Stack

- Kotlin, Jetpack Compose with Material 3, coroutines and Flow
- Room and DataStore Preferences for storage; no network code
- minSdk 26, target and compile SDK 35; versions live in `gradle/libs.versions.toml`
- Tests: JUnit 4 only

There is no DI framework, Navigation Compose, mocking library or second module. Don't add one as part of a feature; propose it separately.

## Commands

Run these to check your work, and never say something passes without running it. In PowerShell use `.\gradlew.bat`.

| Task | Command |
|---|---|
| Build debug | `./gradlew assembleDebug` |
| Unit tests | `./gradlew testDebugUnitTest` |
| Lint | `./gradlew lintDebug` |
| Instrumented tests (needs a device or emulator) | `./gradlew connectedDebugAndroidTest` |

If no device is available, say the instrumented tests were skipped.

## Layout

Under `app/src/main/java/com/repsrox/app/`:

- `data/` — models, pure functions and repositories; `data/db/` holds the Room database, DAOs, entities and migrations
- `ui/` — `RepsRoxApp.kt` (top bar, screen switch, bottom nav), `Screen.kt` (screens and tabs) and the ViewModels
- `ui/screens/` — one file per screen or dialog; `ui/components/` — shared pieces; `ui/theme/` — colour and type

## Architecture

- Screen → ViewModel → repository → Room or DataStore. Screens never touch a repository.
- ViewModels are `AndroidViewModel`s that construct their own repositories from the `Application`. Never hold an activity `Context`.
- ViewModels expose `StateFlow`s built with `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)`. Null means the first read is still in flight, and the screen draws nothing rather than flashing its empty state.
- Put rules and calculations in `data/` as pure functions that take dates as arguments, so JVM tests reach them.
- A new screen needs a `Screen` entry, a place in a `NavTab` group, a `parent()` and a branch in `RepsRoxApp`.
- The app scrolls every screen in one `verticalScroll`, so don't nest a vertically scrolling list inside a screen.

## Saved data

People's training history lives on their phone, with no server copy. A change must never lose it.

- **Room** (`repsrox.db`): the week's sessions, saved week templates, weigh-ins, workouts in progress.
- **DataStore**: finished sessions, meals and the rolling meal week, the rolling plan, profile and targets. Most are newline-separated text records.
- A Room schema change needs a version bump, a new `Migration` and the exported schema under `app/schemas/`. Never edit a released migration or use a destructive fallback.
- A change to a DataStore record or the plan document must still read what older builds wrote, with a test that proves it.
- `LegacyStores.kt` is a one-time import for old installs. Don't extend it.

## Code rules

- `val` and immutable data classes by default. No `GlobalScope`.
- Colour and type come from `ui/theme/`, never hard-coded. The app is dark only, by design.
- Icons that carry meaning have a `contentDescription`; decorative ones pass null. Touch targets are at least 48dp.
- KDoc says why something is the way it is, in plain sentences, like the existing code.
- No secrets in code. `key.properties` and `keystore/` stay out of Git.

For new code only (older code differs; don't convert it in passing):

- No `!!`. Bind to a local `val` and check it.
- Collect flows with `collectAsStateWithLifecycle()`.
- User-facing text goes in `strings.xml`.

## Spec-driven workflow

Use it for larger work: a new screen, a change to saved data or the plan document, or anything spanning several screens. Make small changes directly, such as a fix, a wording or style change, or one new setting.

| Step | Command | Output |
|---|---|---|
| 1. What and why | `/sdd-spec <idea>` | `specs/NNN-name/spec.md` |
| 2. How | `/sdd-plan NNN` | `specs/NNN-name/plan.md` |
| 3. Checklist | `/sdd-tasks NNN` | `specs/NNN-name/tasks.md` |
| 4. Build, review, test | `/sdd-implement NNN` | code and ticked tasks |

- The user approves the output of steps 1–3 before the next step starts. No code before that.
- If the code needs to differ from the plan, update the plan first and get it approved again.
- Agents in `.claude/agents/`: `manager` hands out tasks, `android-dev` writes app code, `tester` writes and runs tests, `code-reviewer` reviews and never edits.

## Git workflow

- Never commit, push, merge, bump `versionCode` or publish unless the user asks.
- After a pull request is created and merged into `main`, always delete the feature branch — both remote and local:
  - `gh pr merge <number> --merge --delete-branch` (or `git push origin --delete <branch>` if already merged)
  - `git checkout main && git pull && git branch -d <branch>`
