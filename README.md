# DevConnect API (Group B)

Spring Boot REST API for the **Developer** and **Project** modules, completed using DTOs at the controller boundary, service-layer mapping, and Spring Data JPA queries.

## Setup & Running Locally

### Prerequisites
- Java 17
- PostgreSQL 17 (or any local PostgreSQL instance)

### 1. Create the Database
Create a PostgreSQL database named `devconnectB`:
```sql
CREATE DATABASE devconnectB;
```

### 2. Set Environment Variables
Do not commit database passwords. Configure these environment variables before starting the app:
```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/devconnectB"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your_password"
```

### 3. Run the Application
```powershell
.\mvnw.cmd spring-boot:run
```
The server starts on `http://localhost:8080`.

---

## Endpoints

### Developer (`/api/v1/developers`)
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/developers` | Create a developer | `201`, `400`, `409` |
| `GET` | `/api/v1/developers` | List all developers | `200` |
| `GET` | `/api/v1/developers/{id}` | Get developer by ID | `200`, `404` |
| `GET` | `/api/v1/developers/search?skill={name}` | Search developers by skill | `200`, `400` |
| `PUT` | `/api/v1/developers/{id}` | Full update of developer | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of developer | `200`, `400`, `404`, `409` |

### Project (`/api/v1/projects`)
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/projects` | Create a project | `201`, `400`, `404`, `409` |
| `GET` | `/api/v1/projects` | List all projects | `200` |
| `GET` | `/api/v1/projects/{id}` | Get project by ID | `200`, `404` |
| `GET` | `/api/v1/projects/search?skill={name}` | Search projects by owner/member skill | `200`, `400` |
| `GET` | `/api/v1/projects/developer/{developerId}` | Get projects owned by or enrolling a developer | `200`, `404` |
| `PUT` | `/api/v1/projects/{id}` | Full update of project | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/projects/{id}` | Partial update of project | `200`, `400`, `404`, `409` |

---

## Request / Response Fields

### Developer DTOs
- **Create / PUT (`CreateDeveloperRequestDTO`, `UpdateDeveloperRequestDTO`)**:
  - `name` (required), `email` (required, unique), `phoneNumber` (required, unique), `bio` (required), `city`, `yearsOfExperience`, `githubUrl` (unique if set), `linkedInUrl` (unique if set), `skills` (`List<String>` skill names).
- **PATCH (`PatchDeveloperRequestDTO`)**:
  - All fields optional. Omitted fields remain unchanged. Because standard POJOs cannot distinguish an omitted field from an explicit JSON `null`, explicit `null` values also leave existing values unchanged.
- **Response (`DeveloperResponseDTO`)**:
  - `id`, `name`, `email`, `phoneNumber`, `bio`, `city`, `yearsOfExperience`, `githubUrl`, `linkedInUrl`, `skills`, `createdAt`, `updatedAt`.

### Project DTOs
- **Create (`CreateProjectRequestDTO`)**:
  - `title` (required), `description` (required), `status` (`OPEN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`; defaults to `OPEN`), `ownerId` (required developer ID), `members` (`List<{ developerId, role }>` where `role` is `OWNER`, `ADMIN`, `MENTOR`, or `CONTRIBUTOR`).
- **PUT (`UpdateProjectRequestDTO`)**:
  - Same fields as Create; `title`, `description`, `status`, and `ownerId` are required. Replaces the member list cleanly (`[]` or omitted clears members).
- **PATCH (`PatchProjectRequestDTO`)**:
  - All fields optional. Omitted or `null` fields stay unchanged.
- **Response (`ProjectResponseDTO`)**:
  - `id`, `title`, `description`, `status`, `ownerId`, `ownerName`, `members` (`List<{ developerId, developerName, role, joinedAt }>`), `createdAt`, `updatedAt`.

---

## Postman Collection
Import `postman/DevConnect.postman_collection.json` into Postman to test all endpoints, including negative checks (unknown IDs, duplicate email/phone/member conflicts, and non-matching skills).

---

## Checks Performed
- Ran `.\mvnw.cmd test` against local PostgreSQL `devconnectB`: Spring context and Hibernate schema initialization passed (`1/1` test).
- Verified Developer endpoints end-to-end (`POST`, duplicate `409`, `GET` all, `GET /{id}`, unknown `404`, skill search match & empty `[]`, `PUT`, and `PATCH` preserving untouched fields).
- Verified Project endpoints end-to-end (`POST`, duplicate member `409`, unknown owner `404`, `GET` all, `GET /{id}`, unknown `404`, skill search match & empty `[]`, projects by developer ID, `PUT`, and `PATCH` preserving untouched fields).
- Restarted the Spring Boot server and re-queried `GET /api/v1/developers/1` and `GET /api/v1/projects/1` to confirm persistence in PostgreSQL.
- Verified no hardcoded database passwords remain in `application.properties` or committed files.
