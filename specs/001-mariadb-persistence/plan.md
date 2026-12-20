# Plan 001 — MariaDB Relational Persistence

Technical plan for `specs/001-mariadb-persistence/spec.md` (`Status: approved`).

## 1. Files & Layer Responsibilities

Follows strict `Controller → Service → Repository` layering with constructor injection (`docs/constitution.md` Principle 1).

### Infrastructure, Build & Configuration
- `build.gradle` (modify) — Add `testRuntimeOnly 'com.h2database:h2'` (pre-approved) so `./gradlew test` runs against an in-memory relational database in MariaDB compatibility mode without Docker.
- `compose.yaml` (modify) — Standardize local MariaDB service: `mariadb:11`, database/user `goldenpong`, fixed port `3306:3306`, named persistent volume `mariadb_data`, and `healthcheck.sh --connect --innodb_initialized`.
- `src/main/resources/application.properties` (modify) — Enable Flyway (`spring.flyway.enabled=true`, `classpath:db/migration`), set `spring.jpa.hibernate.ddl-auto=validate` and `spring.jpa.open-in-view=false`. Do **not** hardcode `spring.datasource.url` so `spring-boot-docker-compose` auto-wires the container on `./gradlew bootRun` (and production/CI can supply `SPRING_DATASOURCE_*` env vars).
- `src/main/resources/db/migration/V1__init_schema.sql` (create) — Initial Flyway migration creating `players` and `matches` tables, primary keys, foreign keys (`fk_matches_player1`, `fk_matches_player2`), and index `idx_players_active_name`.
- `src/test/resources/application.properties` (modify) — Remove DataSource/JPA/Flyway auto-config exclusions; configure H2 in `MODE=MariaDB` (`jdbc:h2:mem:goldenpong_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1`), `ddl-auto=validate`, Flyway enabled, and `spring.docker.compose.enabled=false`.

### Models & Converters (`models/`)
- `src/main/java/es/goldenpong/goldenpong/models/IsoDateStringConverter.java` (create) — JPA `AttributeConverter<String, LocalDate>` converting `yyyy-MM-dd` strings to/from SQL `DATE` columns.
- `src/main/java/es/goldenpong/goldenpong/models/Player.java` (modify) — Add JPA `@Entity`, `@Table(name = "players")`, `@Id`, `@GeneratedValue(strategy = GenerationType.IDENTITY)`, and `@Column` mappings while preserving exact Java field names (`password_hash`, `games_won`, `games_lost`, `total_points`) and default `active = true` so dormant Gson serialization remains compatible.
- `src/main/java/es/goldenpong/goldenpong/models/Match.java` (modify) — Add JPA `@Entity`, `@Table(name = "matches")`, `@Id`, `@GeneratedValue(strategy = GenerationType.IDENTITY)`, `@Convert(converter = IsoDateStringConverter.class)` on `date` (`@Column(name = "match_date", nullable = false)`), and `@Column` mappings for `player1_id`, `player2_id`, `points1`, `points2`, `active` (default `true`).

### Repositories (`repositories/` & `repositories/legacy/`)
- `src/main/java/es/goldenpong/goldenpong/repositories/PlayerRepository.java` (create) — `JpaRepository<Player, Integer>` with:
  - `List<Player> findByActiveTrue()`
  - `Optional<Player> findByIdAndActiveTrue(Integer id)`
  - `boolean existsByNameIgnoreCaseAndActiveTrue(String name)`
  - `boolean existsByNameIgnoreCaseAndActiveTrueAndIdNot(String name, Integer id)`
- `src/main/java/es/goldenpong/goldenpong/repositories/MatchRepository.java` (create) — `JpaRepository<Match, Integer>` with:
  - `List<Match> findByActiveTrue()`
  - `Optional<Match> findByIdAndActiveTrue(Integer id)`
