# Velora: Local Setup

## Prerequisites
- Java 21 (JDK)
- Maven 3.9+ (or generate the Maven wrapper later)
- Node.js 20+
- Docker Desktop
- Git

## 1. Start the database
```bash
docker compose up -d
```
Postgres runs on `localhost:5432` (db, user and password are all `velora` for local dev).

## 2. Start the backend
```bash
cd backend
mvn spring-boot:run
```
Flyway creates all tables on first start. Check: http://localhost:8080/api/health  (API docs: http://localhost:8080/swagger-ui.html)

## 3. Start the frontend
```bash
cd frontend
npm install
npm run dev
```
Open http://localhost:5173. You should see "Backend connected".

## 4. Run tests
```bash
cd backend && mvn test
cd frontend && npm run lint && npm run build
```

## Troubleshooting
- **Port 5432 busy:** another Postgres is running. Stop it or change the port in `docker-compose.yml` and `DB_URL`.
- **Flyway/Hibernate validation error:** the entity and the migration disagree. Fix the migration (new version file) or the entity.
- **Frontend says backend not reachable:** the backend is not running on port 8080.
