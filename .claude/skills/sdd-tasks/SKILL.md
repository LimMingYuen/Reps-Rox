---
name: sdd-tasks
description: Break an approved plan into an ordered, agent-tagged task list at specs/NNN-*/tasks.md.
argument-hint: "<feature number, e.g. 001>"
disable-model-invocation: true
---

Create the task list for feature `$ARGUMENTS`.

1. Open `specs/$ARGUMENTS-*/plan.md`. If it is not marked Approved, stop and say so.
2. Copy `specs/_template/tasks.md` into the feature folder and fill it from `spec.md` and `plan.md`:
   - Phases: Foundation → one phase per user story in priority order → Polish. Leave out a phase with no work in it.
   - Number tasks `T001`, `T002`, ... in the order they should run. They run one at a time.
   - Tag every task with its agent: `[android-dev]` or `[tester]`, and its story `[US1]` where it has one.
   - Every task names the file(s) it changes. One task should be small enough to finish and check in one go, and must leave the app building.
   - Put each test task straight after the code it covers, never before it.
   - End each phase with a **Checkpoint** line.
3. Check every FR and every acceptance scenario is covered by at least one task. List any that are not.
4. Show the user the phase list and task count. Ask them to approve before implementing.

Do not write any code.
