# Spec 001 — MariaDB Relational Persistence
Status: implemented

## Context & Goal
Golden Pong currently stores players and matches in local JSON files, which prevents transactional consistency between match records and player statistics and limits reliability as the application grows. This feature replaces the active runtime persistence with a containerized relational database managed through versioned schema migrations, ensuring atomic match and statistics updates while preserving 100% REST API compatibility and keeping the legacy JSON storage dormant in the codebase as an unused safety net.

## Users / Actors
- **API Consumer / Frontend**: Interacts with players, matches, and standings endpoints without any breaking contract changes.
- **Developer / Operator**: Runs the local containerized database, starts the API with automatic schema migrations, and executes the automated test suite without requiring external containers.

## User Stories
- US-1: As a developer, I want a reproducible containerized database environment with persistent storage and a readiness check so that I can run the API locally with minimal setup.
- US-2: As an operator, I want database schema creation and evolution to run automatically through versioned migrations on startup so that the schema is always consistent and starts clean without manual SQL steps.
- US-3: As an API consumer, I want all player, match, and standings operations to persist in the relational database with the exact same REST contract so that the frontend works without modification.
- US-4: As an API consumer, I want match creation, updates, and deletions to update player statistics atomically so that partial failures never leave player totals out of sync with recorded matches.
- US-5: As a developer, I want the legacy JSON file persistence kept dormant and tested in isolation so that it remains available as a reference/fallback without interfering with active runtime persistence.
- US-6: As a developer, I want the automated test suite to run against an isolated in-memory relational database without requiring Docker so that tests stay fast and portable.

## Definitions
- **Active record**: A player or match whose `active` flag is `true` (or not `false`). Inactive (`active = false`) records are soft-deleted and hidden from standard queries.
- **Atomic statistics update**: Saving, updating, or soft-deleting a match and adjusting both participating players' `games_won`, `games_lost`, and `total_points` succeed or fail together as a single unit of work.
- **Dormant legacy persistence**: The existing JSON file-based persistence retained in the codebase as unused code, never invoked during runtime API handling.

## Functional Requirements (EARS)

### Runtime Persistence & Startup
- FR-1: THE SYSTEM SHALL use the relational database as the sole active persistence store for all player, match, and standings operations at runtime, and SHALL NOT read or write runtime JSON data files.
- FR-2: WHEN the application starts, THE SYSTEM SHALL automatically apply pending versioned schema migrations before accepting HTTP requests, starting from an empty database without importing legacy JSON data.
- FR-3: IF the database is unreachable or a schema migration fails at startup, THEN THE SYSTEM SHALL fail fast with a clear startup error and SHALL NOT fall back to JSON file persistence.
- FR-4: THE SYSTEM SHALL provide a local containerized database definition with a pinned database version, dedicated application database and credentials, a fixed exposed database port, persistent volume storage across restarts, and a healthcheck.

### Players
- FR-5: WHEN a valid player is created, THE SYSTEM SHALL trim leading and trailing whitespace from the nickname, normalize it to lowercase, and persist the player with `active = true`, zeroed statistics (`games_won = 0`, `games_lost = 0`, `total_points = 0`), and a generated unique ID, returning HTTP `201 Created` without exposing `password_hash`.
- FR-6: IF a player creation or update requests a nickname whose trimmed lowercase value is already used by another active player, THEN THE SYSTEM SHALL reject the request with HTTP `400 Bad Request` and leave stored data unchanged.
- FR-7: WHEN a player is soft-deleted, THE SYSTEM SHALL mark only that player as `active = false`, return HTTP `204 No Content`, exclude the player from active player listings and lookups (`404 Not Found`), preserve all historical match records intact, and allow future active players to reuse that nickname (including across multiple soft deletions of the same nickname).
- FR-8: WHEN an active player is updated, THE SYSTEM SHALL preserve the player's ID and accumulated statistics, trim and normalize the updated nickname to lowercase, keep the existing password when the provided password is null or blank, and return HTTP `200 OK`.
- FR-9: WHEN password verification is requested for an active player, THE SYSTEM SHALL return HTTP `200 OK` on match, HTTP `401 Unauthorized` on mismatch, and HTTP `404 Not Found` if the player does not exist or is inactive.

