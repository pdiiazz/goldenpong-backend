# AGENTS.md - goldenpong-api

Spring Boot REST API for the Golden Pong 1v1 arcade table tennis app. Manages players, match recording with live player stats, and CSV standings exports. Companion frontend: `goldenpong-frontend` (Vite on `:5173`).

## Stack and Architecture

- **Runtime**: Java 25 (Gradle toolchain), Spring Boot `4.1.2`, Gradle Wrapper (`./gradlew`).
- **Active libraries**: Spring Web MVC, Jakarta Validation, Gson `2.11.0` (JSON persistence), Apache Commons CSV `1.14.1`, JUnit 5 + MockMvc.
- **Pre-wired, currently unused**: Spring Data JPA, Flyway, and MariaDB (`compose.yaml`) are in `build.gradle` for future DB migration, not active persistence yet.
- **Layout** (`src/main/java/es/goldenpong/goldenpong/`):
  - `controllers/` — REST endpoints under `/api/{players,matches,standings}`, `@Valid` input binding, model-to-DTO mapping, and local `@ExceptionHandler(IllegalArgumentException.class)` returning `400`.
  - `services/` — Business rules (`MatchService` scoring + stats sync, `StandingsService` CSV ranking, `PlayerService` CRUD passthrough).
  - `repositories/` — File-backed JSON stores (`PlayerJsonRepository`, `MatchJsonRepository`) using Gson with `.bak` corruption recovery.
  - `models/` — `Player` and `Match` domain objects serialized directly to JSON by Gson.
  - `http/requests/` & `http/responses/` — Validation request DTOs and API response payloads.
  - `config/WebConfig.java` — Dev CORS for `localhost:5173` and `127.0.0.1:5173` on `/api/**`.
  - `src/test/resources/application.properties` — Excludes DataSource/JPA/Flyway auto-config and points persistence to `build/test-*.json`.

## Commands

- `./gradlew bootRun` — Start API on `:8080` (requires Docker running for `spring-boot-docker-compose` / MariaDB).
- `./gradlew test` — Run full JUnit 5 suite (uses isolated `build/test-*.json`, no Docker needed).
- `./gradlew test --tests "es.goldenpong.goldenpong.<TestClass>"` — Run a single test class.
- `./gradlew build` — Compile, run tests, and package JAR into `build/libs/`.

## Conventions

- **Language**: Write all code, comments, logs, error messages, and tests in **English**.
- **Layering**: Controller → Service → Repository. Use constructor injection (`private final` fields) in main code.
- **Reference pattern**: Follow `MatchController`, `MatchService`, and `MatchTests` as the template for new endpoints, domain validation, and service + MockMvc tests.
- **Naming & wire format**: Java identifiers use `camelCase`; API JSON keys and stored JSON fields use `snake_case` (`player1_id`, `games_won`, `games_lost`, `total_points`, `password_hash`).
- **Errors**: Throw `IllegalArgumentException` for business/validation violations (`400 Bad Request` via controller `@ExceptionHandler`) and `NoSuchElementException` for missing resources (`404 Not Found`).
- **Responses**: Always map models to `http/responses/*` DTOs; never expose `password_hash`.

## Domain rules / known traps

