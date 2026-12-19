---
name: sdd-plan
description: Write the technical plan for an approved spec. Creates specs/NNN-*/plan.md for RepsRox's stack.
argument-hint: "<feature number, e.g. 001>"
disable-model-invocation: true
---

Write the plan for feature `$ARGUMENTS`.

1. Open `specs/$ARGUMENTS-*/spec.md`. If it still contains `[NEEDS CLARIFICATION`, stop and list those questions. If it is not marked Approved, stop and ask the user to approve it.
2. Read `CLAUDE.md` and look at the existing code the feature touches (screens, ViewModels, repositories, DAOs, `Screen.kt`, `RepsRoxApp.kt`, manifest).
3. Copy `specs/_template/plan.md` into the feature folder and fill it:
   - Use the versions and patterns already in the repo. Do not add a library without a line in "Risks and decisions".
   - Every row in the design tables names a real file path and the requirement ID it serves.
   - Fill "Saved data" for any change to Room, a DataStore record or the plan document: what older installs hold and how it still reads.
   - Fill the rules check honestly; explain any "no".
4. Show the user the summary, the file list and the risks. Ask them to approve.
5. When they approve, set Status to Approved with their name and today's date.

Do not create tasks.md or write any code.
