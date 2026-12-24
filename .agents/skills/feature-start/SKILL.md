---
name: feature-start
description: Start a new feature — run grilling directly with the user, draft specs/NNN-slug/spec.md, run QA review, and mark it approved.
---

Take `$ARGUMENTS` from idea to an approved `spec.md` without writing application code.

Read `docs/constitution.md`, `AGENTS.md`, and `MEMORY.md`, and load `sdd` and `grilling`.

## Steps

1. **Assign folder**: pick the next sequential `specs/NNN-<slug>/` folder.
2. **Grill directly**: run `grilling` with the user (in multi-agent mode, `coordinator` owns this conversation) until ambiguities, edge cases, errors, and scope boundaries are settled.
3. **Draft `spec.md`**: write `specs/NNN-<slug>/spec.md` (`Status: draft`) using the `sdd` template (delegated to `spec-writer` in multi-agent mode).
4. **QA review**: audit `spec.md` for unverifiable requirements, contradictions, missing edge cases, and constitution conflicts; mark unresolved gaps `[NEEDS CLARIFICATION]`.
5. **Close gaps & approve**: resolve every finding with the user (resume the same `spec-writer` via `send_message` in multi-agent mode) until zero `[NEEDS CLARIFICATION]` remain, then set `Status: approved` after explicit approval.
6. **Gate**: update `MEMORY.md` and **STOP** (see `sdd` for commit timing). Next command: `/feature-plan NNN-<slug>`.
