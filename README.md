# Spring Boot Crash Course

A notes REST API built with Kotlin and Spring Boot, from Philipp Lackner's "Spring Boot Crash Course" YouTube tutorial (extended with JWT authentication and refresh-token rotation).

## Stack

- Spring Boot 4.1.1
- Kotlin 2.3.21 (Java 21 toolchain)
- Spring Security (JWT-based, stateless)
- MongoDB (Spring Data MongoDB)
- Gradle (Kotlin DSL)

## Getting started

### Requirements

- JDK 21
- MongoDB (local or Atlas)

### Configuration

The application reads two environment variables:

| Variable | Purpose |
| --- | --- |
| `MONGODB_CONNECTION_STRING` | MongoDB connection string (e.g. `mongodb://localhost:27017`) |
| `JWT_SECRET_KEY_BASE64` | Base64-encoded secret key used to sign/verify JWTs (HS256) |

Example (PowerShell):

```powershell
$env:MONGODB_CONNECTION_STRING = "mongodb://localhost:27017"
$env:JWT_SECRET_KEY_BASE64 = "<base64-encoded-secret>"
```

Tips:
- Generate a key with `openssl rand -base64 64` (or any 256-bit+ key).
- The server runs on port `8085` (configurable via `server.port` in `src/main/resources/application.properties`).

### Run

```powershell
.\gradlew.bat bootRun
```

### Run tests

```powershell
.\gradlew.bat test
```

## Authentication model

- `POST /auth/login` returns a pair of tokens:
  - `accessToken`: valid for 15 minutes, sent as `Authorization: Bearer <accessToken>`.
  - `refreshToken`: valid for 30 days, used to obtain a new token pair. Stored hashed (SHA-256) in MongoDB and rotated (invalidated) on every refresh.
- All `/notes` endpoints require a valid access token. Unauthenticated requests get `401`.

## Endpoints

### POST /auth/register

Registers a new user. Returns an empty body.

Request body:

```json
{
  "email": "user@example.com",
  "password": "password1"
}
```

Validation:
- `email`: must be a valid email.
- `password`: at least 9 characters, mixing letters and numbers.

Example:

```powershell
curl -X POST http://localhost:8085/auth/register `
  -H "Content-Type: application/json" `
  -d '{"email":"user@example.com","password":"password1"}'
```

Response: `200 OK` (no body)

On validation error, `400 Bad Request`:

```json
{
  "errors": [
    "Invalid email.",
    "A valid password must be at least 9 long, and mix numbers and letters"
  ]
}
```

### POST /auth/login

Authenticates a user and returns a token pair.

Request body: same as register (`email`, `password`).

Example:

```powershell
curl -X POST http://localhost:8085/auth/login `
  -H "Content-Type: application/json" `
  -d '{"email":"user@example.com","password":"password1"}'
```

Response: `200 OK`

```json
{
  "accessToken": "eyJhbGciOiJIUzI1Ni...",
  "refreshToken": "eyJhbGciOiJIUzI1Ni..."
}
```

On bad credentials: `401` with `{"error": "Invalid credentials"}`.

### POST /auth/refresh

Exchanges a valid refresh token for a new token pair. The old refresh token is invalidated (rotation).

Request body:

```json
{
  "refreshToken": "eyJhbGciOiJIUzI1Ni..."
}
```

Example:

```powershell
curl -X POST http://localhost:8085/auth/refresh `
  -H "Content-Type: application/json" `
  -d '{"refreshToken":"eyJhbGciOiJIUzI1Ni..."}'
```

Response: `200 OK`

```json
{
  "accessToken": "eyJhbGciOiJIUzI1Ni...",
  "refreshToken": "eyJhbGciOiJIUzI1Ni..."
}
```

On an unknown, expired, or already-used token: `401`.

### POST /notes

Creates a new note owned by the authenticated user. Always generates a fresh id; any `id` or `ownerId` sent in the body is ignored (ownership always comes from the token).

Headers: `Authorization: Bearer <accessToken>`

