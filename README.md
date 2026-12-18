<p align="center">
  <img src="./docs/golden-pong-logo.png" alt="Golden Pong Logo" width="420" />
</p>

<h3 align="center">Golden Pong API</h3>

<p align="center">
  Spring Boot REST API for the <strong>Golden Pong</strong> 1v1 arcade table tennis app.<br />
  Web client: <a href="https://github.com/pdiiazz/goldenpong-frontend"><strong>goldenpong-frontend</strong></a>
</p>

---

## Features

- **Players** — Registration, profile updates, credential verification, and soft deletion.
- **Matches & Stats** — 1v1 match recording with automatic player statistics updates.
- **Standings** — Downloadable CSV leaderboards ranked by points or wins.

## Quick Start

Requires a compatible JDK (configured via the Gradle toolchain in `build.gradle`) and Docker when running with local database services.

```bash
# Start the API on http://localhost:8080
./gradlew bootRun

# Run the test suite
./gradlew test

# Build the JAR
./gradlew build
```

> On Windows, use `.\gradlew.bat` instead of `./gradlew`.

## API Resources

Base path: `/api`

- `/api/players` — Player management and password verification.
- `/api/matches` — Match recording and history.
- `/api/standings` — CSV leaderboard exports.