### Matches & Atomic Statistics
- FR-10: WHEN a valid match is created between two distinct active players, THE SYSTEM SHALL persist the match with `active = true` and update both players' `games_won`, `games_lost`, and `total_points` atomically in a single transaction, returning HTTP `201 Created`.
- FR-11: IF a match creation or update violates scoring rules (winning score `< 7`, margin `< 2`, or winning score `> 7` with margin `!= 2`), references the same player twice, references a non-existent or inactive player, supplies a date that is not a real calendar date in `yyyy-MM-dd` format (e.g., `2026-02-30`), or fails input validation, THEN THE SYSTEM SHALL return HTTP `400 Bad Request` without modifying match or player records.
- FR-12: WHEN an active match is updated, THE SYSTEM SHALL validate the new match data before mutating state, revert the previous match's statistics impact, persist the updated match, and apply the new statistics impact atomically, returning HTTP `200 OK` (or `404 Not Found` if the match does not exist or is inactive).
- FR-13: WHEN an active match is soft-deleted, THE SYSTEM SHALL revert its statistics impact on both participating players (even if one or both players were previously soft-deleted) and mark the match as `active = false` atomically, returning HTTP `204 No Content` (or `404 Not Found` if the match does not exist or is inactive).
- FR-14: IF any database error occurs during a match create, update, or delete transaction, THEN THE SYSTEM SHALL roll back both the match mutation and all player statistics changes.
- FR-15: THE SYSTEM SHALL enforce referential integrity between matches and players in the relational schema so every match references valid player records.

### Standings & Legacy Fallback
- FR-16: WHEN CSV standings are requested by points or wins, THE SYSTEM SHALL compute rankings from active players in the relational database using competition ranking on ties, configurable top-N cutoff, UTF-8 without BOM, and `\r\n` line endings.
- FR-17: THE SYSTEM SHALL retain the legacy JSON file persistence as dormant, unused code and keep isolated automated tests verifying its CRUD and corrupted-file `.bak` recovery behavior against temporary test files.

## Non-Functional Requirements
- **API Compatibility**: All existing REST endpoints, HTTP status codes (`200`, `201`, `204`, `400`, `401`, `404`), and `snake_case` JSON wire fields (`player1_id`, `player2_id`, `games_won`, `games_lost`, `total_points`) MUST remain unchanged; `password_hash` MUST never appear in API responses.
- **Test Isolation & Portability**: The automated test suite MUST execute via the standard test command without requiring Docker or touching runtime JSON files, running primary API/service/standings tests against an isolated in-memory relational database and legacy fallback tests against isolated temporary files.
- **Startup Reliability**: Database schema migrations MUST be idempotent across restarts on an already-initialized database.

## Edge Cases
- **Reusing soft-deleted nicknames multiple times**: Creating `"alice"`, soft-deleting `"alice"`, creating `"alice"` again, and soft-deleting `"alice"` a second time must all succeed without violating database uniqueness constraints.
- **Zero players / zero matches**: Listing players or matches returns `200 OK` with `[]`; CSV standings return only the header row.
- **Updating a player with their own current nickname**: Must succeed (`200 OK`) and not trigger a duplicate-nickname error.
- **Database restart with existing data**: Stopping and restarting the database container preserves all persisted players, matches, and migration history.
- **Soft-deleted player referenced by an existing match**: Historical match remains queryable in `GET /api/matches` and `GET /api/matches/{id}`, while creating a new match or updating a match to use that inactive player returns `400 Bad Request`.
- **Invalid calendar date matching `yyyy-MM-dd`**: e.g., `2026-02-30` is rejected with `400 Bad Request`.
- **Deleting a match whose participant was previously soft-deleted**: `DELETE /api/matches/{id}` succeeds with `204 No Content`, reverts statistics for both participating players, and marks the match `active = false`.
- **Case-insensitive active nicknames stored in lowercase**: Creating or updating a player with `"  Pablo  "` stores and returns `"pablo"`; creating or updating another active player with `"PABLO"` is rejected with `400 Bad Request`.

## Out of Scope
- Runtime configuration switcher or profile to toggle between relational database and JSON persistence.
- Automatic migration or import of existing records from `players.json` and `matches.json`.
- Enabling Spring Security, authentication tokens, or password hashing (passwords remain plain text in `password_hash` for this iteration).
- Adding explicit low-level JDBC queries alongside standard ORM/repository persistence.
- Changing existing standings endpoint URLs or frontend code.

## Completion Criteria
- Every `FR-1` through `FR-17` is covered by passing automated tests (service + HTTP endpoint tests on the isolated in-memory relational database, plus isolated legacy JSON fallback tests).
- The full automated test suite passes without Docker and leaves runtime data files untouched.
- End-to-end verification against the live containerized database confirms automatic schema migration on startup, full player/match/standings flows, data persistence across restarts, and zero console/network errors.

## Open Questions
None. All clarifications resolved and approved.
