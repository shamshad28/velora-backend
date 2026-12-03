# Backend Guide: how it works and how to extend it

## Folder map (`backend/src/main/java/com/velora`)
```
auth/        AuthController, AuthService, JwtService, JwtAuthFilter, AuthUser, CurrentUser, AuthDtos
tenant/      Tenant, TenantRepository, TenantController, TenantDtos
user/        User, Role, UserRepository, UserController, UserDtos
project/     Project, ProjectMember, repositories, ProjectService, ProjectController, ProjectAccess, ProjectDtos
invitation/  Invitation, InvitationRepository, InvitationService, InvitationController, InvitationDtos
task/        Task, TaskStatus, TaskRepository, TaskService, TaskController, TaskDtos
file/        FileRecord, FileRepository, StorageService, LocalStorageService, FileService, FileController, FileDtos
comment/     Comment, CommentRepository, CommentService, CommentController, CommentDtos
common/      BaseEntity, TimestampedEntity, ApiException, GlobalExceptionHandler, MailService, HealthController
config/      SecurityConfig, OpenApiConfig
resources/   application.yml, db/migration/V1__init.sql, V2__files_content_type.sql
```

## The layers (same in every feature)
`Controller` (HTTP, validation, role check) → `Service` (business rules, transactions) → `Repository` (database) → `Entity` (table row).
DTO records (`...Dtos.java`) are what the API accepts and returns, so entities (and password hashes) never leak.

## What happens on one request: `GET /api/projects/{id}`
1. `JwtAuthFilter` reads the `Authorization` header, `JwtService` verifies the signature, and an `AuthUser(userId, tenantId, role)` is stored for this request.
2. `SecurityConfig` rejects the call with 401 if there is no valid login.
3. `ProjectController` passes the id to `ProjectService`.
4. `ProjectAccess.require(id)` loads the project **by id AND the caller's tenant id**; if the caller is a client it also checks membership. Failing either returns 404.
5. The entity is converted to a `ProjectResponse` and returned as JSON.

## The two security ideas to remember
1. **The tenant id comes from the token, never from the request.** Every repository method that reads business data takes `tenantId`.
2. **Everything inside a project calls `ProjectAccess.require(projectId)` first.** Tasks, files, comments, invitations and members all do. If you add a new feature under a project, do the same.

## Run and try it
1. `docker compose up -d`, then `cd backend && mvn spring-boot:run`
2. Open http://localhost:8080/swagger-ui.html
3. `POST /api/auth/register`, copy the `token`, click **Authorize**, paste it
4. Create a project → create tasks → invite a client (the invite link is printed in the backend console and returned in the response)
5. Open the link's token in `POST /api/auth/accept-invite` to become the client and check what the client can and cannot see

Run the tests (Docker must be running): `mvn test`

## Add a new feature (checklist)
1. New Flyway file `V3__something.sql` (never edit V1/V2 after they have run)
2. Entity + repository (all queries include `tenantId`)
3. DTO records with validation annotations
4. Service: call `access.require(projectId)` first, then work
5. Controller with `@PreAuthorize` on admin-only methods
6. A test in `TenantIsolationTest` style proving another tenant gets 404

## Before going live (production checklist)
- Set a long random `JWT_SECRET`; never use the default
- Replace `LocalStorageService` with an S3 or R2 implementation of `StorageService`
- Replace `MailService` logging with real email
- Set `CORS_ORIGINS` and `FRONTEND_URL` to your real domain, serve over HTTPS
- Add rate limiting on `/api/auth/**` (login brute force) and a file type allow-list
- Use a managed Postgres with backups
