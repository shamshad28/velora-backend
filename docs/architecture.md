# Velora: Architecture

## Overview
```
React (Vite, TypeScript)  --/api-->  Spring Boot (Java 21)  -->  PostgreSQL
                                          |
                                          +--> Object storage (S3 / Cloudflare R2) for files
```

## Stack
| Layer | Choice |
|---|---|
| Frontend | React, TypeScript, Vite (add React Router, TanStack Query, Tailwind later) |
| Backend | Spring Boot 3.5, Java 21, Spring Data JPA, Spring Security + JWT |
| Database | PostgreSQL 16, schema managed by Flyway migrations |
| Files | S3 or Cloudflare R2. The DB stores only the storage key. |
| Local dev | Docker Compose for Postgres |

## Backend packages (feature-based)
`auth`, `tenant`, `user`, `project`, `invitation`, `task`, `file`, `comment`, `common`, `config`.
Each feature package holds its own controller, service, repository, entity and DTOs.

## Multi-tenancy
- Shared database, shared schema. Every business table has `tenant_id`.
- The tenant id comes from the authenticated user's JWT, **never from the request body or URL**.
- All queries go through repositories that filter by tenant. One central helper provides the current tenant.
- Required tests: user from tenant A can never read, update or delete tenant B's projects, tasks, files or comments.

## Roles
- `TENANT_ADMIN`: manages projects, tasks, members and branding for their tenant.
- `CLIENT`: sees only projects they are a member of, can comment and upload files.

## Conventions
- IDs are strings (UUID). Timestamps are `TIMESTAMPTZ`.
- Passwords are stored as BCrypt hashes only.
- Schema changes only via new Flyway files (`V2__...sql`). Never edit an applied migration.
- API base path is `/api`.
- Configuration comes from environment variables (see `.env.example`).

## Deployment (target)
Backend container on Render, Railway or Fly. Frontend on Vercel or Netlify. Managed Postgres. Check current free-tier limits before choosing.
