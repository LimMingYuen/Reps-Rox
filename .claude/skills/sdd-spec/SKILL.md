---
name: sdd-spec
description: Start a new spec-driven feature. Creates specs/NNN-short-name/spec.md from the template and fills it from the user's description.
argument-hint: "<feature description>"
disable-model-invocation: true
---

Create a feature spec for: $ARGUMENTS

1. If the change is small by the test in `CLAUDE.md` ("Spec-driven workflow"), say so and ask whether to make it directly instead.
2. Look in `specs/` for the highest `NNN-` folder number and use the next one (start at `001`).
3. Pick a short kebab-case name (2–4 words) and create `specs/NNN-short-name/`.
4. Copy `specs/_template/spec.md` into it and fill every section from the description above.
   - Write **what** and **why** only. No frameworks, tables or file names.
   - Split the work into user stories ordered P1, P2, ... Each needs Given / When / Then scenarios.
   - Number requirements `FR-001`, `NFR-001`, success criteria `SC-001`.
   - Where you would have to guess, write `[NEEDS CLARIFICATION: question]` instead. Keep it to the 5 most important.
5. Show the user a short summary: the stories, and the list of clarification questions.
6. Update `spec.md` with their answers, set Status to "In review" and ask them to approve it.
7. When they approve, set Status to Approved and fill in the approval line.

Do not create plan.md or write any code.