- `src/main/java/es/goldenpong/goldenpong/repositories/legacy/PlayerJsonRepository.java` (move from `repositories/`, remove `@Repository`) — Dormant, non-Spring-managed legacy JSON store; never instantiated at runtime.
- `src/main/java/es/goldenpong/goldenpong/repositories/legacy/MatchJsonRepository.java` (move from `repositories/`, remove `@Repository`) — Dormant, non-Spring-managed legacy JSON store; never instantiated at runtime.

### Services (`services/`)
- `src/main/java/es/goldenpong/goldenpong/services/PlayerService.java` (modify) — Inject `PlayerRepository` instead of `PlayerJsonRepository`. Enforce nickname trimming + lowercase normalization (`Locale.ROOT`), case-insensitive active uniqueness (`IllegalArgumentException` → `400`), soft delete (`active = false`), `@Transactional` write boundaries, plus internal package/service methods `getPlayerIncludingInactive(Integer id)` and `updatePlayerStats(Player player)` for `MatchService`.
- `src/main/java/es/goldenpong/goldenpong/services/MatchService.java` (modify) — Inject `MatchRepository` and `PlayerService`. Add strict calendar date validation (`uuuu-MM-dd`, `ResolverStyle.STRICT`), wrap `saveMatch`, `updateMatch`, and `deleteMatch` in `@Transactional` for atomic match + player stats updates, and allow `deleteMatch` to revert stats even when a participating player was previously soft-deleted.
- `src/main/java/es/goldenpong/goldenpong/services/StandingsService.java` (unchanged) — Already reads active players via `PlayerService.getPlayers()`, so it automatically uses MariaDB with zero logic changes.

### Controllers & DTOs (`controllers/`, `http/`)
- `PlayerController.java`, `MatchController.java`, `StandingsController.java`, `http/requests/*`, `http/responses/*` (unchanged) — Preserve 100% of REST routes, `@Valid` DTOs, `snake_case` JSON responses, HTTP status codes (`200`, `201`, `204`, `400`, `401`, `404`), and `password_hash` exclusion.

### Tests (`src/test/java/es/goldenpong/goldenpong/`)
- `GoldenpongApplicationTests.java` (verify/update) — Confirms Spring Boot context, Flyway migration, and Hibernate schema validation boot cleanly on H2 in MariaDB mode.
- `PlayerTests.java` (create) — Service + MockMvc tests on H2 for player CRUD, nickname trimming and lowercase normalization on create/update, case-insensitive active uniqueness, soft-delete nickname reuse across multiple deletions, optional password update, password verify (`200`/`401`/`404`), and `password_hash` exclusion.
- `MatchTests.java` (modify) — Migrate from `PlayerJsonRepository`/`MatchJsonRepository` to `PlayerRepository`/`MatchRepository` with DB cleanup in `@BeforeEach`; add tests for impossible calendar dates (`2026-02-30` → `400`), deleting a match after a participant is soft-deleted (`204` + stats reverted), and transactional rollback on failure (`FR-14`).
- `StandingsTests.java` (modify) — Migrate from `PlayerJsonRepository` to `PlayerRepository` with DB cleanup in `@BeforeEach` and align MockMvc paths to the actual controller endpoints `/api/standings/points` and `/api/standings/wins`.
- `LegacyJsonRepositoryTests.java` (create) — Isolated plain JUnit 5 tests (no Spring context) instantiating `repositories.legacy.PlayerJsonRepository` and `MatchJsonRepository` directly against `build/test-legacy-*.json`, covering CRUD, soft delete, and `.bak` corruption recovery with cleanup in `@BeforeEach`/`@AfterEach`.

---

## 2. Contracts & Domain Rules

- **Request DTOs (`@Valid`)**: `PlayerRequest`, `UpdatePlayerRequest`, `PlayerVerifyRequest`, `MatchRequest` remain unchanged.
- **Response DTOs (`snake_case`)**: `PlayerResponse` (`id`, `name`, `games_won`, `games_lost`, `total_points`, `active` — never `password_hash`) and `MatchResponse` (`id`, `date`, `player1_id`, `player2_id`, `points1`, `points2`, `active`) remain unchanged.
- **Error mapping**:
  - Domain/validation violations (`IllegalArgumentException`, `@Valid` failures) → `400 Bad Request`.
  - Missing or soft-deleted target resource (`NoSuchElementException` or empty `Optional`) → `404 Not Found`.
  - Password mismatch on `POST /api/players/{id}/verify` → `401 Unauthorized`.