- **Project constitution & specs**: Read `docs/constitution.md` and the active spec (`specs/NNN-*/`) before touching code.
- **JSON persistence, not MariaDB**: Runtime data lives in `players.json` and `matches.json` (overridable via `goldenpong.players-file` / `goldenpong.matches-file`). Every repository method re-reads from disk and shares a `public static Integer ids` counter.
- **Dual serialization (Gson + Jackson)**: Gson serializes `models/*` by Java field name, while Jackson uses `@JsonProperty` and response DTO fields. Renaming fields on `Player` or `Match` breaks stored JSON compatibility.
- **Spring Security in tests**: `spring-boot-starter-security-test` is on the test classpath even though runtime security is disabled. Every `@AutoConfigureMockMvc` test class must include a `@TestConfiguration` `SecurityFilterChain` with CSRF disabled and `anyRequest().permitAll()`, or MockMvc returns `403`.
- **Soft delete**: Deleting a player or match sets `active = false`; records remain in JSON. `findAll`/`findById` exclude `Boolean.FALSE.equals(active)`. Inactive players' nicknames can be reused.
- **Match scoring (`MatchService`)**: `WINNING_POINTS = 7`, `MIN_WIN_MARGIN = 2`. Winner needs `>= 7` and margin `>= 2`; above `7` (deuce), margin must be **exactly** `2` (`8-6` valid, `9-6` invalid). Players must be distinct and active; `date` must match `yyyy-MM-dd`.
- **No cross-file transactions**: `MatchService` writes `matches.json` and updates `players.json` stats separately (`delta = +1` on save, `-1` on delete, `-1` then `+1` on update). Validate everything before mutating either file.
- **Corrupted JSON recovery**: On malformed JSON or records missing required fields/counters, repositories rename the file to `<name>.bak` (overwriting any previous `.bak`), reset `ids = 0`, and write `[]`. A 0-byte file is valid, not corrupt.
- **Passwords**: Currently stored and compared in plain text in `password_hash`. On `PUT /api/players/{id}`, `password` is optional (blank/null keeps the existing value) and `name` is trimmed.
- **CSV standings (`StandingsService`)**: UTF-8 without BOM, `\r\n` line endings, strict top `goldenpong.standings-limit` (default `20`). Competition ranking on ties (`1, 2, 2, 4`) when both `total_points` and `games_won` match; `name` only orders tied rows and breaks the top-N cutoff.

## How to work

- Follow the `sdd` skill (single source of truth for SDD gates, templates, and local commits) using the 3-step workflow: `/feature-start`, `/feature-plan`, and `/feature-implement` (one uncommitted TDD task → separate two-axis `code-review` → human `GO / NO GO` → local Conventional Commit, never `git push`, plus E2E validation on `T_last`).
- Use `.agents/agents/` (`coordinator.md` primary orchestrator + grilling + two-axis `code-review` + local commits on `GO`, `spec-writer.md` spec + QA, `planner.md` plan + tasks, `implementer.md` TDD only) for large, multi-phase features; reuse active subagents via `send_message` on QA/review/`NO GO` loops. For small or isolated tasks, invoke skills directly (`tdd`, `grilling`, `code-review`, `/feature-*`).
- Use the `grilling` skill during spec clarification to stress-test requirements and edge cases before planning.
- When implementing behavior or fixing bugs, follow the `tdd` skill (red-green-refactor) covering both service logic and MockMvc HTTP endpoints.
- After finishing a feature (in addition to TDD), run final end-to-end verification with the `chrome-devtools` MCP server (`.agents/plugins/chrome-devtools/`) against the running app (`:8080` API and `:5173` frontend when applicable).
- When reviewing a branch or finished work, use the `code-review` skill.

## Memory

- At the start of a session, read `MEMORY.md` to check the current project state, past decisions, and open next steps.
- When finishing a task, update `MEMORY.md` with the current state, key decisions (and why), and errors to avoid.
- Keep `MEMORY.md` concise (~50 lines max): summarize or prune outdated entries.
- When a memory entry becomes a permanent convention or rule, propose moving it to `AGENTS.md` instead of keeping it in `MEMORY.md`.
- Never store sensitive data (passwords, tokens, API keys, or personal data) in `MEMORY.md`.

## Limits

- **Always**: Add or update tests alongside code changes; keep edits scoped to the task; run commands through `./gradlew`.
- **Ask before**: Adding dependencies to `build.gradle`, creating new files/packages outside the agreed design, reformatting unrelated code, or changing API contracts / JSON field names.
- **Never**: Modify or commit runtime data files (`players.json`, `matches.json`, `*.bak`), `.env` files, or credentials in `compose.yaml`.

## Verification

- Run `./gradlew test` and verify every test passes before finishing.
- For completed features (beyond TDD unit/MockMvc tests), run final verification using the `chrome-devtools` MCP server: check live flows, network requests/responses, and confirm there are no console or runtime errors.
- Check `git status` to ensure `players.json`, `matches.json`, and `*.bak` files remain untouched.
- For endpoint, validation, or CSV changes, prove behavior with MockMvc tests (and run `./gradlew build` when touching `build.gradle` or configuration).
