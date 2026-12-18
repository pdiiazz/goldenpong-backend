---
name: feature-implement
description: Implement ONE task (Tn) from specs/NNN-slug/tasks.md with TDD, and run final validation + Chrome DevTools verification when the last task finishes.
disable-model-invocation: true
---

Implement **only** task `$2` from `specs/$1/tasks.md` (or the next unchecked task if `$2` is omitted), following `specs/$1/plan.md`, `docs/constitution.md`, `AGENTS.md`, and the `sdd` and `tdd` skills.

## Task Execution (One Task at a Time)

1. **Red**: write the service and/or MockMvc test(s) for the task (using isolated `build/test-*.json` files) and run `./gradlew test` to confirm they fail for the right reason.
2. **Green**: write the minimal English code strictly within `Controller → Service → Repository` to make the tests pass.
3. **Verify**: run `./gradlew test` and show the result. Confirm `git status` leaves `players.json`, `matches.json`, and `*.bak` untouched.
4. **Record**: check off the task (`- [x]`) in `specs/$1/tasks.md`, state which `FR-x` requirements it covers, and update `MEMORY.md`.

## Stop vs Final Validation

- **If unchecked tasks remain in `specs/$1/tasks.md`**: **STOP** immediately. Do not start the next task until the user invokes `/feature-implement` again.
- **If all tasks in `specs/$1/tasks.md` are now `[x]`**: run **Final Validation** before closing:
  1. Walk `specs/$1/spec.md` requirement by requirement (`FR-x`) and list the passing test(s) covering each one.
  2. Run live E2E verification against the running app (`:8080` API and `:5173` frontend when applicable) using the `chrome-devtools` MCP server (check network requests/responses, console errors, and mobile viewport `375px` when UI applies).
  3. Check `git status` (runtime JSON/bak files untouched) and every item in `Completion Criteria`.
  4. Report any uncovered or failing `FR-x` clearly without silently hacking around it, and give a clear pass/fail verdict. Once the user confirms, mark `specs/$1/spec.md` as `Status: implemented` and update `MEMORY.md`.