- **Domain rules enforced before mutation**:
  - `Player`: `name` trimmed and normalized to lowercase (`Locale.ROOT`) on create & update; non-blank; unique case-insensitively among active players; soft-delete sets `active = false` only (preserves historical matches); stats default to `0`.
  - `Match`: distinct active players on create/update; valid calendar date `yyyy-MM-dd` (`ResolverStyle.STRICT`); `winner >= 7`, `winner - loser >= 2`, and if `winner > 7` then `winner - loser == 2`; soft-delete reverts stats on both participating players even if one or both are inactive.

---

## 3. Database Schema & Migrations (`V1__init_schema.sql`)

```sql
CREATE TABLE players (
    id INT NOT NULL AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    games_won INT NOT NULL DEFAULT 0,
    games_lost INT NOT NULL DEFAULT 0,
    total_points INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
);

CREATE INDEX idx_players_active_name ON players (active, name);

CREATE TABLE matches (
    id INT NOT NULL AUTO_INCREMENT,
    match_date DATE NOT NULL,
    player1_id INT NOT NULL,
    player2_id INT NOT NULL,
    points1 INT NOT NULL,
    points2 INT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT fk_matches_player1 FOREIGN KEY (player1_id) REFERENCES players (id),
    CONSTRAINT fk_matches_player2 FOREIGN KEY (player2_id) REFERENCES players (id)
);
```

- `compose.yaml` defines `mariadb:11`, `MARIADB_DATABASE=goldenpong`, `MARIADB_USER=goldenpong`, `MARIADB_PASSWORD=goldenpong_dev`, `MARIADB_ROOT_PASSWORD=goldenpong_root`, port `3306:3306`, volume `mariadb_data:/var/lib/mysql`, and healthcheck `healthcheck.sh --connect --innodb_initialized`.

---

## 4. Algorithms / Flow

### Atomic Match Create / Update / Delete (`MatchService`)
```text
@Transactional
saveMatch(match):
  validateDate(match.date)          // LocalDate.parse with uuuu-MM-dd STRICT
  validateActivePlayers(match)      // distinct, both active
  checkGameRules(match)             // 7+ points, margin >= 2 (exact 2 if > 7)
  saved = matchRepository.save(match)
  updateStats(saved, delta=+1, requireActive=true)
  return saved

@Transactional
updateMatch(match):
  if match.id == null -> throw IllegalArgumentException
  validateDate + validateActivePlayers + checkGameRules
  previous = matchRepository.findByIdAndActiveTrue(match.id) or throw NoSuchElementException
  updateStats(previous, delta=-1, requireActive=false)
  updated = matchRepository.save(match)
  updateStats(updated, delta=+1, requireActive=true)
  return updated

@Transactional
deleteMatch(id):
  match = matchRepository.findByIdAndActiveTrue(id) or throw NoSuchElementException
  updateStats(match, delta=-1, requireActive=false)
  match.active = false
  matchRepository.save(match)

updateStats(match, delta, requireActive):
  p1 = requireActive ? findActivePlayer(match.player1Id) : findAnyPlayer(match.player1Id)
  p2 = requireActive ? findActivePlayer(match.player2Id) : findAnyPlayer(match.player2Id)
  adjust totalPoints, gamesWon, gamesLost by delta
  playerService.updatePlayerStats(p1)
  playerService.updatePlayerStats(p2)
  // Any runtime/DB error rolls back both match and player updates
```

