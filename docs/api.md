# Velora API Reference (v1)

Base URL: `http://localhost:8080`. Interactive docs: `/swagger-ui.html`.
All endpoints except **Public** need the header `Authorization: Bearer <token>`.
Roles: **ADMIN** = `TENANT_ADMIN` (agency owner), **CLIENT**. "Any" = both roles.
Errors always look like `{ "status": 404, "message": "Project not found", "fieldErrors": null }`.

## Public

| Method | Path | Body | Result |
|---|---|---|---|
| GET | `/api/health` | none | `{status, service}` |
| POST | `/api/auth/register` | `{agencyName, slug, name, email, password}` | 201 `{token, userId, tenantId, name, role}`. Creates the workspace and its admin. |
| POST | `/api/auth/login` | `{tenantSlug, email, password}` | 200 same as above. 401 if anything is wrong. |
| POST | `/api/auth/accept-invite` | `{token, name, password}` | 200 same as above. Creates the client and adds them to the project. |
| POST | `/api/auth/forgot-password` | `{tenantSlug, email}` | 200 `{message}`. Sends a 1-hour reset link (anti-enumeration). |
| POST | `/api/auth/reset-password` | `{token, newPassword}` | 200 `{message}`. Updates password and consumes token. |

## Account and workspace

| Method | Path | Who | Notes |
|---|---|---|---|
| GET | `/api/users/me` | Any | Current user |
| GET | `/api/users` | ADMIN | All users in the workspace |
| GET | `/api/tenant` | Any | Current workspace (name, slug, logo) |
| PUT | `/api/tenant` | ADMIN | `{name, logoUrl}` |

## Projects

| Method | Path | Who | Notes |
|---|---|---|---|
| POST | `/api/projects` | ADMIN | `{title, description}` → 201 |
| GET | `/api/projects` | Any | Admin: all in workspace. Client: only projects they joined. |
| GET | `/api/projects/{id}` | Any | 404 if not in your tenant or (client) not a member |
| PUT | `/api/projects/{id}` | ADMIN | `{title, description}` |
| DELETE | `/api/projects/{id}` | ADMIN | 204. Removes its tasks, files, comments, members. |
| GET | `/api/projects/{id}/members` | Any | `[{userId, name, email}]` |
| DELETE | `/api/projects/{id}/members/{userId}` | ADMIN | 204 |

## Invitations

| Method | Path | Who | Notes |
|---|---|---|---|
| POST | `/api/projects/{id}/invitations` | ADMIN | `{email}` → 201 `{id, email, expiresAt, inviteLink}`. Valid 7 days. Email is only logged for now. |
| GET | `/api/projects/{id}/invitations` | ADMIN | `[{id, email, expiresAt, accepted}]` |

## Tasks

| Method | Path | Who | Notes |
|---|---|---|---|
| POST | `/api/projects/{id}/tasks` | ADMIN | `{title}` → 201, status starts as `TODO` |
| GET | `/api/projects/{id}/tasks` | Any | |
| PUT | `/api/projects/{id}/tasks/{taskId}` | ADMIN | `{title, status}`, status is `TODO`, `IN_PROGRESS` or `DONE` |
| DELETE | `/api/projects/{id}/tasks/{taskId}` | ADMIN | 204 |

## Files (max 20 MB each)

| Method | Path | Who | Notes |
|---|---|---|---|
| POST | `/api/projects/{id}/files` | Any | multipart form field `file` → 201 |
| GET | `/api/projects/{id}/files` | Any | `[{id, name, contentType, sizeBytes, uploadedBy, createdAt}]` |
| GET | `/api/projects/{id}/files/{fileId}/download` | Any | Binary download |
| DELETE | `/api/projects/{id}/files/{fileId}` | ADMIN or uploader | 204 |

## Comments

| Method | Path | Who | Notes |
|---|---|---|---|
| POST | `/api/projects/{id}/comments` | Any | `{body}` → 201 |
| GET | `/api/projects/{id}/comments` | Any | Oldest first, with `authorName` |
| DELETE | `/api/projects/{id}/comments/{commentId}` | ADMIN or author | 204 |

## Status codes you will see
200/201/204 success · 400 validation or bad invite · 401 not logged in or bad credentials · 403 role not allowed · 404 not found (also used when something belongs to another tenant) · 409 conflict (slug or email already used) · 413 file too large
