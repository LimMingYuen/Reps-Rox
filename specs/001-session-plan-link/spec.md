# Feature Spec: Link finished sessions to the plan

| Field | Value |
|---|---|
| Feature ID | 001 |
| Branch | `001-session-plan-link` |
| Status | Approved |
| Owner | Ming Yuen Lim |
| Created | 2026-12-19 |

> This file says **what** and **why**. No tech choices here; those go in `plan.md`.

## 1. Problem / goal
A finished session is found again by its name and the day it was planned for. An athlete who trains a day early or late taps a finished session and gets an empty one instead of its summary. Finishing that saves the workout twice, which inflates the session count and weekly volume. Done means a finished session always opens its own summary, whichever day it was done.

## 2. User stories

### US1 — Open the right summary whatever day I trained (Priority: P1)
**As an** athlete, **I want** a finished session on my plan to open what I did for it, **so that** training early or late does not hide my work or save it twice.

**Acceptance scenarios**
1. **Given** "Easy day" is planned for Sunday, **when** I finish it on Saturday and then tap it on the week, **then** I see Saturday's summary.
2. **Given** a session planned for Friday, **when** I finish it on Saturday and tap it, **then** I see Saturday's summary.
3. **Given** two sessions with the same name in one week, both finished, **when** I tap each, **then** each opens its own summary.
4. **Given** I finished a session and then renamed it or moved it to another day, **when** I tap it, **then** I still see its summary.

### US2 — Find sessions I finished before this update (Priority: P2)
**As an** athlete with existing history, **I want** older finished sessions to open too, **so that** I do not save them again by mistake.

**Acceptance scenarios**
1. **Given** a session finished on its planned day before the update, **when** I tap it, **then** its summary opens as it does now.
2. **Given** a session finished on another day of the same week before the update, **when** I tap it, **then** its summary opens.

## 3. Edge cases
- The same planned session was finished twice: the newest one opens. Both stay in the history.
- The finished record is gone, because its month was exported and cleared, or is an older one that cannot be matched: the session opens as it does today.
- The planned session was deleted: the finished one stays in the history and still opens from Last sessions.
- An older record could match two planned sessions of the same name: the one planned for the day it was done gets it.
- The week was printed from the repeating plan and is only written down once something in it is finished: the link still holds.

## 4. Functional requirements
- **FR-001:** Finishing a strength session must record which planned session it was for.
- **FR-002:** Tapping a finished session on the plan or on Today must open the record linked to it, whatever its name or date.
- **FR-003:** Where several records are linked to one planned session, the newest must open.
- **FR-004:** Where no record is linked, the system must look for an unlinked one of the same name done on the planned day, then for one done in the same week.
- **FR-005:** A record done on the planned day of another session of the same name must not be taken by the same-week search.

## 5. Non-functional requirements
- **NFR-001 Existing data:** Every session saved before this change must still load with nothing lost or altered. No existing record is deleted, duplicates included.
- **NFR-002 Performance:** Opening a summary must not become noticeably slower.

## 6. Key entities
| Entity | What it represents | Key fields |
|---|---|---|
| Planned session | A workout on the week | Day, name, finished or not |
| Finished session | What was actually done | When, name, duration, sets, and now the planned session it was for (empty on older records) |

## 7. Success criteria
- **SC-001:** A session finished on any day other than its planned one opens its summary in one tap.
- **SC-002:** The existing history shows the same sessions, sets and totals before and after the update.

## 8. Out of scope
- Deleting or merging duplicates already saved.
- Runs, which are marked done but have no summary.
- Changing the day a planned session sits on when it is done on another.

## 9. Open questions
None.

## Review checklist
- [x] No implementation details (frameworks, tables, endpoints)
- [x] Every requirement is testable
- [x] Every clarification marker answered and removed
- [x] Approved by Ming Yuen Lim on 2026-12-19