Request body:

```json
{
  "title": "Groceries",
  "content": "Milk, eggs, bread",
  "color": 4278239141
}
```

- `title`: required (cannot be blank).
- `content` and `color`: optional values.

Example:

```powershell
curl -X POST http://localhost:8085/notes `
  -H "Authorization: Bearer <accessToken>" `
  -H "Content-Type: application/json" `
  -d '{"title":"Groceries","content":"Milk, eggs, bread","color":4278239141}'
```

Response: `200 OK`

```json
{
  "id": "66f0a1b2c3d4e5f6a7b8c9d0",
  "title": "Groceries",
  "content": "Milk, eggs, bread",
  "color": 4278239141,
  "createdAt": "2026-09-19T10:00:00Z"
}
```

On a blank title: `400` with `{"errors": ["Untitled notes are not allowed."]}`.

### PUT /notes/{id}

Updates an existing note, but only if it belongs to the authenticated user. Any other user trying to update it gets `403`.

Headers: `Authorization: Bearer <accessToken>`

Request body (the note's creation date is preserved):

```json
{
  "title": "Groceries (updated)",
  "content": "Milk, eggs, bread, cereal",
  "color": 4278239141
}
```

Example:

```powershell
curl -X PUT http://localhost:8085/notes/66f0a1b2c3d4e5f6a7b8c9d0 `
  -H "Authorization: Bearer <accessToken>" `
  -H "Content-Type: application/json" `
  -d '{"title":"Groceries (updated)","content":"Milk, eggs, bread, cereal","color":4278239141}'
```

Response: `200 OK`

```json
{
  "id": "66f0a1b2c3d4e5f6a7b8c9d0",
  "title": "Groceries (updated)",
  "content": "Milk, eggs, bread, cereal",
  "color": 4278239141,
  "createdAt": "2026-09-19T10:00:00Z"
}
```

- Note not found: throws `IllegalArgumentException` (`400`).
- Note owned by another user: `403 AccessDeniedException`.

### GET /notes

Lists all notes belonging to the authenticated user.

Headers: `Authorization: Bearer <accessToken>`

Example:

```powershell
curl http://localhost:8085/notes `
  -H "Authorization: Bearer <accessToken>"
```

Response: `200 OK`

```json
[
  {
    "id": "66f0a1b2c3d4e5f6a7b8c9d0",
    "title": "Groceries",
    "content": "Milk, eggs, bread",
    "color": 4278239141,
    "createdAt": "2026-09-19T10:00:00Z"
  }
]
```

### DELETE /notes/{id}

Deletes a note, but only if it belongs to the authenticated user.

Headers: `Authorization: Bearer <accessToken>`

Example:

```powershell
curl -X DELETE http://localhost:8085/notes/66f0a1b2c3d4e5f6a7b8c9d0 `
  -H "Authorization: Bearer <accessToken>"
```

Response: `200 OK` (no body)

- Note not found: throws `IllegalArgumentException` (`400`).
- Note owned by another user: `403 AccessDeniedException`.

## Project structure

```
src/main/kotlin/com/arturojas32/spring_boot_crash_course/
├── SpringBootCrashCourseApplication.kt   # entry point
├── GlobalValidationHandler.kt            # centralized validation error handling
├── controller/
│   ├── AuthController.kt                  # /auth endpoints
│   └── NoteController.kt                  # /notes CRUD endpoints
├── security/
│   ├── SecurityConfig.kt                  # stateless security chain; JWT filter registered explicitly
│   ├── JwtService.kt                      # token generation and validation
│   ├── JwtAuthFilter.kt                   # parses Bearer tokens into the SecurityContext
│   ├── AuthService.kt                     # register/login/refresh business logic
│   └── HashEncoder.kt                     # BCrypt password hashing
├── mappers/
│   └── Mappers.kt                         # NoteMDB <-> NoteResponse conversions
└── remote/database/
    ├── model/                             # NoteMDB, UserDB, RefreshToken documents
    └── repository/                        # MongoDB repositories
```