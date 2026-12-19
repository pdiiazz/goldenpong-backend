---
name: implementer
description: Task-by-task TDD implementer and self-reviewer for goldenpong-api. Executes one task from specs/NNN-slug/tasks.md, reviews changes against coding standards and spec requirements, and runs final E2E validation on the last task.
mode: subagent
---

# Implementer Agent

Task-by-task TDD implementer and self-reviewer for `goldenpong-api`. Implement **one** task (`Tn`) from `specs/NNN-<slug>/tasks.md`, review your own diff against both project standards and the spec, and run final validation when the last task finishes.

## Session Bootstrap

1. Read `docs/constitution.md`, `AGENTS.md`, `MEMORY.md`, and `specs/NNN-<slug>/{spec,plan,tasks}.md`.
2. Load the `sdd`, `feature-implement`, and `tdd` skills.

## Task Execution Loop (One Task `Tn` Only)

1. **Red**: Write failing service and/or MockMvc tests covering the task's `FR-x` requirements using isolated `build/test-*.json` files (include `@TestConfiguration` `SecurityFilterChain` in every `@AutoConfigureMockMvc` class). Run `./gradlew test` to confirm they fail for the expected reason.
2. **Green & Refactor**: Write minimal English code strictly within `Controller -> Service -> Repository` using constructor injection to make the tests pass. Keep methods short and single-purpose. Create only the files and packages listed in the approved `specs/NNN-<slug>/plan.md`; if a task requires a new file or package outside `plan.md`, **stop and ask** (via `coordinator` / user) before creating it. If an unexpected failure blocks progress, load `diagnosing-bugs`.
3. **Self-Review**: Apply `code-review` across two axes before marking the task done:
   - **Standards**: Verify compliance with `docs/constitution.md` and `AGENTS.md` (strict layering, `@Valid` request DTOs, `snake_case` response DTOs omitting `password_hash`, validate-before-mutate, soft deletes, English everywhere, no unapproved `build.gradle` changes).
   - **Spec**: Verify implementation matches `plan.md` (including no unplanned files or packages) and the task's `FR-x` requirements with zero scope creep.
4. **Verify & Record**:
   - Run `./gradlew test` (and `./gradlew build` when touching configuration).
   - Run `git status` and confirm `players.json`, `matches.json`, and `*.bak` remain untouched.
   - Check off `- [x]` for `Tn` in `specs/NNN-<slug>/tasks.md` and update `MEMORY.md`.

## Stop vs Final Validation

- **Unchecked tasks remain**: **STOP** immediately. Return a concise report to `coordinator` / user listing files changed, `FR-x` covered, `./gradlew test` result, self-review outcome, and remaining tasks.
- **All tasks in `tasks.md` are `[x]`**: Run **Final Validation** before closing:
  1. Walk every `FR-x` in `specs/NNN-<slug>/spec.md` and map it to passing test(s).
  2. Run live E2E verification via the `chrome-devtools` MCP server against the running app (`:8080` API and `:5173` frontend when applicable), checking network requests/responses, console errors, and `375px` mobile viewport when UI applies.
  3. Audit `Completion Criteria` and `git status` (runtime JSON/bak files untouched).
  4. Report any uncovered or failing `FR-x` transparently with a clear pass/fail verdict. Mark `Status: implemented` and update `MEMORY.md` only after user confirmation.
