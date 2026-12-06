<p align="center">
  <img src="./docs/golden-pong-logo.png" alt="Golden Pong Logo" width="460" />
</p>

<h3 align="center">REST API for the Golden Pong arcade table tennis game</h3>

<p align="center">
  Spring Boot backend for <strong>Golden Pong</strong> — manages players, 1v1 match history, statistics, and CSV leaderboards.<br />
  Looking for the web client? Check out <a href="https://github.com/pdiiazz/goldenpong-frontend"><strong>goldenpong-frontend</strong></a>.
</p>

---

## Features

- **Player Management** — Register players with unique nicknames, verify credentials, update profiles, and soft-delete accounts (`active` flag).
- **Match Recording & Live Stats** — Record 1v1 match results (`11` points, win by `2`) and automatically update player wins, losses, and total points.
- **CSV Standings Export** — Generate downloadable UTF-8 CSV rankings sorted by **total points** or **games won** using Apache Commons CSV.
- **Zero-Config Local CORS** — Pre-configured to accept requests from the Vite frontend (`http://localhost:5173` and `http://127.0.0.1:5173`).

## Tech Stack

- **Language:** Java 25
- **Framework:** [Spring Boot 4](https://spring.io/projects/spring-boot) (Spring Web MVC, Validation, Spring Data JPA, Flyway)
- **Data & Serialization:** [Gson](https://github.com/google/gson) (`players.json`, `matches.json`), [Apache Commons CSV](https://commons.apache.org/proper/commons-csv/), MariaDB (via Docker Compose)
- **Build Tool:** Gradle (Wrapper included)
- **Testing:** JUnit 5 & Spring Boot Test

## Prerequisites

- **Java JDK 25** (enforced via Gradle Java Toolchain)
- **Docker** (running locally — `spring-boot-docker-compose` automatically starts the MariaDB container from `compose.yaml` during development)

> **Note:** You do **not** need to install Gradle globally; use the included `./gradlew` wrapper (`gradlew.bat` on Windows).

## Getting Started

1. **Clone the repository:**

   ```bash
   git clone https://github.com/pdiiazz/goldenpong-backend.git
   cd goldenpong-backend
   ```

2. **Make sure Docker is running**, then start the server:

   ```bash
   # Linux / macOS
   ./gradlew bootRun

   # Windows
   .\gradlew.bat bootRun
   ```

   The API will start at **`http://localhost:8080`**.

## Useful Commands

| Command | Description |
| :--- | :--- |
| `./gradlew bootRun` | Start the Spring Boot server in development mode (`:8080`) |
| `./gradlew test` | Run the JUnit test suite (uses isolated JSON test files, no Docker needed) |
| `./gradlew build` | Compile, run tests, and package the executable JAR in `build/libs/` |

## API Endpoints

Base URL: `http://localhost:8080/api`

### Players (`/api/players`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/players` | List all active players |
| `GET` | `/api/players/{id}` | Get a player by ID |
| `POST` | `/api/players` | Create a new player (`name`, `password`) |
| `PUT` | `/api/players/{id}` | Update player name/password |
| `DELETE` | `/api/players/{id}` | Soft-delete a player |
| `POST` | `/api/players/{id}/verify` | Verify a player's password |

### Matches (`/api/matches`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/matches` | List all active matches |
| `GET` | `/api/matches/{id}` | Get a match by ID |
| `POST` | `/api/matches` | Record a finished match & update player stats |
| `PUT` | `/api/matches/{id}` | Update an existing match |
| `DELETE` | `/api/matches/{id}` | Soft-delete a match |

### Standings (`/api/standings`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/standings/points` | Download top standings by total points (`standings-points.csv`) |
| `GET` | `/api/standings/wins` | Download top standings by games won (`standings-wins.csv`) |

## Configuration

Optional settings in `src/main/resources/application.properties`:

| Property | Default | Description |
| :--- | :--- | :--- |
| `goldenpong.standings-limit` | `20` | Maximum number of players included in each CSV leaderboard |
| `goldenpong.players-file` | `players.json` | File path for player JSON storage |
| `goldenpong.matches-file` | `matches.json` | File path for match JSON storage |
