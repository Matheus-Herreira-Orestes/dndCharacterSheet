# Architecture and scaling

## Runtime boundaries

The API runs as a single Spring Boot application. Spring MVC handles incoming requests, Spring Security applies bearer-token authentication, and Spring Data JPA persists the domain model in PostgreSQL. The outbound integration uses WebClient and blocks for responses. The three startup importers map reference data into the local catalog. The `/api/dnd/*` routes fetch selected reference data from upstream at request time.

| Component | Technology | Responsibility |
| --- | --- | --- |
| HTTP API | Java 21, Spring Boot 3.5, Spring MVC, Jakarta Validation | Routing, request validation, and response DTOs |
| Authentication | Spring Security, Auth0 java-jwt, BCrypt | Sign and validate tokens, load users, and enforce route roles |
| Persistence | Spring Data JPA, Hibernate, PostgreSQL 16 | Users, characters, weapons, spells, classes, and photo keys |
| External data | Spring WebClient, D&D 5e API | Import reference catalogs and serve upstream lookups |
| Photo storage | Java NIO, Docker volume in Compose | Store image bytes and retrieve them after an ownership check |
| Build and local services | Maven Wrapper, Docker Compose, pgAdmin | Package the application and provision development services |

## Protected weapon request

```mermaid
sequenceDiagram
    actor Client
    participant API as Spring MVC and Security
    participant Auth as Token service and user lookup
    participant Weapon as Weapon service
    participant DB as PostgreSQL
    Client->>API: POST /auth/login
    API->>Auth: Authenticate credentials
    Auth->>DB: Load user
    Auth-->>API: Signed JWT
    API-->>Client: 200 with token
    Client->>API: GET /weapon with bearer token
    API->>Auth: Validate token and load user
    API->>Weapon: List weapons available to user
    Weapon->>DB: Query public or owned weapons
    DB-->>Weapon: Matching records
    Weapon-->>Client: 200 with weapon DTOs
```

## Selected domain relationships

```mermaid
erDiagram
    USER o|--o{ CHARACTER : owns
    USER o|--o{ WEAPON : creates
    USER o|--o{ SPELL : creates
    CHARACTER ||--o{ CHARACTER_WEAPON : equips
    WEAPON ||--o{ CHARACTER_WEAPON : referenced_by
    DND_CLASS ||--o{ SUBCLASS : groups
    DND_CLASS ||--o{ CLASS_LEVEL : defines
    DND_CLASS ||--o{ CLASS_LEVEL_STAT_DEFINITION : defines
    CLASS_LEVEL ||--o{ CLASS_LEVEL_STAT_VALUE : records
    CLASS_LEVEL_STAT_DEFINITION ||--o{ CLASS_LEVEL_STAT_VALUE : types
```

The character stores a photo key in PostgreSQL. The corresponding bytes live in the configured storage directory. This diagram covers selected relationships in the persistence model. Character and spell entities have a broader data model than the current HTTP routes expose.

## Design trade-offs

| Current design | Benefit | Trade-off |
| --- | --- | --- |
| Feature packages within one deployable | Related controllers, services, and models are easy to locate | Catalog imports share the API process |
| Imported reference catalog plus homebrew records | Weapon reads can query the local database and apply visibility rules | Import completeness and upstream schema changes need monitoring |
| Class stat definitions and values | Different classes can express different progression stats | Reading a complete progression involves more relationships |
| Signed JWT plus user lookup | Requests carry their own token while user details come from the database | Authentication still depends on database availability |
| Photo key in PostgreSQL, bytes on disk | Simple local development and small database records | Multiple API instances need shared photo storage, and file writes have a different lifecycle from database commits |

## Proposed scaling plan

1. **Prepare one instance for deployment.** Use managed secrets, restrict role assignment to trusted workflows, introduce versioned schema migrations, add readiness and request metrics, and back up both PostgreSQL and photos. Track latency, error rate, connection-pool utilization, and restore results.
2. **Bound database and upstream work.** Add pagination to catalog listing, inspect PostgreSQL query plans before choosing indexes, and add explicit upstream timeouts. Move catalog synchronization into a resumable job with per-item upserts and report successful, skipped, and failed imports.
3. **Make replicas interchangeable.** Move photos to object storage, retain ownership checks, and add cleanup for interrupted replacements. Coordinate the import job independently of app startup. Run multiple API instances behind a load balancer with shared database and token configuration.
4. **Scale from measured load.** Load-test the authenticated catalog and upload paths. Use p95 latency, database saturation, and upstream error rates to decide whether caching, connection-pool tuning, or more replicas address the measured bottleneck.

```mermaid
flowchart LR
    Client["API clients"] --> LB["Load balancer"]
    LB --> A["API instance A"]
    LB --> B["API instance B"]
    A --> DB[("Managed PostgreSQL")]
    B --> DB
    A --> Objects[("Object storage")]
    B --> Objects
    Job["Scheduled catalog sync"] --> DB
    Job --> External["D&D 5e API"]
```

The final diagram is a proposed deployment. The current Compose setup runs one API instance with PostgreSQL, pgAdmin, and a local photo volume.


## Catalog startup notes

During a clean PostgreSQL run, the class importer encountered an upstream subclass description represented as an array, while the DTO expects a string. The spell import also failed at commit when a material description exceeded the column's 255-character limit. The latter stopped the application after the web server started.

The API demo used a disposable database with the spell material column widened to `TEXT`. On that run, upstream DNS was unavailable and the catalog imports logged warnings. The demo therefore covers authentication and persisted homebrew weapons. Full catalog initialization remains unverified. Before relying on catalog seeding in a deployment, update the schema and upstream DTO and verify imports against a clean database.
