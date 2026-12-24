---
name: sdd
description: Single source of truth for Spec-Driven Development in goldenpong-api (docs/constitution.md and specs/NNN-slug/). Defines lifecycle, templates, approval/GO gates, two-axis review, and local commit rules.
---

# Spec-Driven Development (SDD)

Authoritative reference for SDD in `goldenpong-api`. All specs, plans, tasks, code, comments, logs, and tests are written in **English**. Other SDD skills and agents point here rather than repeating these rules.

## Lifecycle

`Constitution → Spec → QA → Plan → Tasks → Implement (Tn) → Code Review → Human GO/NO GO → Local Commit → (repeat) → Final Validation`

- **Folder layout**: `specs/NNN-<slug>/{spec,plan,tasks}.md` (sequential `001`, `002`, ...).
- **Spec is authoritative**: implement only what is in `spec.md`; if a decision is missing, stop and ask.
- **Spec-first changes**: any requirement change updates `spec.md` first, then `plan.md` and `tasks.md`, and code last.
- **Session memory**: update `MEMORY.md` when a phase or task closes.
- **Status checks**: report current phase, `spec.md` status, completed/pending tasks (`x of y`), and the next `/feature-*` command without editing files.

## Approval Gates & Local Commit Contract

- **Phase gates**: wait for explicit user approval after Spec QA (`Status: approved`), after `plan.md`, and after `tasks.md`. No git commit is created at these gates.
- **Per-task `GO / NO GO` gate**:
  1. Implement **one** task `Tn` via the `tdd` skill (vertical slices, public seams, red → green) and leave all changes **uncommitted**.
  2. Run the `code-review` skill (two-axis Standards + Spec review in fresh parallel subagents against `HEAD` + untracked files) **outside** the implementer's context.
  3. Present test results and both review axes to the user and wait for explicit **`GO`** or **`NO GO`**.
  4. On **`NO GO`**: fix in the same working tree, re-run `./gradlew test` and `code-review`, and ask again.
  5. On **`GO`**: create a **local** Conventional Commit in English:
     `<type>(<NNN-slug>): Tn <descriptive summary>`
     Allowed types: `feat`, `fix`, `refactor`, `test`, `docs`, `chore`.
- **Commit contents**:
  - `T1`: code, tests, `specs/<NNN-slug>/{spec,plan,tasks}.md`, and `MEMORY.md`.
  - `T2..T(n-1)`: code, tests, `specs/<NNN-slug>/tasks.md`, and `MEMORY.md`.
  - `T_last`: run Final Validation (`FR-x` traceability + `chrome-devtools` MCP E2E) before the single final `GO / NO GO`; on `GO`, set `Status: implemented` in `spec.md`, update `MEMORY.md`, and include everything in `T_last`'s commit.
- **Hard guardrails**: **NEVER run `git push`** (local commits only). Never stage or modify runtime files (`players.json`, `matches.json`, `*.bak`).

## Spec Template (`specs/NNN-<slug>/spec.md`)

Describe **WHAT** and **WHY** only (no stack, architecture, or file names). Every `FR-x` must be objectively verifiable (exact HTTP codes/behaviors, measurable outcomes).

```markdown
# Spec NNN — <Feature Name>
Status: draft | approved | implemented

## Context & Goal
<One paragraph: problem solved and why it matters.>

## Users / Actors
<Who uses this feature.>

## User Stories
- US-1: As a <role>, I want <action> so that <benefit>.

## Definitions
<Only when domain terms could be interpreted in more than one way.>

## Functional Requirements (EARS)
- FR-1: WHEN <event>, THE SYSTEM SHALL <verifiable response>.
- FR-2: IF <unwanted condition>, THEN THE SYSTEM SHALL <verifiable response>.
- FR-3: WHILE <state>, THE SYSTEM SHALL <verifiable response>.
- FR-4: THE SYSTEM SHALL <ubiquitous behavior>.

## Non-Functional Requirements
<Only what applies: performance, security, compatibility, wire format.>

## Edge Cases
<Empty inputs, duplicates, corrupted data, boundaries, inactive records.>

## Out of Scope
<Explicitly excluded from this iteration.>

## Completion Criteria
<Every FR covered by passing tests + E2E verification of main flow.>

## Open Questions
- [NEEDS CLARIFICATION] <question>
```

## Plan Format (`specs/NNN-<slug>/plan.md`)

- **Files & layer responsibilities**: exact files to create/modify following `Controller → Service → Repository` and `docs/constitution.md`.
- **Contracts & domain rules**: `@Valid` request DTOs, `snake_case` response DTOs (never `password_hash`), validation rules, and `400`/`404` mapping.
- **Algorithms / flow**: concise pseudocode for non-trivial logic.
- **Technical decisions**: key choices with rejected alternatives and rationale.
- **Test strategy**: isolated service + MockMvc tests via `./gradlew test` (per `AGENTS.md`), plus `chrome-devtools` MCP E2E checks when applicable.
- **Traceability**: map every section to the `FR-x` IDs it satisfies.

## Tasks Format (`specs/NNN-<slug>/tasks.md`)

```markdown
- [ ] **T1. <Short task description>.** FR-1, FR-2
  - Done when: <verifiable check>.
```

- Dependency-ordered, max 20–30 minutes per task, **at most 10 tasks** (propose splitting the spec if more are needed).
