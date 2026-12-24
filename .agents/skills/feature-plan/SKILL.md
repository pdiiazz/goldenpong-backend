---
name: feature-plan
description: Create specs/NNN-slug/plan.md from an approved spec, wait for approval, then split it into specs/NNN-slug/tasks.md.
---

Create `plan.md` and `tasks.md` for `specs/$1/` without writing application code.

Read `docs/constitution.md`, `AGENTS.md`, `MEMORY.md`, and `specs/$1/spec.md`, and load `sdd`.

## Preconditions

- Stop immediately if `specs/$1/spec.md` is not `Status: approved` or has any `[NEEDS CLARIFICATION]` item.

## Steps

1. **Draft `plan.md`**: write `specs/$1/plan.md` following the `sdd` Plan Format.
2. **Plan gate**: present `plan.md` and wait for explicit user approval before creating `tasks.md`.
3. **Draft `tasks.md`**: split the approved plan into `specs/$1/tasks.md` following the `sdd` Tasks Format.
4. **Gate**: update `MEMORY.md`, present `tasks.md`, and **STOP** (see `sdd` for commit timing). Next command: `/feature-implement $1 T1`.