### Active-Only Lowercase Nickname Uniqueness (`PlayerService`)
```text
@Transactional
savePlayer(player):
  normalized = player.name.trim().toLowerCase(Locale.ROOT)
  if playerRepository.existsByNameIgnoreCaseAndActiveTrue(normalized) -> throw IllegalArgumentException
  player.name = normalized
  player.active = true
  return playerRepository.save(player)

@Transactional
updatePlayer(player):
  if player.id == null -> throw IllegalArgumentException
  existing = playerRepository.findByIdAndActiveTrue(player.id) or throw NoSuchElementException
  normalized = player.name.trim().toLowerCase(Locale.ROOT)
  if playerRepository.existsByNameIgnoreCaseAndActiveTrueAndIdNot(normalized, player.id) -> throw IllegalArgumentException
  existing.name = normalized
  existing.passwordHash = player.passwordHash
  return playerRepository.save(existing)
```

---

## 5. Technical Decisions

| Decision | Chosen Approach | Rejected Alternative | Rationale |
|---|---|---|---|
| In-memory test DB | H2 in `MODE=MariaDB` (`testRuntimeOnly 'com.h2database:h2'`) | SQLite | Hibernate 6+/7+ and Flyway MySQL/MariaDB SQL work cleanly with H2 MariaDB mode; SQLite lacks first-class Hibernate dialect/Flyway MariaDB compatibility and `AUTO_INCREMENT` semantics. |
| Schema management | Flyway (`V1__init_schema.sql`) + `ddl-auto=validate` | `ddl-auto=update` | Versioned, repeatable SQL migrations with fail-fast validation on startup (`FR-2`, `FR-3`). |
| Dormant JSON fallback | Move `*JsonRepository` to `repositories/legacy/` and remove `@Repository` | Keep `@Repository` or add runtime profile toggle | Matches spec (`FR-1`, `FR-17`, Out of Scope): zero runtime wiring, never touches `players.json`/`matches.json`, still directly unit-testable. |
| Active-only nickname uniqueness | `idx_players_active_name` index + service-layer `existsByNameIgnoreCaseAndActiveTrue*` inside `@Transactional` | `UNIQUE(name)` or `UNIQUE(name, active)` or MariaDB-only generated column | `UNIQUE(name)` blocks reusing inactive nicknames; `UNIQUE(name, active)` breaks on a second soft-delete of the same nickname; service check + index works identically on MariaDB 11 and H2. |
| `Match.date` SQL mapping | `DATE` column (`match_date`) + JPA `AttributeConverter<String, LocalDate>` | `VARCHAR(10)` column or changing Java field to `LocalDate` | Enforces real SQL `DATE` in MariaDB while keeping `Match.date` as `String` (`yyyy-MM-dd`) for zero impact on Gson legacy tests and REST DTOs. |
| `Match` foreign keys | `player1_id`/`player2_id` `INT` columns with SQL `FOREIGN KEY` constraints; entity keeps `Integer` IDs | `@ManyToOne Player` associations | Keeps DB referential integrity (`FR-15`) while avoiding lazy-loading pitfalls and preserving Gson serialization compatibility on `Match`. |
| Docker Compose auto-wiring | Omit `spring.datasource.url` from main `application.properties` | Hardcode `jdbc:mariadb://localhost:3306/goldenpong` | Spring Boot Docker Compose auto-discovers `compose.yaml` only when `spring.datasource.url` is not hardcoded; production can still override via `SPRING_DATASOURCE_URL`. |

---

## 6. Test Strategy

1. **Automated TDD Suite (`./gradlew test`, no Docker required)**:
   - Runs against H2 in `MODE=MariaDB` with Flyway `V1__init_schema.sql` and `ddl-auto=validate`.
   - `GoldenpongApplicationTests`: verifies context load + Flyway + Hibernate schema validation.
   - `PlayerTests` (service + MockMvc): CRUD, trim on create/update, case-insensitive duplicate rejection (`400`), soft delete + multiple nickname reuse, optional password on update, `/verify` (`200`/`401`/`404`), `password_hash` never exposed.
   - `MatchTests` (service + MockMvc): scoring rules, distinct/active player validation, strict calendar date rejection (`2026-02-30` → `400`), stats sync on create/update/delete, deleting a match after a player is soft-deleted (`204` + stats reverted), and `@Transactional` rollback verification when persistence fails mid-operation.
   - `StandingsTests` (service + MockMvc): CSV ordering, ties, top-N cutoff, escaping, empty standings, and `/api/standings/{points,wins}` downloads.
   - `LegacyJsonRepositoryTests` (plain JUnit 5): isolated `build/test-legacy-*.json` CRUD, soft delete, and `.bak` corruption recovery.
   - Note: All MockMvc test classes keep the `@TestConfiguration` `SecurityFilterChain` (`permitAll` + CSRF disabled) because `spring-boot-starter-security-test` is on the test classpath.
