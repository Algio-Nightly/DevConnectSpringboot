# DevConnect API (Lab 01 - Group B)

Spring Boot REST API for the **Developer** and **Project** modules using DTO boundaries, service-layer mapping, and Spring Data JPA + PostgreSQL persistence.

## Group & Repository
- **Group:** Group B (starter: `https://github.com/ayushsharmasst/DevConnectGroupB`)
- **Stack:** Java 17, Spring Boot 4.1.2, Spring Web MVC, Spring Data JPA, PostgreSQL

---

## Local Setup & Database Configuration

1. **Create a PostgreSQL database** (default name: `devconnectB`):
   ```sql
   CREATE DATABASE "devconnectB";
   ```
2. **Configure credentials in a `.env` file** in the project root (already gitignored — do not commit passwords or quotes around values):
   ```env
   DB_URL=jdbc:postgresql://localhost:5432/devconnectB
   DB_USERNAME=postgres
   DB_PASSWORD=your_postgres_password
   ```
   `application.properties` loads `.env` automatically via `spring.config.import=optional:file:.env[.properties]`. You can also pass `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` as OS/IDE environment variables instead.
3. **Run the application:**
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
   Server starts on `http://localhost:8080`.

---

## API Endpoints

### Health
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/health` | Health check string |
| `GET` | `/api/v1/status` | Service status metadata |

### Developers (`/api/v1/developers`)
| Method | Endpoint | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/developers` | Create a developer | `201 Created`, `400`, `404` (unknown skill ID), `409` (duplicate email/phone/URL) |
| `GET` | `/api/v1/developers` | List all developers | `200 OK` |
| `GET` | `/api/v1/developers/{id}` | Get developer by ID | `200 OK`, `404 Not Found` |
| `PUT` | `/api/v1/developers/{id}` | Full update (replaces all fields & skills) | `200 OK`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update (omitted/`null` fields stay unchanged) | `200 OK`, `400`, `404`, `409` |
| `GET` | `/api/v1/developers/search?skill={skill}` | Case-insensitive skill search | `200 OK` |
| `GET` | `/api/v1/developers/{id}/projects` | List projects owned by or enrolling developer | `200 OK`, `404` (unknown developer) |

### Projects (`/api/v1/projects`)
| Method | Endpoint | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/projects` | Create a project | `201 Created`, `400`, `404` (unknown owner/member), `409` (duplicate member) |
| `GET` | `/api/v1/projects` | List all projects | `200 OK` |
| `GET` | `/api/v1/projects/{id}` | Get project by ID | `200 OK`, `404 Not Found` |
| `PUT` | `/api/v1/projects/{id}` | Full update (replaces all fields & members) | `200 OK`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/projects/{id}` | Partial update (omitted/`null` fields stay unchanged) | `200 OK`, `400`, `404`, `409` |
| `GET` | `/api/v1/projects/search?skill={skill}` | Search projects by owner/member skill | `200 OK` |
| `GET` | `/api/v1/projects/developer/{developerId}` | List projects by developer ID | `200 OK`, `404` (unknown developer) |

---

## DTO Contracts & Update Semantics

- **Server-controlled fields:** `developerId`, `projectId`, `createdAt`, `updatedAt`, and `joinedAt` are never accepted in request DTOs and are returned in response DTOs.
- **Bounded relationships:**
  - `DeveloperResponseDTO` returns `skills` as `SkillSummaryDTO` (`id`, `name`, `category`).
  - `ProjectResponseDTO` returns `owner` as `DeveloperSummaryDTO` (`developerId`, `name`, `email`) and `members` as `ProjectMemberSummaryDTO` (`id`, `developerId`, `developerName`, `developerEmail`, `memberRole`, `joinedAt`).
- **`PUT` vs `PATCH`:**
  - `PUT` replaces the full resource state (including `skillIds` on Developer and `members` on Project).
  - `PATCH` treats `null` / omitted fields as unchanged. Explicit `null` values do not clear existing non-null values; to clear `skillIds` or `members`, send an empty array `[]`.

---

## Verification Checklist
- [ ] Start PostgreSQL and run `.\mvnw.cmd spring-boot:run`
- [ ] Import `DevConnect_Lab01.postman_collection.json` into Postman
- [ ] Test Developer CRUD (`POST`, `GET` all, `GET` by ID, `PUT`, `PATCH`, `GET /search?skill=...`, duplicate `409`, unknown ID `404`)
- [ ] Test Project CRUD (`POST`, `GET` all, `GET` by ID, `PUT`, `PATCH`, `GET /search?skill=...`, `GET /developer/{developerId}`, `GET /api/v1/developers/{id}/projects`, unknown ID `404`)
- [ ] Restart the application and re-run `GET` endpoints to verify PostgreSQL persistence
