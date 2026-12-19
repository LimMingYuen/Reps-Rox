# Implementation Plan: Link finished sessions to the plan

| Field | Value |
|---|---|
| Feature ID | 001 |
| Spec | [spec.md](./spec.md) |
| Status | Approved |
| Approved by | Ming Yuen Lim on 2026-12-19 |

> This file says **how**, in this app's stack. Every item must trace back to a requirement in `spec.md`.

## 1. Summary
A finished session keeps the id of the planned session it was worked from, written as an optional fifth field on its line in the sessions log. Opening a finished session looks for that id first. Records without one are matched by name and day as now, then by name within the same week. The search is one pure function in `data/`, replacing the `bankedFor` added earlier today.

## 2. Technical context
| Item | Value |
|---|---|
| Packages touched | `data`, `ui` |
| New permissions | None |
| New dependencies | None |

## 3. Rules check (against CLAUDE.md)
- [x] Layers kept (screen → ViewModel → repository → storage)
- [x] Logic is in pure functions in `data/` where it can be
- [x] Loading, empty and content states; colour and type from the theme (no screen changes)
- [x] Data saved by older builds still reads
- [x] No new library or permission without a reason above

## 4. Design

Paths are under `app/src/main/java/com/repsrox/app/`.

### 4.1 Screens and navigation
None. Today and the week already call `RepsRoxViewModel.open`.

### 4.2 State
| ViewModel | State exposed | Events (functions) | Requirement |
|---|---|---|---|
| `RepsRoxViewModel` (`ui/RepsRoxViewModel.kt`) | No change | `finishSession()` puts the open session's id on the record | FR-001 |
| `RepsRoxViewModel` (`ui/RepsRoxViewModel.kt`) | No change | `open(session)`: for a finished session, reads the log and the plan off disk, then opens the match or, with none, the tracker as now. If the athlete has moved to another screen meanwhile, it does nothing | FR-002 |

### 4.3 Logic and repositories
| Change | File | Requirement |
|---|---|---|
| `Session` gains `plannedId: String? = null` | `data/Session.kt` | FR-001 |
| `encodeSession` and `decodeSession` carry the id | `data/SessionRepository.kt` | FR-001, NFR-001 |
| `List<Session>.bankedFor(planned, plan, zone)` takes the first that matches, newest first: (1) same `plannedId`; (2) no id, same name, done on the planned day; (3) no id, same name, done in the same week, and not on the day of another planned session of that name | `data/SessionRepository.kt` | FR-002 to FR-005 |

### 4.4 Saved data
| Store | Change | What older installs hold, and how it still reads |
|---|---|---|
| Room (`data/db/`) | None | No change |
| DataStore record (sessions log) | Optional fifth field: `epochSecond\|seconds\|name\|exercises\|plannedId` | Four fields. A missing or empty fifth reads as no id. Records without an id are written back with four fields, exactly as before. Older builds ignore the fifth field, but drop it when they next save |
| Plan document | None | No change |

### 4.5 Platform pieces
None.

## 5. Test approach
| Level | What | Tool |
|---|---|---|
| Unit | Four-field log reads and writes back unchanged; id round trips; finds an early, late, renamed and moved session; newest of two linked; same name twice in a week, linked and unlinked; same-week search skips linked records and other planned days; nothing found | JUnit 4 (`SessionTest.kt`) |
| Instrumented | None: no Room or screen change | |
| Manual | On the emulator: the existing "Easy day" opens its summary, and the history shows the same sessions and totals after the update | |

## 6. Risks and decisions
| Decision / risk | Why | Alternatives rejected |
|---|---|---|
| Add a field to the existing record | Smallest change; every old line stays valid | Moving the log to Room: a full migration of people's history for one field |
| Read the log and plan when a finished session is tapped | The copy in memory can be out of date or not loaded yet, which would open an empty session | Using the copy in memory |
| An id can be trusted after edits | Renaming, moving and writing a week down all keep the id, and importing a plan leaves finished sessions alone | Matching on name and day only |
| The same-week search is a guess for older records | It may pick a record from an extra workout of the same name; it only runs when nothing better matches | No search: existing early and late sessions would stay unreachable from the plan |
