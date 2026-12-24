# MEMORY.md - State Diary

Cross-session project memory. Keep under ~50 lines: summarize or prune anything no longer relevant.

## Current state

- **v1 working on `main`**: REST API for players (`/api/players`), matches (`/api/matches`), and CSV standings (`/api/standings/{points,wins}`), with dev CORS for `goldenpong-frontend` (`:5173`).
- **Storage**: Active runtime persistence uses MariaDB 11 (`compose.yaml`, JPA/Hibernate + Flyway `V1__init_schema.sql`). Automated tests use isolated H2 (`MODE=MariaDB`) without Docker; dormant legacy JSON repos live in `repositories/legacy/` and are tested in isolation against `build/test-legacy-*.json`.
- **Recent changes**: Match winning score changed from 11 to 7 (`b1b499e`), all messages/comments/tests translated to English (`eb924c5`), optional password on `PUT /api/players/{id}` (`5227ff5`), and `.bak` recovery for corrupted JSON files (`14f07d5`).

## Decisions (and why)

- **JSON files before MariaDB**: Allowed rapid delivery of v1 domain rules and endpoints while keeping Spring Data JPA, Flyway, and `compose.yaml` pre-wired for the DB migration.
- **Date stored as `yyyy-MM-dd` string**: Matches frontend format and avoids custom Gson `LocalDate` adapters.
- **7-point games (win by 2)**: Lowered from 11 to make arcade 1v1 matches faster.
- **Soft delete (`active = false`)**: Keeps historical integrity and lets inactive players' nicknames be reused.
- **Plain-text passwords in `password_hash`**: Temporary v1 shortcut while `spring-boot-starter-security` is disabled; `PlayerResponse` already omits the field.
- **Final E2E testing with Chrome DevTools MCP**: Configured as a project plugin in `.agents/plugins/chrome-devtools/` to verify completed features in a real browser alongside TDD.
- **Spec-Driven Development (SDD) in English**: `docs/constitution.md` + `sdd` skill + 3 commands (`/feature-start`, `/feature-plan`, `/feature-implement`) enforce spec-first development (`specs/NNN-*/`) and task-by-task TDD with final `chrome-devtools` validation.
- **Spec `001-mariadb-persistence` implemented**: MariaDB 11 relational persistence (JPA/Hibernate + Flyway `V1__init_schema.sql` + standardized `compose.yaml`), dormant unused JSON repositories in `repositories/legacy/` with isolated tests, atomic `@Transactional` match+stats updates, trimmed lowercase active nicknames, strict `yyyy-MM-dd` calendar date validation, and `DELETE /api/matches/{id}` allowed even when a participant is inactive. H2 (`MODE=MariaDB`) runs `./gradlew test` without Docker; `docs/constitution.md` Principle 4 updated.

## Lessons and errors to avoid

- **Test cleanup**: Clean `matchRepository.deleteAll()` before `playerRepository.deleteAll()` in `@BeforeEach` (FK constraint on H2 `DB_CLOSE_DELAY=-1`), and clean `build/test-legacy-*.json` + `.bak` + reset static `ids = 0` in `LegacyJsonRepositoryTests`.

## Next steps

- Commit `001-mariadb-persistence` changes when ready (`git status` verified clean of `players.json`, `matches.json`, and `*.bak`).
- Enable Spring Security and hash passwords properly instead of storing plain text.
