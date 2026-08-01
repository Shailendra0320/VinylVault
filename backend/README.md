# VinylVault — Backend

Spring Boot 3.4 REST API for VinylVault.

| | |
|--|--|
| **Live health** | https://api-production-dff7.up.railway.app/api/health |
| **Full-stack docs** | [../README.md](../README.md) |

---

## Architecture

### Layered design

```mermaid
flowchart TB
  subgraph HTTP
    C[Controllers<br/>Auth · Search · Library · Analytics · Health]
  end
  subgraph CrossCutting
    SEC[JwtAuthFilter + SecurityConfig]
    CORS[CORS]
    ERR[GlobalExceptionHandler]
  end
  subgraph Domain
    S[Services]
    AI[AiInsightService]
  end
  subgraph Infra
    R[JPA Repositories]
    I[ItunesClient]
    CACHE[(Caffeine cache)]
  end
  DB[(MySQL / H2)]
  APPLE[iTunes API]

  SEC --> C
  CORS --> C
  C --> S
  C --> AI
  ERR -.-> C
  S --> R
  S --> I
  AI --> I
  I --> CACHE
  CACHE --> APPLE
  R --> DB
```

### Package responsibilities

```mermaid
flowchart LR
  controller --> service
  service --> repository
  service --> client
  security --> controller
  config --> security
  config --> client
  exception --> controller
```

| Package | Role |
|---------|------|
| `controller` | REST endpoints, DTO binding, HTTP status |
| `service` | Business rules, orchestration |
| `repository` | Spring Data JPA |
| `entity` | `User`, `LibraryAlbum` |
| `security` | JWT create/parse, filter, `UserDetails` |
| `client` | Outbound iTunes HTTP (`RestClient`) |
| `config` | Security, CORS, JWT props, cache, datasource URI fix |
| `dto` | Request/response records |
| `exception` | Central JSON errors |

### Auth flow

```mermaid
sequenceDiagram
  participant Client
  participant Auth as AuthController
  participant Svc as AuthService
  participant DB as users table
  participant JWT as JwtService

  Client->>Auth: POST /api/auth/register or /login
  Auth->>Svc: validate + load/create user
  Svc->>DB: read/write
  Svc->>JWT: createToken(username, userId)
  JWT-->>Client: { token, username, userId }

  Note over Client: Later requests send Authorization: Bearer token
  Client->>Auth: GET /api/... + Bearer
  Note over Auth: JwtAuthFilter validates before controller
```

### Spring profiles

| Profile | Database | Use |
|---------|----------|-----|
| `h2` (default) | File H2 | Local quick start |
| `mysql` | MySQL 8+ | Docker Compose / Railway prod |
| `postgres` | PostgreSQL | Optional |

`DataSourceConfig` converts Railway-style `mysql://user:pass@host/db` URLs into JDBC for HikariCP.

---

## Directory tree

```text
backend/
├── README.md
├── .env.example
├── Dockerfile
├── Dockerfile.railway
├── railway.toml
├── pom.xml
└── src/main/java/com/musicinsights/
    ├── MusicInsightsApplication.java
    ├── controller/
    ├── service/
    ├── entity/
    ├── repository/
    ├── security/
    ├── client/
    ├── config/
    ├── dto/
    └── exception/
```

---

## Quick start

### H2

```bash
cd backend
mvn spring-boot:run
```

- API: http://localhost:8080  
- Health: http://localhost:8080/api/health  
- H2 console: http://localhost:8080/h2-console  

### MySQL (Docker Compose from repo root)

```bash
docker compose up -d db
cd backend
# PowerShell
$env:SPRING_PROFILES_ACTIVE="mysql"
$env:DATABASE_URL="jdbc:mysql://localhost:3306/musicinsights?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DATABASE_USER="music"
$env:DATABASE_PASSWORD="music"
mvn spring-boot:run
```

```bash
# Or API + DB together
docker compose up --build
```

---

## Environment variables

| Variable | Required | Description |
|----------|----------|-------------|
| `SPRING_PROFILES_ACTIVE` | No | `h2` / `mysql` / `postgres` |
| `PORT` | No | Default `8080` |
| `DATABASE_URL` | mysql/postgres | JDBC or `mysql://` URI |
| `DATABASE_USER` | mysql/postgres | Username |
| `DATABASE_PASSWORD` | mysql/postgres | Password |
| `JWT_SECRET` | Prod | 32+ char secret |
| `APP_CORS_ALLOWED_ORIGINS` | Prod | Comma-separated origins |
| `JAVA_OPTS` | No | e.g. `-Xmx384m` |

See [`.env.example`](./.env.example).

---

## REST API

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/auth/register` | No | Register |
| POST | `/api/auth/login` | No | Login → JWT |
| GET | `/api/health` | No | Health |
| GET | `/api/search` | Yes | Cached iTunes search |
| GET/POST/PUT/DELETE | `/api/library` | Yes | Library CRUD |
| GET | `/api/analytics` | Yes | Aggregates |
| GET | `/api/insights` | Yes | AI summary |

---

## Build & test

```bash
mvn test
mvn -DskipTests package
java -jar target/music-insights-1.0.0.jar
```

---

## Production (Railway)

- Services: `api` + `MySQL`
- Profile: `mysql`
- Base URL: https://api-production-dff7.up.railway.app  
- Health: `/api/health` (root `/` is 403 — expected with Spring Security)
