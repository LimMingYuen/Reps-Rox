# Tasks: Link finished sessions to the plan

**Inputs:** [spec.md](./spec.md), [plan.md](./plan.md)

## Format
`- [ ] T001 [US1] [agent] Description — path/to/file`

- Tasks run one at a time, in order. Each one leaves the app building.
- `[US1]` = the user story it delivers. Foundation tasks have none.
- `[agent]` = `android-dev` or `tester`.
- Tick an `android-dev` task when build, existing unit tests and lint pass. Tick a `tester` task when its new tests pass too.

App paths are under `app/src/main/java/com/repsrox/app/`.

## Phase 1 — Foundation (blocks all user stories)
- [x] T001 [android-dev] Add `plannedId: String? = null` to `Session`, and carry it as an optional fifth field in `encodeSession` and `decodeSession`; update the record's KDoc (FR-001, NFR-001) — `data/Session.kt`, `data/SessionRepository.kt`
- [x] T002 [tester] Four-field records load with no id and write back unchanged; an empty fifth field reads as no id; an id round trips (NFR-001) — `app/src/test/java/com/repsrox/app/data/SessionTest.kt`

**Checkpoint:** existing history still loads and the app behaves as before.

## Phase 2 — US1: Open the right summary whatever day I trained (P1)
- [x] T003 [US1] [android-dev] Make `bankedFor` look for the linked record first, newest first, then for an unlinked one by name and day (FR-002, FR-003, FR-004) — `data/SessionRepository.kt`
- [x] T004 [US1] [android-dev] Record the open session's id in `finishSession()`. In `open()`, read the log off disk for a finished session before choosing the summary or the tracker, and do nothing if the athlete has moved to another screen meanwhile (FR-001, FR-002) — `ui/RepsRoxViewModel.kt`
- [x] T005 [US1] [tester] Acceptance scenarios 1–4: done early, done late, same name twice in a week, renamed and moved; plus newest of two linked, and nothing found — `app/src/test/java/com/repsrox/app/data/SessionTest.kt`

**Checkpoint:** a session finished on another day opens its own summary.

## Phase 3 — US2: Find sessions I finished before this update (P2)
- [x] T006 [US2] [android-dev] Add the same-week search to `bankedFor`, taking the plan so it can pass over days planned for another session of the same name; pass the stored plan from `open()` (FR-004, FR-005) — `data/SessionRepository.kt`, `ui/RepsRoxViewModel.kt`
- [x] T007 [US2] [tester] Acceptance scenarios 1–2; the planned day beats the same week; linked records, other weeks and other sessions' planned days are passed over — `app/src/test/java/com/repsrox/app/data/SessionTest.kt`

**Checkpoint:** older early and late sessions open without breaking US1.

## Phase 4 — Polish
- [x] T008 [tester] Full build, unit test and lint run, recorded below — `specs/001-session-plan-link/tasks.md`

**Checkpoint:** full review against spec, plan and CLAUDE.md. Then, on the emulator, "Easy day" opens its summary from the week and the history shows the same sessions and totals.

## Results
| Date | Build | Unit | Instrumented | Lint | Notes |
|---|---|---|---|---|---|
| 2026-12-19 | Pass (debug and release) | Pass | Skipped: none cover this change | Pass | Review: no must-fix. Two of its suggestions taken: the name search ignores runs, and a session is saved before it is marked done. Emulator: history and totals unchanged by the update. "Easy day" does **not** open its summary from the week: it was done Sat 19 Dec for Mon 21 Dec, which is the next week, outside FR-004. Finishing a new session was not tried on the emulator, as it would add to real history. |
