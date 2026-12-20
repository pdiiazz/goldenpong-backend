# Tasks 001 — MariaDB Relational Persistence

Execution checklist for `specs/001-mariadb-persistence/plan.md`. Implement one task at a time using TDD (`./gradlew test` must pass after every task).

- [x] **T1. Configure Docker Compose, Flyway initial schema, H2 test database, JPA entities, and JPA repositories.** FR-2, FR-3, FR-4, FR-15
  - Update `compose.yaml` (`mariadb:11`, `goldenpong` DB/user, `3306:3306`, `mariadb_data` volume, `healthcheck.sh`), add `testRuntimeOnly 'com.h2database:h2'` to `build.gradle`, create `src/main/resources/db/migration/V1__init_schema.sql` (`players`, `matches`, FKs, `idx_players_active_name`), configure `src/main/resources/application.properties` and `src/test/resources/application.properties` (H2 `MODE=MariaDB`, Flyway enabled, `ddl-auto=validate`, `spring.docker.compose.enabled=false`), add `IsoDateStringConverter`, annotate `Player` and `Match` as JPA entities (preserving Gson field names and default `active = true`), and create `PlayerRepository` and `MatchRepository`.
  - Done when: `./gradlew test` passes with Flyway applying `V1__init_schema.sql` and Hibernate `ddl-auto=validate` succeeding on H2 in MariaDB mode.

- [x] **T2. Switch `PlayerService` to JPA `PlayerRepository` with trimmed lowercase nickname rules and add `PlayerTests`.** FR-1, FR-5, FR-6, FR-7, FR-8, FR-9
  - Write `PlayerTests` (service + MockMvc on H2) covering player CRUD, trim + lowercase normalization (`Locale.ROOT`) on create/update, case-insensitive active duplicate rejection (`400`), soft-delete nickname reuse across multiple deletions, optional password on update, password verification (`200`/`401`/`404`), and `password_hash` exclusion; update `PlayerService` to inject `PlayerRepository` with `@Transactional` boundaries plus `getPlayerIncludingInactive` and `updatePlayerStats`; update player seeding in `MatchTests` and `StandingsTests` to use `PlayerRepository`.
  - Done when: `./gradlew test` passes with all `PlayerTests`, `MatchTests`, and `StandingsTests` green.

- [x] **T3. Switch `MatchService` to JPA `MatchRepository` with `@Transactional` stats sync, strict calendar date validation, and inactive-player match deletion.** FR-1, FR-10, FR-11, FR-12, FR-13, FR-14, FR-15
  - Migrate `MatchTests` to `MatchRepository` + `PlayerRepository` with DB cleanup in `@BeforeEach` and add tests for impossible calendar dates (`2026-02-30` → `400`), deleting a match after a participant is soft-deleted (`204` + stats reverted), and transactional rollback on persistence failure (`FR-14`); update `MatchService` to inject `MatchRepository` + `PlayerService`, enforce `uuuu-MM-dd` `ResolverStyle.STRICT` date parsing, wrap `saveMatch`/`updateMatch`/`deleteMatch` in `@Transactional`, and revert stats via `getPlayerIncludingInactive` + `updatePlayerStats`.
  - Done when: `./gradlew test` passes with all `MatchTests` green on H2, including strict date, soft-deleted participant deletion, and rollback tests.

- [x] **T4. Migrate `StandingsTests` to relational persistence and verify CSV standings endpoints.** FR-1, FR-16
  - Remove `PlayerJsonRepository` and file cleanup from `StandingsTests`, seed/clean via `PlayerRepository` in `@BeforeEach`, and align MockMvc endpoint requests to `/api/standings/points` and `/api/standings/wins`.
  - Done when: `./gradlew test --tests "es.goldenpong.goldenpong.StandingsTests"` and full `./gradlew test` pass.

- [x] **T5. Isolate dormant legacy JSON repositories in `repositories/legacy/` and add `LegacyJsonRepositoryTests`.** FR-1, FR-17
  - Move `PlayerJsonRepository` and `MatchJsonRepository` to `es.goldenpong.goldenpong.repositories.legacy`, remove `@Repository` so Spring never wires them at runtime, remove `goldenpong.players-file`/`goldenpong.matches-file` from `src/test/resources/application.properties`, and add plain JUnit 5 `LegacyJsonRepositoryTests` using `build/test-legacy-*.json` (cleaned in `@BeforeEach`/`@AfterEach`) covering CRUD, soft delete, and `.bak` corruption recovery.
  - Done when: `./gradlew test` passes with `LegacyJsonRepositoryTests` green, zero legacy JSON beans in the Spring context, and runtime `players.json`/`matches.json` untouched.

- [x] **T6. Run full build and live Docker MariaDB + `chrome-devtools` MCP E2E verification.** FR-1, FR-2, FR-3, FR-4, FR-5, FR-6, FR-7, FR-8, FR-9, FR-10, FR-11, FR-12, FR-13, FR-14, FR-15, FR-16, FR-17
  - Run `./gradlew build` without Docker, start MariaDB via `compose.yaml` + `./gradlew bootRun`, verify Flyway schema creation on an empty DB and data persistence across container restart, verify live player/match/standings flows with `chrome-devtools` MCP (zero console/network errors), and confirm `git status` leaves `players.json`, `matches.json`, and `*.bak` untouched.
  - Done when: `./gradlew build` passes, live MariaDB E2E and restart persistence checks pass with zero errors, and `spec.md` is ready to be marked `Status: implemented`.
