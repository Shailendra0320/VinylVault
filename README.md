# VinylVault — Music Catalog Insights Platform

Full-stack take-home for **LedgersCFO**: search the public iTunes album catalog, save a personal library, explore analytics, and get AI-driven taste insights.

## Live demo

| Surface | URL |
|---------|-----|
| **Frontend** | https://vinyl-vault-chi.vercel.app |
| **Backend (health)** | https://api-production-dff7.up.railway.app/api/health |
| **Repository** | https://github.com/Shailendra0320/vinyl-vault |

> Tip: open the **frontend** URL to use the app. The API root returns 403 by design — use `/api/health` or call authenticated `/api/*` routes.

---

## Table of contents

1. [Architecture](#architecture)
2. [Entity choice](#entity-choice--albums)
3. [Tech stack](#tech-stack)
4. [Repository structure](#repository-structure)
5. [Data model](#data-model)
6. [REST API](#rest-api)
7. [Local setup](#local-setup)
8. [Deployment](#deployment)
9. [Trade-offs](#trade-offs)

---

## Architecture

### 1. System context

End users talk only to the React SPA. The SPA calls the Spring Boot API with a JWT. The API owns MySQL and proxies iTunes.

```mermaid
flowchart LR
  User([User / Browser])
  FE[React SPA<br/>Vercel]
  BE[Spring Boot API<br/>Railway]
  DB[(MySQL<br/>Railway)]
  IT[iTunes Search API<br/>Apple]

  User -->|HTTPS| FE
  FE -->|HTTPS + JWT JSON| BE
  BE -->|JDBC| DB
  BE -->|HTTPS GET cached| IT
```

### 2. Component architecture

```mermaid
flowchart TB
  subgraph Frontend["frontend/ — React + Vite"]
    Pages[Pages<br/>Search · Library · Analytics · Auth]
    AuthCtx[AuthContext<br/>JWT in localStorage]
    ApiClient[Axios client<br/>Bearer interceptor]
    Pages --> AuthCtx
    Pages --> ApiClient
  end

  subgraph Backend["backend/ — Spring Boot"]
    Ctrl[Controllers]
    Sec[JwtAuthFilter + SecurityConfig]
    Svc[Services]
    Repo[JPA Repositories]
    Itunes[ItunesClient + Caffeine cache]
    AI[AiInsightService]
    Ctrl --> Svc
    Sec --> Ctrl
    Svc --> Repo
    Svc --> Itunes
    Svc --> AI
  end

  ApiClient --> Sec
  Repo --> MySQL[(MySQL)]
  Itunes --> Apple[iTunes API]
```

### 3. Authenticated request path

```mermaid
sequenceDiagram
  participant U as Browser
  participant F as React SPA
  participant S as Spring Security
  participant C as Controller
  participant V as Service
  participant D as MySQL / iTunes

  U->>F: Open app / click action
  F->>S: HTTP + Authorization Bearer JWT
  S->>S: Validate JWT (or 401)
  S->>C: Authenticated request
  C->>V: Business logic
  V->>D: Query DB or iTunes
  D-->>V: Data
  V-->>C: DTO
  C-->>F: JSON
  F-->>U: UI update
```

### 4. Deployment topology

```mermaid
flowchart LR
  subgraph Vercel
    SPA[vinyl-vault SPA<br/>VITE_API_URL]
  end
  subgraph Railway
    API[api service<br/>profile=mysql]
    SQL[(MySQL plugin)]
    API --> SQL
  end
  SPA -->|public HTTPS| API
```

| Environment | Frontend | Backend | Database |
|-------------|----------|---------|----------|
| **Production** | Vercel | Railway Spring Boot | Railway MySQL |
| **Local (fast)** | `npm run dev` | `mvn spring-boot:run` (H2) | H2 file |
| **Local (prod-like)** | `npm run dev` | Docker Compose / MySQL profile | MySQL 8 container |

### 5. Backend layering

```mermaid
flowchart TD
  A[Controller layer] --> B[Service layer]
  B --> C[Repository / JPA]
  B --> D[ItunesClient]
  E[GlobalExceptionHandler] -.-> A
  F[JwtAuthFilter] -.-> A
```

| Layer | Responsibility |
|-------|----------------|
| **Controller** | HTTP mapping, validation, auth context |
| **Service** | Use cases: auth, search, library, analytics, AI insights |
| **Repository** | Persistence |
| **Client** | Outbound iTunes HTTP |
| **Security** | JWT issue/validate, filter chain, CORS |
| **Config** | Datasource URL normalization, cache, properties |

More detail: [`backend/README.md`](./backend/README.md) · [`frontend/README.md`](./frontend/README.md)

---

## Entity choice: Albums

Albums are the focus because they carry the richest analytics-friendly fields from iTunes (`genre`, `releaseDate`, `trackCount`, artwork, artist). Songs skew toward duration-only charts; artists lack release/track distributions.

---

## Tech stack

| Layer | Choice |
|-------|--------|
| Backend | Java 21, Spring Boot 3.4, Security (JWT), Data JPA, Validation, Caffeine |
| Frontend | React 19, Vite, React Router, Axios, Recharts |
| Database | **MySQL** (production) / **H2** (local default) |
| External | [iTunes Search API](https://developer.apple.com/library/archive/documentation/AudioVideo/Conceptual/iTunesSearchAPI/) (no key) |
| Hosting | Vercel + Railway |

**Why MySQL?** Relational library rows, unique `(user_id, apple_catalog_id)`, pagination, and `GROUP BY` analytics. H2 keeps local setup zero-friction.

---

## Features

- JWT register / login  
- Proxied, cached iTunes album search  
- Library CRUD + pagination  
- Analytics charts (donut, bars, line by year, histogram)  
- AI taste summary + recommendations (heuristic, no paid LLM)  
- Debounced search, loading / empty states, responsive UI  

---

## Repository structure

```text
vinyl-vault/
├── README.md                 ← you are here (architecture + overview)
├── docker-compose.yml        ← MySQL + backend
├── render.yaml               ← optional Render blueprint
├── backend/
│   ├── README.md             ← backend architecture & setup
│   ├── .env.example
│   ├── Dockerfile
│   ├── Dockerfile.railway
│   ├── railway.toml
│   ├── pom.xml
│   └── src/main/java/com/musicinsights/
│       ├── controller/
│       ├── service/
│       ├── entity/
│       ├── repository/
│       ├── security/
│       ├── client/
│       ├── config/
│       ├── dto/
│       └── exception/
└── frontend/
    ├── README.md             ← frontend architecture & setup
    ├── .env.example
    ├── vercel.json
    ├── vite.config.js
    └── src/
        ├── api/
        ├── context/
        ├── pages/
        ├── components/
        └── hooks/
```

---

## Data model

```mermaid
erDiagram
  USERS ||--o{ LIBRARY_ALBUMS : owns
  USERS {
    bigint id PK
    string username UK
    string email UK
    string password_hash
    timestamp created_at
  }
  LIBRARY_ALBUMS {
    bigint id PK
    bigint user_id FK
    bigint apple_catalog_id
    string title
    string artist_name
    string genre
    date release_date
    int track_count
    string artwork_url
    int user_rating
    string user_notes
    timestamp created_at
    timestamp updated_at
  }
```

Unique constraint: `(user_id, apple_catalog_id)`.

---

## REST API

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/auth/register` | No | Create account |
| POST | `/api/auth/login` | No | JWT login |
| GET | `/api/health` | No | Liveness |
| GET | `/api/search?query=&type=album&limit=` | Yes | Search albums |
| GET | `/api/library?page=&size=` | Yes | List library |
| POST | `/api/library` | Yes | Save album |
| PUT | `/api/library/{id}` | Yes | Update rating/notes |
| DELETE | `/api/library/{id}` | Yes | Remove |
| GET | `/api/analytics` | Yes | Chart aggregates |
| GET | `/api/insights` | Yes | AI taste summary |

---

## Local setup

**Prerequisites:** JDK 21, Maven 3.9+, Node.js 20+, Docker (optional for MySQL).

### Backend (H2 — fastest)

```bash
cd backend
mvn spring-boot:run
```

http://localhost:8080 · Health: `/api/health`

### Backend (MySQL)

```bash
docker compose up -d db
cd backend
# PowerShell
$env:SPRING_PROFILES_ACTIVE="mysql"
mvn spring-boot:run
```

### Frontend

```bash
cd frontend
cp .env.example .env    # VITE_API_URL=http://localhost:8080
npm install
npm run dev
```

http://localhost:5173

### Full stack (Docker)

```bash
docker compose up --build
```

---

## Deployment

| Piece | Platform | Config |
|-------|----------|--------|
| Frontend | Vercel | `VITE_API_URL=https://api-production-dff7.up.railway.app` |
| Backend | Railway | `SPRING_PROFILES_ACTIVE=mysql` + MySQL plugin vars |
| Database | Railway MySQL | Linked to `api` service |

---

## Trade-offs

| Decision | Trade-off |
|----------|-----------|
| Album-only focus | Narrower scope, better analytics |
| H2 locally / MySQL in prod | Easy demo vs real concurrency |
| JWT in `localStorage` | Simple SPA; watch XSS |
| Heuristic AI insights | No API key cost; less “creative” than an LLM |
| Server-side iTunes proxy + cache | Avoids CORS and rate spikes |

### Good-to-haves included

Unit tests (auth + search) · library pagination · 450ms debounced search · Caffeine iTunes cache
