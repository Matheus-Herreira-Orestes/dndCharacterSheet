# D&D Character Sheet API

A Spring Boot REST API for a Dungeons & Dragons character-sheet application. It provides JWT-based authentication, a local catalog of official D&D 5e content, homebrew weapons, and character-photo uploads.

On startup, Flyway applies versioned database migrations and Hibernate validates the resulting schema. The application then imports official spells, weapons, classes, subclasses, and class levels from [D&D 5e API](https://www.dnd5eapi.co/). Set `CATALOG_SEED_ENABLED=false` to disable these external calls, for example when running tests or working offline.
Startup importers attempt to populate the local reference catalog from the [D&D 5e API](https://www.dnd5eapi.co/).

## API demo

The images below show excerpts from real requests to a local API and PostgreSQL instance. The JWT and record IDs are omitted.

![Register, log in, and create a private homebrew weapon](docs/screenshots/01-auth-and-create.png)

![Compare access as the weapon creator, a second user, and an unauthenticated client](docs/screenshots/02-weapon-visibility.png)

The demo verifies the homebrew workflow. See [catalog startup notes](docs/architecture.md#catalog-startup-notes) for the import issues observed during the local run.

## Architecture at a glance

```mermaid
flowchart LR
    Client["API client"] -->|"HTTP / JSON or multipart"| Security["Spring Security + JWT filter"]
    subgraph App["Spring Boot application"]
        Security --> Controllers["REST controllers"]
        Controllers --> Services["Weapon and photo services"]
        Controllers --> Auth["Authentication manager"]
        Controllers --> Integration["D&D integration service"]
        Services --> Repos["Spring Data JPA"]
        Auth --> Repos
        Services --> Storage["Photo storage service"]
        Seed["Startup catalog importers"] --> Integration
        Seed --> Repos
    end
    Integration -->|"WebClient"| Upstream["D&D 5e API"]
    Repos --> DB[("PostgreSQL")]
    Storage --> Photos[("Local photo directory / Compose volume")]
```

See [architecture and scaling](docs/architecture.md) for the domain model, request flow, trade-offs, and deployment plan.

## Stack

- Java 21 and Spring Boot 3.5
- Spring Web, Spring Data JPA, Spring Security, and WebClient
- PostgreSQL 16
- Flyway migrations
- JWT authentication using `java-jwt`
- Docker Compose and pgAdmin

## Prerequisites

Choose one of the following:

- Java 21 and Docker (for the database), or
- Docker and Docker Compose (for the full stack).

## Run locally

Start PostgreSQL:

```bash
docker compose up -d postgres
```

Set the database connection and a strong JWT signing secret. In PowerShell:

```powershell
$env:SPRING_DATASOURCE_URL = "jdbc:postgresql://localhost:5432/dnd_db"
$env:SPRING_DATASOURCE_USERNAME = "postgres"
$env:SPRING_DATASOURCE_PASSWORD = "123"
$env:JWT_SECRET = "replace-with-a-long-random-secret"
```

Then start the application:

```powershell
.\mvnw.cmd spring-boot:run
```

The API runs at `http://localhost:8080`.

## Run with Docker Compose

The Docker image expects an already-built JAR in `target/`, so build it first:

```powershell
$env:JWT_SECRET = "replace-with-a-long-random-secret"
.\mvnw.cmd clean package -DskipTests
docker compose up --build
```

This starts:

| Service | Address |
| --- | --- |
| API | `http://localhost:8080` |
| PostgreSQL | `localhost:5432` |
| pgAdmin | `http://localhost:5050` |

The bundled development database credentials are `postgres` / `123`; pgAdmin uses `admin@admin.com` / `admin`. Change these values before deploying anywhere other than local development. Compose passes the required `JWT_SECRET` environment variable to the app.

## Configuration

| Variable | Required | Description |
| --- | --- | --- |
| `SPRING_DATASOURCE_URL` | Yes | PostgreSQL JDBC URL |
| `SPRING_DATASOURCE_USERNAME` | Yes | Database username |
| `SPRING_DATASOURCE_PASSWORD` | Yes | Database password |
| `JWT_SECRET` | Yes | JWT signing secret; there is no built-in fallback |
| `CATALOG_SEED_ENABLED` | No | Enable upstream catalog imports on startup; defaults to `true` |
| `CHARACTER_PHOTOS_DIR` | No | Directory for uploaded photos; defaults to `uploads/character-photos` |

Uploaded photos are limited to 5 MB per file/request.

## Authentication

All endpoints require a bearer token except `POST /auth/login` and `POST /auth/register`.

Register a user:

```bash
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"Login":"adventurer","Password":"change-me"}'
```

Log in and copy the returned token:

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"Login":"adventurer","Password":"change-me"}'
```

Use it on protected requests:

```bash
curl http://localhost:8080/weapon \
  -H "Authorization: Bearer <token>"
```

`GET /weapon/all` is restricted to users with the `ADMIN` role.

Public registration always creates a `USER`. A legacy `Role` field is ignored; it cannot grant administrator access. A successful registration returns `201 Created`, and a duplicate login returns `409 Conflict`. Administrator provisioning is an operator task, outside the public registration API. Existing accounts and their roles are not changed by this release.

Registration requires a nonblank login of at most 100 characters without whitespace, and a nonblank password of at least 8 characters and at most 72 UTF-8 bytes (the BCrypt input limit). Unicode passwords are supported within that byte limit. Login preserves compatibility with existing credentials and does not enforce the new registration minimum length.

## API overview

| Method | Route | Purpose |
| --- | --- | --- |
| `POST` | `/auth/register` | Create a regular user (`USER`) |
| `POST` | `/auth/login` | Authenticate and receive a JWT |
| `POST` | `/weapon` | Create a homebrew weapon |
| `GET` | `/weapon` | List official/public weapons and the authenticated user's weapons |
| `GET` | `/weapon/{id}` | Get an available weapon by ID |
| `GET` | `/weapon/all` | List every weapon (admin only) |
| `POST` | `/characters/{characterId}/photo` | Upload or replace an owned character's photo (`multipart/form-data`, field: `photo`) |
| `GET` | `/characters/{characterId}/photo` | Download an owned character's photo |
| `GET` | `/api/dnd/spells/{index}` | Fetch a spell from the upstream D&D 5e API |
| `GET` | `/api/dnd/classes/{index}` | Fetch a class from the upstream D&D 5e API |
| `GET` | `/api/dnd/classes/{index}/levels` | Fetch class levels from the upstream D&D 5e API |

### Create a homebrew weapon

```bash
curl -X POST http://localhost:8080/weapon \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Stormblade",
    "isPublic": false,
    "weight": "3 lb",
    "cost": "75 gp",
    "properties": ["VERSATILE"],
    "proficiencies": ["MARTIAL_WEAPONS"],
    "weaponDamage": [
      { "quantity": 1, "diceType": "D8", "damageType": "SLASHING" }
    ]
  }'
```

## Error responses

API errors use `application/problem+json`, including `400` validation/malformed JSON, `401` authentication failures, `403` authorization failures, `404` missing resources, and `409` data conflicts. Validation errors include field names and messages, without rejected values or passwords:

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Request validation failed.",
  "instance": "/auth/register",
  "errors": [
    { "field": "Password", "message": "must contain at least 8 characters" }
  ]
}
```

Unexpected failures return a generic `500` detail; stack traces and SQL are not returned to the client.

## Database migrations

Migrations live in `src/main/resources/db/migration`. For a new, empty PostgreSQL database, start the app normally: Flyway applies `V1__initial_schema.sql`, and Hibernate checks the mappings with `ddl-auto: validate`. Future schema changes need a new migration; do not edit an already-applied migration.

An existing nonempty database created by `ddl-auto: update` needs an explicit adoption step. Automatic baselining is disabled so the app cannot silently mark an unknown schema as compatible:

1. Back up the database and test the adoption on a copy first.
2. Compare its schema, including foreign keys and unique constraints, with `V1__initial_schema.sql`. Resolve differences before baselining; a baseline does not execute V1 or repair missing tables.
3. Using the Flyway CLI, configure the connection to that reviewed database and run `flyway -baselineVersion=1 baseline`.
4. Start the app normally and confirm Hibernate validation succeeds. Flyway will apply migrations newer than V1 on subsequent releases.

This release preserves the existing schema and user data. If administrator access was previously exposed through public registration, review existing administrator accounts separately.

## Tests and build

The default suite runs unit tests and HTTP contract/security tests without a database or external API calls:

```powershell
.\mvnw.cmd test
.\mvnw.cmd clean package
```

The PostgreSQL integration suite runs only when `TEST_DATABASE_URL` is set. Use a separate disposable database: the suite applies migrations and rolls back its test data. Never point it at a development database containing data you need or a production database.

```powershell
$env:TEST_DATABASE_URL = "jdbc:postgresql://localhost:5432/dnd_test"
$env:TEST_DATABASE_USERNAME = "postgres"
$env:TEST_DATABASE_PASSWORD = "123"
.\mvnw.cmd test
```

The `test` profile supplies a test-only JWT secret and disables catalog imports. Integration tests cover migration startup and repeat execution, password hashing, public role injection, JWT login and authorization, validation, and duplicate-login protection.

## License

This project is released under [CC0 1.0 Universal](LICENSE).