2. **Final E2E Verification (live Docker MariaDB + `chrome-devtools` MCP)**:
   - Start `compose.yaml` (`mariadb:11`) and `./gradlew bootRun` against live MariaDB.
   - Verify Flyway creates `players`, `matches`, and `flyway_schema_history` automatically on an empty DB.
   - Exercise player creation, match recording, standings CSV download, soft delete, and restart persistence via `chrome-devtools` MCP (`:8080` API and `:5173` frontend if running), confirming zero console/network errors and `git status` clean of `players.json`/`matches.json`/`*.bak`.

---

## 7. Traceability Matrix

| Requirement | Plan Coverage |
|---|---|
| FR-1 | `PlayerService`/`MatchService` wired exclusively to JPA repositories; legacy JSON classes moved to `repositories/legacy/` without `@Repository`. |
| FR-2 | `V1__init_schema.sql` + `spring.flyway.enabled=true` + `ddl-auto=validate`; no JSON importer. |
| FR-3 | Flyway + Hibernate `ddl-auto=validate` fail startup on unreachable DB or migration mismatch; no JSON fallback bean. |
| FR-4 | `compose.yaml` (`mariadb:11`, `goldenpong` DB/user, `3306:3306`, `mariadb_data` volume, `healthcheck.sh`). |
| FR-5 | `Player` entity + `PlayerService.savePlayer` (trim + lowercase, `active=true`, zeroed stats, `IDENTITY` ID) + `PlayerResponse` (no `password_hash`). |
| FR-6 | `PlayerService` `existsByNameIgnoreCaseAndActiveTrue*` on trimmed lowercase nickname → `IllegalArgumentException` → `400 Bad Request`. |
| FR-7 | `PlayerService.deletePlayer` sets `active=false` only; `findByActiveTrue` excludes inactive; historical matches untouched; nickname reusable repeatedly. |
| FR-8 | `PlayerController.update` + `PlayerService.updatePlayer` preserve ID/stats, trim + lowercase name, keep password if null/blank. |
| FR-9 | `PlayerController.verifyPassword` + `PlayerService.getPlayer` (`findByIdAndActiveTrue`) → `200`/`401`/`404`. |
| FR-10 | `MatchService.saveMatch` (`@Transactional`) validates active distinct players + rules, saves match and updates both players' stats atomically. |
| FR-11 | `MatchService.validateMatch` enforces scoring rules, distinct active players, and strict `uuuu-MM-dd` calendar date → `400 Bad Request`. |
| FR-12 | `MatchService.updateMatch` (`@Transactional`) validates first, reverts previous stats, saves updated match, applies new stats (`200`/`404`). |
| FR-13 | `MatchService.deleteMatch` (`@Transactional`) reverts stats via `getPlayerIncludingInactive` + `updatePlayerStats` and sets `active=false` (`204`/`404`). |
| FR-14 | `@Transactional` on `MatchService.saveMatch`/`updateMatch`/`deleteMatch` rolls back both match and player changes on error; covered in `MatchTests`. |
| FR-15 | `V1__init_schema.sql` foreign keys `fk_matches_player1` and `fk_matches_player2` referencing `players(id)`. |
| FR-16 | `StandingsService` reads active players from `PlayerService` (backed by MariaDB); covered in `StandingsTests`. |
| FR-17 | `repositories/legacy/{Player,Match}JsonRepository` kept dormant without `@Repository`; covered in `LegacyJsonRepositoryTests` on `build/test-legacy-*.json`. |
