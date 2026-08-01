# VinylVault — Frontend

React + Vite single-page app for VinylVault.

| | |
|--|--|
| **Live app** | https://vinyl-vault-chi.vercel.app |
| **Full-stack docs** | [../README.md](../README.md) |

---

## Architecture

### Component tree

```mermaid
flowchart TB
  main[main.jsx] --> router[BrowserRouter]
  router --> auth[AuthProvider]
  auth --> app[App.jsx routes]
  app --> layout[Layout]
  app --> login[LoginPage]
  app --> register[RegisterPage]
  layout --> search[SearchPage]
  layout --> library[LibraryPage]
  layout --> analytics[AnalyticsPage]
```

### Client data flow

```mermaid
flowchart LR
  Page[Page component] --> Hook[useAuth / useDebounce]
  Page --> API[api/client.js Axios]
  Hook --> Ctx[AuthContext<br/>localStorage token]
  API -->|Bearer JWT| BE[Spring Boot API]
  API -->|401| Ctx
```

### Route → API map

```mermaid
flowchart LR
  subgraph Pages
    L[Login / Register]
    S[Search]
    Lib[Library]
    A[Analytics]
  end
  subgraph API
    Auth["/api/auth/*"]
    Search["/api/search"]
    Library["/api/library"]
    Charts["/api/analytics + /api/insights"]
  end
  L --> Auth
  S --> Search
  S --> Library
  Lib --> Library
  A --> Charts
```

| Concern | Implementation |
|---------|----------------|
| Routing | React Router (`App.jsx`) |
| Auth state | `AuthContext` + `localStorage` |
| HTTP | Axios instance with request/response interceptors |
| Search UX | `useDebounce` 450ms |
| Charts | Recharts on Analytics page |
| Empty/loading | `components/States.jsx` |

---

## Directory tree

```text
frontend/
├── README.md
├── .env.example
├── index.html
├── package.json
├── vite.config.js       # proxy /api → localhost:8080
├── vercel.json          # SPA fallback rewrites
├── public/
└── src/
    ├── main.jsx
    ├── App.jsx
    ├── index.css
    ├── api/client.js
    ├── context/AuthContext.jsx
    ├── hooks/useDebounce.js
    ├── components/
    │   ├── Layout.jsx
    │   └── States.jsx
    └── pages/
        ├── SearchPage.jsx
        ├── LibraryPage.jsx
        ├── AnalyticsPage.jsx
        ├── LoginPage.jsx
        └── RegisterPage.jsx
```

---

## Routes

| Path | Page | Guard |
|------|------|--------|
| `/login`, `/register` | Auth | Public |
| `/`, `/search` | Search + save | JWT |
| `/library` | CRUD library | JWT |
| `/analytics` | Charts + AI insights | JWT |

---

## Quick start

```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```

http://localhost:5173

### Env

```env
# Talk directly to Spring Boot
VITE_API_URL=http://localhost:8080

# Or empty → use Vite /api proxy in vite.config.js
# VITE_API_URL=
```

| Variable | Build-time | Meaning |
|----------|------------|---------|
| `VITE_API_URL` | **Yes** | Backend origin (no trailing slash) |

Production (Vercel):

```env
VITE_API_URL=https://api-production-dff7.up.railway.app
```

Redeploy after changing any `VITE_*` variable.

---

## Scripts

```bash
npm run dev
npm run build
npm run preview
```

---

## Deployment (Vercel)

| Item | Value |
|------|--------|
| URL | https://vinyl-vault-chi.vercel.app |
| Config | `vercel.json` SPA rewrites |
| Env | `VITE_API_URL` → Railway API |

```bash
npx vercel --prod
```

---

## Notes

- JWT keys: `localStorage.token`, `localStorage.username`
- 401 → clear session → redirect `/login`
- Backend CORS must allow the Vercel origin
