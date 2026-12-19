# MEMORY.md - State Diary

Cross-session project memory. Keep under ~50 lines: summarize or prune anything no longer relevant.

## Current state

- **v1 working on `main`**: REST API for players (`/api/players`), matches (`/api/matches`), and CSV standings (`/api/standings/{points,wins}`), with dev CORS for `goldenpong-frontend` (`:5173`).
- **Storage**: Active persistence uses Gson JSON files in the repo root (`players.json`, `matches.json`). Tests use isolated `build/test-*.json` files without Docker.
- **Recent changes**: Match winning score changed from 11 to 7 (`b1b499e`), all messages/comments/tests translated to English (`eb924c5`), optional password on `PUT /api/players/{id}` (`5227ff5`), and `.bak` recovery for corrupted JSON files (`14f07d5`).

## Decisions (and why)

- **JSON files before MariaDB**: Allowed rapid delivery of v1 domain rules and endpoints while keeping Spring Data JPA, Flyway, and `compose.yaml` pre-wired for the DB migration.
- **Date stored as `yyyy-MM-dd` string**: Matches frontend format and avoids custom Gson `LocalDate` adapters.
- **7-point games (win by 2)**: Lowered from 11 to make arcade 1v1 matches faster.
- **Soft delete (`active = false`)**: Keeps historical integrity and lets inactive players' nicknames be reused.
- **Plain-text passwords in `password_hash`**: Temporary v1 shortcut while `spring-boot-starter-security` is disabled; `PlayerResponse` already omits the field.
- **Final E2E testing with Chrome DevTools MCP**: Configured as a project plugin in `.agents/plugins/chrome-devtools/` to verify completed features in a real browser alongside TDD.
- **Spec-Driven Development (SDD) in English**: `docs/constitution.md` + `sdd` skill + 3 commands (`/feature-start`, `/feature-plan`, `/feature-implement`) enforce spec-first development (`specs/NNN-*/`) and task-by-task TDD with final `chrome-devtools` validation.
- **Tool-agnostic SDD agents (`.agents/agents/`)**: Added `coordinator.md` (`mode: primary`), `planner.md` (`mode: subagent`), and `implementer.md` (`mode: subagent`) using minimal YAML frontmatter (`name`, `description`, `mode`) and context pointers to existing skills.

## Lessons and errors to avoid

- **Standings route mismatch**: `StandingsController` maps `/api/standings/points` and `/api/standings/wins`, while `StandingsTests` requests `/api/standings/points.csv` and `/api/standings/wins.csv` — check this before touching standings endpoints.
- **Test cleanup**: Always clean up `build/test-*.json` and any `.bak` files in `@BeforeEach`/`@AfterEach` so corruption recovery and static `ids` counters do not leak across tests.

## Next steps

- Migrate persistence from JSON repositories to MariaDB with Spring Data JPA and Flyway migrations (`src/main/resources/db`).
- Enable Spring Security and hash passwords properly instead of storing plain text.
