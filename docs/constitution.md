# Project Constitution (goldenpong-api)

Non-negotiable principles for spec-driven development:

1. **Strict layered separation**: Follow `Controller → Service → Repository` with constructor injection; controllers only handle HTTP concerns and never access repositories or contain business rules.
2. **Clean, safe contracts**: Use `@Valid` DTOs (`http/requests`) for input and response DTOs (`http/responses`) for output; never expose `password_hash` or break `snake_case` API/JSON fields.
3. **Validate before mutating**: Enforce all domain rules before writing data (`IllegalArgumentException` → `400`, `NoSuchElementException` → `404`), and always use soft deletes (`active = false`).
4. **Mandatory, isolated tests**: Follow TDD (service + MockMvc) using an isolated in-memory relational database for primary tests and temporary files (`build/test-*.json`, never `players.json`/`matches.json`) for legacy fallback tests; keep `./gradlew test` green without requiring Docker, and run E2E verification for completed features.
5. **Simple, maintainable code**: Keep methods short and single-purpose with clear `camelCase` Java names; avoid over-engineering and never add `build.gradle` dependencies without approval.
6. **English everywhere**: Write all code, identifiers, comments, logs, error messages, and tests strictly in English.
