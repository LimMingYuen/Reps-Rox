---
name: sdd-implement
description: Build a feature from its approved spec, plan and tasks using the manager, dev, reviewer and tester agents.
argument-hint: "<feature number, e.g. 001> [phase]"
disable-model-invocation: true
---

Implement the feature and optional phase given here: $ARGUMENTS

1. The first argument is the feature number. Check `specs/<number>-*/` has an Approved `spec.md`, an Approved `plan.md` and a `tasks.md`. If not, stop and say which step is missing (`/sdd-spec`, `/sdd-plan`, `/sdd-tasks`).
2. If the current branch is `main`, create the branch named in `spec.md` and switch to it. If there are uncommitted changes outside `specs/`, ask the user first.
3. Use the **manager** subagent. Tell it the feature folder path and, if a second argument was given, which phase to run. Otherwise it runs all unticked phases in order.
4. When the manager reports back, run the build, unit test and lint commands from `CLAUDE.md` yourself, then show the user:
   - tasks done / total
   - build, test and lint results
   - the reviewer's verdict and any must-fix items left
   - anything that needs their decision or a manual check on a device
5. Do not commit, push or open a pull request unless the user asks.
