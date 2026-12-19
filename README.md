# Adaptive Coding Coach

An adaptive coding interview coach that syncs Java LeetCode solutions from GitHub, classifies Data Structures & Algorithms (DSA) patterns, schedules spaced-repetition drills via SM-2, and generates time/space complexity and edge-case critiques through an LLM evaluation service.

[![Java 21](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot 3.4.1](https://img.shields.io/badge/Spring%20Boot-3.4.1-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Python 3.12](https://img.shields.io/badge/Python-3.12-3776AB?logo=python&logoColor=white)](https://www.python.org/)
[![FastAPI](https://img.shields.io/badge/FastAPI-%E2%89%A50.115-009688?logo=fastapi&logoColor=white)](https://fastapi.tiangolo.com/)
[![TypeScript 5.6](https://img.shields.io/badge/TypeScript-5.6-3178C6?logo=typescript&logoColor=white)](https://www.typescriptlang.org/)
[![React 18.3](https://img.shields.io/badge/React-18.3-61DAFB?logo=react&logoColor=black)](https://react.dev/)
[![MySQL 8.4](https://img.shields.io/badge/MySQL-8.4-4479A1?logo=mysql&logoColor=white)](https://www.mysql.com/)
[![CI](https://github.com/priyanselvaraj/adaptive-coding-coach/actions/workflows/ci.yml/badge.svg)](https://github.com/priyanselvaraj/adaptive-coding-coach/actions/workflows/ci.yml)

**Repository:** https://github.com/priyanselvaraj/adaptive-coding-coach  
**Author:** Priyan Selvaraj ([github.com/priyanselvaraj](https://github.com/priyanselvaraj))

---

## Table of Contents

- [Project Overview](#project-overview)
- [Problem Statement](#problem-statement)
- [Key Features](#key-features)
- [System Architecture](#system-architecture)
- [Technology Stack](#technology-stack)
- [Project Directory Structure](#project-directory-structure)
- [Getting Started](#getting-started)
- [Environment Variables](#environment-variables)
- [Application Workflow](#application-workflow)
- [API Documentation](#api-documentation)
- [AI and Adaptive Learning](#ai-and-adaptive-learning)
- [Database Design](#database-design)
- [Screenshots and Demo](#screenshots-and-demo)
- [Testing](#testing)
- [Security](#security)
- [Deployment](#deployment)
- [Limitations](#limitations)
- [Future Enhancements](#future-enhancements)
- [Contributing](#contributing)
- [License](#license)
- [Author](#author)

---

## Project Overview

**Adaptive Coding Coach** turns a developer's existing Java solutions repository (such as [`priyanselvaraj/LeetCode-Solutions`](https://github.com/priyanselvaraj/LeetCode-Solutions)) into a structured, spaced-repetition interview preparation system.

Instead of manually maintaining spreadsheets of solved problems, the application imports `.java` files directly from GitHub, categorizes each solution into a DSA pattern, identifies weak topic areas, schedules upcoming reviews with an SM-2 spaced-repetition algorithm, and critiques solutions for time/space complexity and missed edge cases.

### Intended Audience

- **Software Engineering Candidates** preparing for technical interviews who already store Java solutions on GitHub.
- **Self-Taught & Bootcamp Developers** looking to prevent forgetting previously solved DSA patterns over multi-week prep cycles.

### What Makes It Adaptive (Implemented Behavior)

1. **SM-2 Spaced-Repetition Scheduling**: Each solution stores `easeFactor`, `intervalDays`, `repetitions`, `masteryScore`, and `nextReviewAt`. Self-rated drill outcomes (`AGAIN`, `HARD`, `GOOD`, `EASY`) dynamically adjust review intervals and mastery scores.
2. **Weakest-First Pattern Prioritization**: `GET /api/v1/patterns/mastery` groups solutions by DSA pattern, calculates average mastery and due counts, labels topics (`WEAK_FOCUS`, `DEVELOPING`, `STRONG`), and sorts patterns weakest-first.
3. **Due-Queue Ordering**: `GET /api/v1/drills/due` orders overdue drills by lowest `masteryScore` first, then oldest `nextReviewAt`.

---

## Problem Statement

Interview preparation commonly fails due to four structural issues:

| Challenge | How Adaptive Coding Coach Addresses It Today | Current Boundary |
|---|---|---|
| **One-size-fits-all problem lists** | Imports the candidate's own solved Java solutions and groups them into 10 DSA patterns | Currently tailored to Java `.java` files |
| **Difficulty identifying knowledge gaps** | Aggregates average mastery per pattern (`WEAK_FOCUS` when `< 55%`) and surfaces weakest topics first | Pattern classification uses deterministic keyword/regex heuristics |
| **Lack of personalized practice cadence** | Uses SM-2 (`SpacedRepetitionService`) to schedule harder/forgotten problems sooner (`1d`) and mastered ones further out | Does not dynamically generate new coding problems from scratch beyond follow-up suggestions |
| **Difficulty tracking improvement over time** | Persists mastery scores, review intervals, and `review_logs` history in MySQL | Time-series charts of historical review logs are not yet plotted in the UI |

---

## Key Features

### Implemented Features

- **Coding Practice & Repository Ingestion**
  - Syncs up to 60 `.java` files (default `25`) from any public GitHub repository via the GitHub Git Trees API and raw blob URLs (`POST /api/v1/repos/sync`).
  - Supports manual Java solution submission (`POST /api/v1/solutions`) and includes a one-click sample Sliding Window problem in the UI.
  - Derives human-readable problem titles from LeetCode-style filenames (e.g., `0322-coin-change.java` -> `Coin Change`).
- **Adaptive Learning (SM-2 Spaced Repetition)**
  - Classifies Java solutions into 10 DSA categories via [`PatternClassifier`](./api/src/main/java/com/adaptivecoach/api/service/PatternClassifier.java).
  - Schedules drills via [`SpacedRepetitionService`](./api/src/main/java/com/adaptivecoach/api/service/SpacedRepetitionService.java) with ratings `AGAIN`, `HARD`, `GOOD`, and `EASY`.
  - Records every review transition (`previous_interval_days` -> `new_interval_days`) in `review_logs`.
- **AI-Powered Complexity & Edge-Case Critique**
  - Orchestrates [`llm/`](./llm) (`POST /api/v1/critique`) from the Spring Boot backend (`POST /api/v1/solutions/{solutionId}/critique`) and caches critiques in MySQL (`solution_critiques`).
  - Evaluates Time Complexity, Space Complexity, Code Quality Score (`1–100`), missed edge cases, improvement notes, and a recommended follow-up drill problem.
  - Supports Google Gemini, OpenAI-compatible endpoints, and local Ollama, with an automatic deterministic Java heuristic fallback when no external LLM key is configured.
- **Performance Tracking & Dashboard (`web/`)**
  - Displays KPI cards for Tracked Solutions, Drills Due Now, and Weak / Priority Topics.
  - Renders clickable DSA Pattern Mastery cards (weakest-first) with progress bars and status badges (`WEAK_FOCUS`, `DEVELOPING`, `STRONG`).
  - Provides searchable problem filtering, inline Java source code inspection, SM-2 rating buttons, and a critique panel.

### Not Implemented / Planned Features

- **User Management & Authentication**: Not implemented (single-workspace mode; no login, JWT, or multi-tenant user accounts).
- **Live Code Compilation / Execution Sandbox**: Not implemented (Java code is analyzed statically/via LLM rather than compiled or executed against test cases).

---

## System Architecture

The application follows a three-service architecture backed by MySQL:

- **Frontend (`web/`, `:5175`)**: TypeScript + React SPA served by Vite, proxying `/api/*` requests to `:8082`.
- **Backend API (`api/`, `:8082`)**: Spring Boot `3.4.1` service handling GitHub repository sync, DSA pattern classification, SM-2 scheduling, MySQL persistence, and REST calls to the LLM evaluator.
- **LLM Evaluator (`llm/`, `:8001`)**: Python FastAPI microservice exposing `/health` and `/api/v1/critique`, delegating to Gemini/OpenAI/Ollama when configured or falling back to deterministic Java static heuristics.
- **Database (`db/`, `:3306`)**: MySQL `8.4` managed by Flyway (`V1__init_coach_schema.sql`).
- **Authentication**: None implemented.

### Architecture Diagram

```mermaid
flowchart LR
    User["Developer"] --> Web["TypeScript React UI (:5175)"]
    Web -->|"/api/v1/* (Vite proxy)"| Api["Spring Boot API (:8082)"]
    Api -->|"Git Trees API & raw blobs"| GitHub["GitHub Public Repository"]
    Api -->|"POST /api/v1/critique"| Llm["FastAPI LLM Evaluator (:8001)"]
    Llm -->|"Optional HTTPS"| Providers["Gemini / OpenAI / Ollama"]
    Llm -->|"No key / error"| Fallback["Java Heuristic Fallback"]
    Api -->|"Spring Data JPA + Flyway"| Db[("MySQL 8.4 (adaptive_coach)")]
```

### User Workflow Diagram

```mermaid
sequenceDiagram
    participant U as Developer
    participant UI as React UI (:5175)
    participant API as CoachController (:8082)
    participant GH as GitHub API
    participant LLM as FastAPI Evaluator (:8001)
    participant DB as MySQL

    U->>UI: Click "Sync GitHub Repo" (LeetCode-Solutions)
    UI->>API: POST /api/v1/repos/sync
    API->>GH: Fetch recursive tree & raw .java files
    GH-->>API: Java source files
    API->>API: PatternClassifier.inferPattern() & deriveProblemTitle()
    API->>DB: Upsert into solutions
    DB-->>UI: Tracked solutions & weakest-first pattern mastery

    U->>UI: Select solution & click "GOOD" drill rating
    UI->>API: POST /api/v1/solutions/{id}/review
    API->>DB: Update SM-2 interval, mastery & insert review_logs

    U->>UI: Click "Run Critique"
    UI->>API: POST /api/v1/solutions/{id}/critique
    API->>LLM: POST /api/v1/critique
    LLM-->>API: Complexity, quality score, edge cases, follow-up
    API->>DB: Save solution_critiques
    API-->>UI: CritiqueResponse
```

---

## Technology Stack

| Category | Verified Technologies |
|---|---|
| **Frontend** | React `18.3.1`, `react-dom` `18.3.1`, TypeScript `5.6.3`, Vite `6.0.5`, `lucide-react` `0.468.0` |
| **Backend** | Spring Boot `3.4.1` (`spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`), Flyway (`flyway-core`, `flyway-mysql`), Spring `RestClient` |
| **Programming Languages** | Java 21, Python 3.12, TypeScript `5.6`, SQL |
| **Database** | MySQL `8.4` (`mysql-connector-j`), H2 (`com.h2database:h2` test scope) |
| **AI / ML Technologies** | FastAPI `>=0.115.0`, Pydantic `>=2.9.0`, `httpx` `>=0.27.0`, Uvicorn `>=0.32.0`; optional REST integrations for Google Gemini, OpenAI-compatible APIs, and Ollama |
| **Authentication** | Not implemented |
| **APIs** | Internal REST/JSON (`/api/v1/*`), GitHub REST Trees API + `raw.githubusercontent.com` |
| **Development Tools** | Apache Maven `3.9+`, npm, Python `venv`, ESLint/TypeScript strict compiler (`tsc -b`) |
| **Testing** | JUnit 5, Spring Boot Test (`@SpringBootTest`, `MockMvc`), `pytest` `>=8.3.0`, FastAPI `TestClient` |
| **Deployment** | Docker Compose (`mysql:8.4`, `python:3.12-slim`, `maven:3.9-eclipse-temurin-21`), GitHub Actions ([`.github/workflows/ci.yml`](./.github/workflows/ci.yml)) |

---

## Project Directory Structure

```text
adaptive-coding-coach/
├── .github/
│   └── workflows/
│       └── ci.yml                                    # CI for API (mvn test), LLM (pytest), Web (npm run build)
├── .gitignore
├── README.md
├── docker-compose.yml                                # MySQL 8.4 + FastAPI LLM + Spring Boot API
├── db/
│   └── migrations/
│       └── V1__init_coach_schema.sql                 # Flyway schema: solutions, solution_critiques, review_logs
├── api/
│   ├── pom.xml                                       # Spring Boot 3.4.1 / Java 21 Maven project
│   └── src/
│       ├── main/
│       │   ├── java/com/adaptivecoach/api/
│       │   │   ├── CoachApplication.java
│       │   │   ├── config/WebConfig.java             # CORS rules for :5175
│       │   │   ├── controller/CoachController.java   # REST endpoints under /api/v1
│       │   │   ├── dto/CoachDtos.java                # Request/response Java records
│       │   │   ├── model/
│       │   │   │   ├── ReviewLogEntity.java
│       │   │   │   ├── ReviewRating.java             # AGAIN, HARD, GOOD, EASY
│       │   │   │   ├── SolutionCritiqueEntity.java
│       │   │   │   └── SolutionEntity.java
│       │   │   ├── repository/
│       │   │   │   ├── ReviewLogRepository.java
│       │   │   │   ├── SolutionCritiqueRepository.java
│       │   │   │   └── SolutionRepository.java
│       │   │   └── service/
│       │   │       ├── CoachService.java             # GitHub sync, review logging, LLM orchestration
│       │   │       ├── PatternClassifier.java        # Heuristic DSA pattern & title derivation
│       │   │       └── SpacedRepetitionService.java  # SM-2 interval & ease factor updates
│       │   └── resources/application.yml           # Port :8082, MySQL, Flyway, LLM URL (:8001)
│       └── test/
│           ├── java/com/adaptivecoach/api/
│           │   ├── controller/CoachControllerIntegrationTest.java
│           │   └── service/SpacedRepetitionServiceTest.java
│           └── resources/application-test.yml        # H2 in-memory MySQL-mode configuration
├── llm/
│   ├── requirements.txt                              # fastapi, uvicorn, pydantic, httpx, pytest
│   ├── app/
│   │   ├── __init__.py
│   │   ├── evaluator.py                              # Gemini / OpenAI / Ollama + heuristic evaluator
│   │   ├── main.py                                   # FastAPI routes (/health, /api/v1/critique)
│   │   └── models.py                                 # Pydantic request/response schemas
│   └── tests/
│       └── test_evaluator.py                         # FastAPI TestClient unit tests
└── web/
    ├── index.html
    ├── package.json                                  # React 18, Vite 6, TypeScript 5.6
    ├── package-lock.json
    ├── tsconfig.json                                 # Strict TypeScript settings
    ├── vite.config.ts                                # Dev server on :5175 with /api proxy to :8082
    └── src/
        ├── App.tsx                                   # Dashboard, mastery cards, drill & critique UI
        ├── api.ts                                    # Typed fetch client
        ├── main.tsx
        ├── styles.css
        ├── types.ts
        └── vite-env.d.ts
```

---

## Getting Started

### 1. Prerequisites

- **Java 21 (JDK)** and **Apache Maven 3.9+**
- **Python 3.12** (or 3.10+) with `venv` and `pip`
- **Node.js 20+** and **npm**
- **MySQL 8+** (or **Docker Desktop** to run via `docker compose`)

### 2. Clone the Repository

```bash
git clone https://github.com/priyanselvaraj/adaptive-coding-coach.git
cd adaptive-coding-coach
```

### 3. Database Configuration

Create the MySQL schema and user once (Flyway applies [`V1__init_coach_schema.sql`](./db/migrations/V1__init_coach_schema.sql) automatically on API startup):

```sql
CREATE DATABASE IF NOT EXISTS adaptive_coach;
CREATE USER IF NOT EXISTS 'adaptive_coach'@'localhost' IDENTIFIED BY 'adaptive_coach';
GRANT ALL PRIVILEGES ON adaptive_coach.* TO 'adaptive_coach'@'localhost';
FLUSH PRIVILEGES;
```

*(Alternatively, run `docker compose up -d` to start MySQL, the LLM evaluator, and the Spring Boot API together.)*

### 4. LLM Evaluator Startup (`:8001`)

```bash
cd llm
python -m venv .venv
# Windows PowerShell: .\.venv\Scripts\Activate.ps1
# macOS / Linux: source .venv/bin/activate
pip install -r requirements.txt
uvicorn app.main:app --host 127.0.0.1 --port 8001
```

### 5. Backend API Startup (`:8082`)

```bash
cd api
mvn spring-boot:run
```

### 6. Frontend Startup (`:5175`)

```bash
cd web
npm install
npm run build
npm run dev
```

### 7. Application Access

- **Web Dashboard**: `http://127.0.0.1:5175`
- **Spring Boot API**: `http://127.0.0.1:8082/api/v1/solutions`
- **FastAPI LLM Swagger UI**: `http://127.0.0.1:8001/docs`

---

## Environment Variables

All services work locally with default settings (`llm/` uses its deterministic Java heuristic fallback if no LLM key is set).

### `.env.example` Template

```env
# Spring Boot API (api/src/main/resources/application.yml)
SERVER_PORT=8082
DB_URL=jdbc:mysql://localhost:3306/adaptive_coach?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
DB_USER=adaptive_coach
DB_PASSWORD=adaptive_coach
FLYWAY_LOCATIONS=filesystem:../db/migrations
LLM_SERVICE_URL=http://127.0.0.1:8001

# LLM Evaluator (llm/app/evaluator.py)
LLM_PROVIDER=auto
GEMINI_API_KEY=
GEMINI_MODEL=gemini-2.5-flash
OPENAI_API_KEY=
OPENAI_BASE_URL=https://api.openai.com/v1
OPENAI_MODEL=gpt-4o-mini
OLLAMA_BASE_URL=
OLLAMA_MODEL=qwen2.5-coder:7b

# Frontend (web/src/api.ts)
VITE_API_BASE_URL=
```

---

## Application Workflow

1. **Dashboard Access**: Because no authentication is implemented, opening `http://127.0.0.1:5175` loads the dashboard directly.
2. **Import or Submit Solutions**:
   - Enter a public GitHub repository URL (pre-filled with `https://github.com/priyanselvaraj/LeetCode-Solutions`) and click **Sync GitHub Repo** to fetch `.java` files, or click **Add Sample** to load a Sliding Window problem.
3. **Inspect Pattern Mastery**:
   - Review the **DSA Pattern Mastery** cards sorted weakest-first. Clicking any pattern card filters the solution table to that topic.
4. **Spaced-Repetition Drill Review**:
   - Select a due problem (`Due now`), review your Java code, and click **AGAIN**, **HARD**, **GOOD**, or **EASY** to log the review and compute the next interval.
5. **AI Complexity & Edge-Case Critique**:
   - Click **Run Critique** to evaluate Time/Space complexity, code quality (`1–100`), missed edge cases, and a recommended follow-up drill problem. Cached critiques load automatically when revisiting a solution.

---

## API Documentation

### Spring Boot Backend (`:8082`)

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/v1/repos/sync` | Fetches `.java` files from a public GitHub repo (`repoUrl`, optional `maxFiles` up to 60), classifies patterns, and upserts into MySQL |
| `POST` | `/api/v1/solutions` | Manually creates or updates a solution record |
| `GET` | `/api/v1/solutions` | Lists solutions ordered by `nextReviewAt`, with optional `pattern` and `search` query params |
| `GET` | `/api/v1/drills/due` | Lists solutions where `nextReviewAt <= now`, ordered by lowest `masteryScore` first |
| `POST` | `/api/v1/solutions/{solutionId}/review` | Applies an SM-2 rating (`AGAIN`, `HARD`, `GOOD`, `EASY`) and records a `review_logs` row |
| `POST` | `/api/v1/solutions/{solutionId}/critique` | Calls the FastAPI LLM evaluator, caches the result in `solution_critiques`, and returns the critique |
| `GET` | `/api/v1/solutions/{solutionId}/critique` | Returns cached critique for a solution (`404` if not yet evaluated) |
| `GET` | `/api/v1/patterns/mastery` | Aggregates `solvedCount`, `averageMastery`, `dueCount`, and `statusLabel` per pattern, sorted weakest-first |

### FastAPI LLM Evaluator (`:8001`)

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/health` | Returns `{"status": "ok"}` |
| `POST` | `/api/v1/critique` | Evaluates `CritiqueRequest` (`solutionId`, `problemTitle`, `dsaPattern`, `sourceCode`, `language`) |

#### Verified Request / Response Examples

Submit a solution:

```bash
curl -X POST http://127.0.0.1:8082/api/v1/solutions \
  -H "Content-Type: application/json" \
  -d '{
    "repoSource": "priyanselvaraj/LeetCode-Solutions",
    "filePath": "0322-coin-change.java",
    "problemTitle": "Coin Change",
    "difficulty": "MEDIUM",
    "sourceCode": "class Solution { public int coinChange(int[] coins, int amount) { int[] dp = new int[amount + 1]; return dp[amount]; } }"
  }'
```

Record an SM-2 review (`GOOD`):

```bash
curl -X POST http://127.0.0.1:8082/api/v1/solutions/1/review \
  -H "Content-Type: application/json" \
  -d '{"rating": "GOOD"}'
```

Trigger an AI complexity & edge-case critique:

```bash
curl -X POST http://127.0.0.1:8082/api/v1/solutions/1/critique
```

---

## AI and Adaptive Learning

### 1. DSA Pattern Classifier ([`PatternClassifier.java`](./api/src/main/java/com/adaptivecoach/api/service/PatternClassifier.java))

Classifies imported Java solutions deterministically across 10 patterns using file-path and source-code inspection (`dp[`, `dp =`, `memo`, `TreeNode`, word-bounded `bst`/`bfs`/`dfs`, `PriorityQueue`, `sliding`, `low`/`high`/`mid`, `Stack`/`Deque`, `left`/`right` pointers, defaulting to `Arrays & Hashing`).

### 2. SM-2 Spaced-Repetition Scheduler ([`SpacedRepetitionService.java`](./api/src/main/java/com/adaptivecoach/api/service/SpacedRepetitionService.java))

| Rating | Repetitions | Next Interval | Ease Factor (`1.30–3.00`) | Mastery Score (`10–100`) |
|---|---|---|---|---|
| `AGAIN` | Reset to `0` | `1` day | `-0.20` | `-20` |
| `HARD` | `+1` | `max(1, round(interval * 1.2))` | `-0.15` | `+5` |
| `GOOD` | `+1` | `1d` -> `6d` -> `round(interval * easeFactor)` | Unchanged | `+12` |
| `EASY` | `+1` | `4d` -> `10d` -> `round(interval * easeFactor * 1.3)` | `+0.15` | `+20` |

### 3. LLM Evaluator & Fallback ([`evaluator.py`](./llm/app/evaluator.py))

- **External LLM Mode**: Uses a structured JSON system prompt asking a senior FAANG interviewer persona for `timeComplexity`, `spaceComplexity`, `detectedPattern`, `codeQualityScore`, `edgeCases`, `improvementNotes`, and `followUpProblem` (temperature `0.2`, JSON mode).
- **Deterministic Fallback Mode**: When `GEMINI_API_KEY`, `OPENAI_API_KEY`, and `OLLAMA_BASE_URL` are unset (or if an external call fails), `_heuristic_critique` inspects loop count, sorting calls, DP arrays, HashMap/HashSet/Queue/Stack usage, recursion, null/empty guards, and integer-overflow patterns, pairing the result with a pattern-specific follow-up problem from `FOLLOW_UP_MAP`.

---

## Database Design

Schema defined in [`db/migrations/V1__init_coach_schema.sql`](./db/migrations/V1__init_coach_schema.sql):

```mermaid
erDiagram
    SOLUTIONS ||--o| SOLUTION_CRITIQUES : has
    SOLUTIONS ||--o{ REVIEW_LOGS : tracks

    SOLUTIONS {
        bigint id PK
        varchar repo_source UK
        varchar file_path UK
        varchar problem_title
        varchar language
        varchar dsa_pattern
        varchar difficulty
        mediumtext source_code
        int mastery_score
        decimal ease_factor
        int interval_days
        int repetitions
        timestamp last_reviewed_at
        timestamp next_review_at
    }

    SOLUTION_CRITIQUES {
        bigint id PK
        bigint solution_id FK
        varchar model_name
        varchar time_complexity
        varchar space_complexity
        varchar detected_pattern
        int code_quality_score
        text edge_cases_json
        text improvement_notes
        varchar follow_up_problem
    }

    REVIEW_LOGS {
        bigint id PK
        bigint solution_id FK
        enum rating
        int previous_interval_days
        int new_interval_days
        timestamp reviewed_at
    }
```

- `solutions` enforces uniqueness on `(repo_source, file_path)` so repeated GitHub syncs update existing code without resetting scheduled spaced-repetition state.
- `solution_critiques` stores one cached critique per solution (`UNIQUE` on `solution_id` with `ON DELETE CASCADE`).
- `review_logs` preserves an audit trail of every drill rating and interval change.

---

## Screenshots and Demo

> *No screenshot files are currently committed in this repository. Add captured screenshots under a `docs/screenshots/` directory and update the paths below.*

- **Dashboard & Pattern Mastery** (`docs/screenshots/dashboard-mastery.png` — *placeholder*): KPI cards and weakest-first DSA pattern progress bars.
- **Due Drills & Solution Explorer** (`docs/screenshots/solutions-table.png` — *placeholder*): Filterable solution list showing due status and review intervals.
- **Java Code & AI Critique Panel** (`docs/screenshots/critique-panel.png` — *placeholder*): Inline source viewer, `AGAIN`/`HARD`/`GOOD`/`EASY` rating buttons, complexity badges, edge cases, and follow-up problem.

---

## Testing

### Test Suites & Commands

1. **FastAPI LLM Evaluator (`llm/`)** — [`test_evaluator.py`](./llm/tests/test_evaluator.py)
   - Framework: `pytest` + FastAPI `TestClient`.
   - Validates `/health` and `/api/v1/critique` on a Java `Two Sum` solution (`O(n)` time, `O(n)` space, edge cases, follow-up problem).
   - Command:
     ```bash
     cd llm
     pytest -v
     ```
2. **Spring Boot Coach API (`api/`)** — [`SpacedRepetitionServiceTest.java`](./api/src/test/java/com/adaptivecoach/api/service/SpacedRepetitionServiceTest.java) & [`CoachControllerIntegrationTest.java`](./api/src/test/java/com/adaptivecoach/api/controller/CoachControllerIntegrationTest.java)
   - Framework: JUnit 5, `@SpringBootTest`, `MockMvc`, H2 (`MODE=MySQL`).
   - Validates SM-2 interval progression/reset (`GOOD` -> `1d` -> `6d`, `AGAIN` -> `1d`), `PatternClassifier` (`Dynamic Programming`, `Sliding Window`, title derivation), and HTTP endpoints (`POST /api/v1/solutions`, `GET /api/v1/drills/due`, `POST /api/v1/solutions/1/review`, `GET /api/v1/patterns/mastery`).
   - Command:
     ```bash
     cd api
     mvn test
     ```
3. **TypeScript Web UI (`web/`)**
   - Validates strict TypeScript compilation (`tsc -b`) and Vite production bundling (`vite build`).
   - Command:
     ```bash
     cd web
     npm run build
     ```

### Verified Execution Results

- `llm/`: Executed `pytest -v` — **2 passed** (`test_health`, `test_critique_java_two_sum`).
- `api/`: Executed `mvn test -o` — **3 tests run**, **0 failures** (`CoachControllerIntegrationTest`: 1, `SpacedRepetitionServiceTest`: 2, `BUILD SUCCESS`).
- `web/`: Executed `npm install` and `npm run build` (`tsc -b && vite build`) — built `web/dist/` cleanly in `2.98s`.

---

## Security

- **Authentication & Authorization**: Not implemented; the application is intended for local single-user use or behind an authenticated network boundary.
- **Input Validation**: Spring Boot DTOs enforce `@NotBlank` / `@NotNull` constraints (`spring-boot-starter-validation`), and `CoachService` validates GitHub URL syntax against `GITHUB_REPO_PATTERN` while capping `maxFiles` between `1` and `60`.
- **Secret Management**: Database credentials and LLM API keys (`GEMINI_API_KEY`, `OPENAI_API_KEY`) are read from environment variables and never hardcoded; `.env` is ignored in [`.gitignore`](./.gitignore).
- **CORS Configuration**: [`WebConfig.java`](./api/src/main/java/com/adaptivecoach/api/config/WebConfig.java) restricts `/api/**` CORS origins to `http://localhost:5175` and `http://127.0.0.1:5175`.
- **Error Handling**: Upstream GitHub or LLM service failures return `502 Bad Gateway` (`ResponseStatusException`), and invalid inputs return `400 Bad Request` / `404 Not Found`.

---

## Deployment

- **Docker Compose**: [`docker-compose.yml`](./docker-compose.yml) defines containers for `mysql:8.4` (`:3306`), `llm` (`python:3.12-slim` on `:8001`), and `api` (`maven:3.9-eclipse-temurin-21` on `:8082`). The frontend (`web/`) runs locally with Vite or can be built into static assets (`web/dist/`) via `npm run build`.
- **Continuous Integration**: [`.github/workflows/ci.yml`](./.github/workflows/ci.yml) runs `mvn -B test`, `pytest -v`, and `npm run build` on pushes and pull requests to `main`.
- No live hosted deployment URL is currently configured.

---

## Limitations

1. **Java-Focused Ingestion & Heuristics**: `CoachService.syncGitHubRepo` filters exclusively for `.java` blobs, and the LLM fallback heuristic inspects Java syntax conventions (`length == 0`, `HashMap`, `dp[`).
2. **Public GitHub Repositories & Unauthenticated Rate Limits**: GitHub sync calls `api.github.com` without an OAuth token, which works for public repositories like `LeetCode-Solutions` but is subject to GitHub's unauthenticated rate limits (60 requests/hour per IP).
3. **Rule-Based Pattern Classification**: [`PatternClassifier`](./api/src/main/java/com/adaptivecoach/api/service/PatternClassifier.java) relies on filename and code keywords rather than full Java AST parsing, so unusually named or compact solutions can fall back to `Arrays & Hashing`.
4. **No Code Execution**: The platform does not compile or run submitted Java solutions against LeetCode test cases.
5. **No User Accounts**: Single-user workspace without authentication or per-user isolation.

---

## Future Enhancements

- **User Authentication & Multi-User Profiles**: Add OAuth2/GitHub Login and JWT-protected per-user workspaces.
- **Personalized Learning Roadmaps & Skill-Gap Diagnostics**: Generate multi-week study plans targeting `WEAK_FOCUS` patterns and time-complexity bottlenecks.
- **Adaptive Question Difficulty & AI-Generated Hints**: Serve progressive hints before revealing full critiques and adjust follow-up problem difficulty based on recent SM-2 ratings.
- **Intelligent Mistake Analysis & Coding Streaks**: Track repeated edge-case gaps across `review_logs` alongside daily review streaks and milestone tracking.
- **Multi-Language & Competitive Coding Integration**: Extend GitHub sync and heuristics to Python, C++, TypeScript, and Rust solutions, plus Codeforces/AtCoder submission imports.

---

## Contributing

1. Fork the repository and create a feature branch from `main`.
2. Ensure tests and builds pass before opening a pull request:
   - `cd api && mvn test`
   - `cd llm && pytest -v`
   - `cd web && npm run build`
3. Document any new endpoints or environment variables in `README.md`.

---

## License

No `LICENSE` file is currently present in this repository. All rights remain with the repository author until an explicit open-source license is added.

---

## Author

**Priyan Selvaraj**  
GitHub: https://github.com/priyanselvaraj
