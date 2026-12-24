---
name: feature-implement
description: Implement ONE task (Tn) from specs/NNN-slug/tasks.md with TDD, run separate two-axis code-review, pause for human GO/NO GO before local commit, and run Final Validation on T_last.
---

Implement **only** task `$2` from `specs/$1/tasks.md` (or the next unchecked task if `$2` is omitted).

Read `specs/$1/{spec,plan,tasks}.md`, `docs/constitution.md`, `AGENTS.md`, and `MEMORY.md`, and load `sdd`, `tdd`, and `code-review`.

## Steps

1. **Implement `Tn` (uncommitted)**: follow `tdd` (agree seams, vertical slices, red → green) strictly within `specs/$1/plan.md`. Run `./gradlew test`, check `git status`, check off `- [x]` in `specs/$1/tasks.md`, and update `MEMORY.md`. Leave all changes **uncommitted**.
2. **Final Validation (only on `T_last`)**: when every task in `tasks.md` is `[x]`, map each `FR-x` in `spec.md` to passing tests, run live E2E checks via `chrome-devtools` MCP (`:8080` API / `:5173` frontend), and audit `Completion Criteria`.
3. **Two-axis `code-review`**: run the `code-review` skill against `HEAD` (uncommitted diff + untracked files) using two fresh parallel subagents (Standards + Spec) — never as self-review inside the implementer's context.
4. **Human `GO / NO GO` & local commit**: present test results, both `code-review` reports (and Final Validation verdict on `T_last`), and follow the `sdd` Approval Gates & Local Commit Contract.
