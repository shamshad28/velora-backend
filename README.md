# Velora

White-label client portal for agencies and freelancers. Share projects, tasks, files and updates with clients in one branded place.

**Status:** Week 0 foundation. Backend skeleton, database schema and docs are in place. Features are being built in the order listed in [docs/PRD.md](docs/PRD.md).

## Stack
Spring Boot 3.5 (Java 21), PostgreSQL 16, React + TypeScript + Vite, Flyway, Docker Compose.

## Quick start
```bash
docker compose up -d                 # database
mvn spring-boot:run                  # API on :8080
cd ../velora-frontend && npm install && npm run dev   # UI on :5173
```
Full instructions: [docs/setup_guide.md](docs/setup_guide.md).

## Docs
- [Product requirements](docs/PRD.md)
- [Architecture](docs/architecture.md)
- [Setup guide](docs/setup_guide.md)

## Roadmap
- [x] Week 0: repo structure, schema, docs
- [x] Weeks 1-3 (backend): auth (JWT), tenants, roles, tenant isolation tests
- [x] Weeks 4-6 (backend): projects, tasks, files, comments (frontend still to do)
- [ ] Weeks 7-8: invitations, email, white-label branding, deployment
- [ ] Weeks 9-10: pilot users, landing page, pricing

## Screenshots
Coming soon.
