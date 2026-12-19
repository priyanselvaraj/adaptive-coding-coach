# Adaptive Coding Interview Coach

An adaptive coding interview coach built around Java LeetCode repositories (such as [`priyanselvaraj/LeetCode-Solutions`](https://github.com/priyanselvaraj/LeetCode-Solutions)): syncs `.java` solutions from GitHub, classifies DSA patterns, schedules spaced-repetition drills via SM-2, and runs time/space complexity & edge-case critiques through an LLM service.

## Architecture

| Component | Stack | Port | Role |
|---|---|---|---|
| [`api/`](./api) | Java 21, Spring Boot 3.4.1, JPA, Flyway, MySQL | `8082` | GitHub Java repo sync, DSA pattern classification, SM-2 drill scheduler |
| [`llm/`](./llm) | Python 3.12, FastAPI, Pydantic, `httpx` | `8001` | Complexity, code quality, edge-case & follow-up drill evaluator |
| [`web/`](./web) | TypeScript 5.6, React 18, Vite | `5175` | Mastery dashboard, due drills queue, solution code & critique panel |
| [`db/`](./db) | MySQL 8.4, Flyway | `3306` | `solutions`, `solution_critiques`, and `review_logs` schema |

## Quickstart

### 1. MySQL Database
```sql
CREATE DATABASE IF NOT EXISTS adaptive_coach;
CREATE USER IF NOT EXISTS 'adaptive_coach'@'localhost' IDENTIFIED BY 'adaptive_coach';
GRANT ALL PRIVILEGES ON adaptive_coach.* TO 'adaptive_coach'@'localhost';
FLUSH PRIVILEGES;
```
*(Or use `docker compose up -d` for MySQL + LLM + API.)*

### 2. LLM Evaluator (`:8001`)
```powershell
cd llm
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe -m pytest -v
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8001
```

### 3. Spring Boot API (`:8082`)
```powershell
cd api
mvn test
mvn spring-boot:run
```

### 4. TypeScript Web UI (`:5175`)
```powershell
cd web
npm install
npm run build
npm run dev
```
Open `http://127.0.0.1:5175` and click **Sync GitHub Repo** to import Java files from `https://github.com/priyanselvaraj/LeetCode-Solutions`.
