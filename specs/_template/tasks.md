# Tasks: {{FEATURE_NAME}}

**Inputs:** [spec.md](./spec.md), [plan.md](./plan.md)

## Format
`- [ ] T001 [US1] [agent] Description — path/to/file`

- Tasks run one at a time, in order. Each one leaves the app building.
- `[US1]` = the user story it delivers. Foundation tasks have none.
- `[agent]` = `android-dev` or `tester`.
- Tick an `android-dev` task when build, existing unit tests and lint pass. Tick a `tester` task when its new tests pass too.

## Phase 1 — Foundation (blocks all user stories)
- [ ] T001 [android-dev] {{Model and pure functions}} — `{{data/...}}`
- [ ] T002 [tester] {{Tests for those functions and the saved format}} — `{{app/src/test/...}}`
- [ ] T003 [android-dev] {{Repository, Room entity + migration}} — `{{data/...}}`

**Checkpoint:** existing data still loads and the app behaves as before.

## Phase 2 — US1: {{title}} (P1)
- [ ] T004 [US1] [android-dev] {{ViewModel state and events}} — `{{ui/...}}`
- [ ] T005 [US1] [android-dev] {{Screen or dialog}} — `{{ui/screens/...}}`
- [ ] T006 [US1] [tester] {{Tests for acceptance scenarios 1–2}} — `{{app/src/test/...}}`

**Checkpoint:** US1 works end to end and can be demoed on its own.

## Phase 3 — US2: {{title}} (P2)
- [ ] T007 [US2] [android-dev] {{...}} — `{{path}}`

**Checkpoint:** US2 works without breaking US1.

## Phase 4 — Polish
- [ ] T008 [android-dev] {{Accessibility, font scaling, rotation}} — `{{path}}`
- [ ] T009 [android-dev] {{README, if what it describes has changed}} — `README.md`
- [ ] T010 [tester] {{Full test run, recorded below}} — `specs/{{NNN-short-name}}/tasks.md`

**Checkpoint:** full review against spec, plan and CLAUDE.md.

## Results
| Date | Build | Unit | Instrumented | Lint | Notes |
|---|---|---|---|---|---|
| | | | | | |
