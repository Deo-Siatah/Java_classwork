# Fazy Driks POS

Fazy Driks POS is a web based point of sale system for a drinks distributor with four branches: **Nairobi, Nakuru, Mombasa, and Kisumu**. Customers choose a branch, identify themselves by phone number, add available drinks to a cart, and place an order. The admin dashboard shows sales, customer activity, and stock across branches, supports restocking, and receives live stock alerts.

Order prices and totals are calculated by the backend from the drink catalogue. Stock is deducted with a conditional database update, so simultaneous orders cannot sell more than a branch has available. After an order commits, the backend publishes updates over WebSockets.

## Project layout

```text
backend/       Spring Boot REST API, security, order processing, and WebSockets
frontend/      React single page app for customer orders and the admin dashboard
db/migrations/ PostgreSQL schema and seed migrations; schema source of truth
docs/          Project plan and implementation notes
scratch/       Classwork files that are not part of the POS application
```

## Libraries and what they do

| Area | Library | Purpose |
| --- | --- | --- |
| Frontend | React | Builds the order and admin screens from reusable components. |
| Frontend | TypeScript | Adds static types to UI code and API data. |
| Frontend | Vite | Runs the local frontend server and builds the production site. |
| Frontend | React Router | Routes between ordering, admin, and not found pages. |
| Frontend | TanStack Query | Loads and caches server data, runs mutations, and refreshes dashboard data. |
| Frontend | Axios | Sends API requests with credentials and the CSRF header. |
| Frontend | STOMP.js and SockJS | Receive live sales and stock alert messages from the backend. |
| Frontend | Tailwind CSS | Styles responsive layouts and UI states. |
| Frontend | shadcn/ui patterns, Radix Slot, CVA, clsx, tailwind-merge | Provides accessible UI primitives and composable button styles. |
| Frontend | Lucide React | Supplies interface icons. |
| Frontend tests | Vitest, React Testing Library, MSW | Run component and client tests with mocked API responses. |
| Backend | Spring Boot and Spring MVC | Runs the API and maps HTTP requests to controllers. |
| Backend | Spring Data JPA and Hibernate | Maps Java entities to PostgreSQL and performs database operations. |
| Backend | PostgreSQL JDBC driver | Connects the API to PostgreSQL. |
| Backend | Spring Security | Protects admin routes, validates CSRF tokens, and configures CORS. |
| Backend | JJWT | Creates and verifies signed admin JWTs. |
| Backend | Spring WebSocket, STOMP, and SockJS | Publishes order report updates and low stock alerts live. |
| Backend | Bean Validation | Checks incoming request data. |
| Backend | Spring Boot Actuator | Provides the health endpoint used by the host. |
| Backend | Lombok | Reduces boilerplate on JPA entities. DTOs are Java records. |
| Database | dbmate | Applies versioned SQL migrations. Migrations are the only schema source of truth. |

## Run locally

### Requirements

- JDK 27
- Node.js 22 or newer
- dbmate 2.33 or newer
- A PostgreSQL database you can connect to, either local or managed

The backend uses `DATABASE_URL` from the environment. `backend/.env` is read by dbmate and the test harness; Spring Boot does **not** automatically load that file, so set the backend environment variables in the terminal where you start it.

### 1. Clone and configure the database

```powershell
git clone https://github.com/Deo-Siatah/Java_classwork.git
cd Java_classwork
Copy-Item backend/.env.example backend/.env
```

Edit `backend/.env` and set `DATABASE_URL` to your development database. Apply the schema and seed data:

```powershell
dbmate --env-file backend/.env --migrations-dir db/migrations up
```

Use a dedicated demo or development database. Never point tests at `DATABASE_URL`; tests use the separate `DATABASE_URL_TEST` value.

### 2. Start the backend

In the same PowerShell window, set the runtime variables. Use the same URL you put in `backend/.env`:

```powershell
$env:DATABASE_URL = "postgresql://user:password@host/database?sslmode=require"
$env:CORS_ALLOWED_ORIGINS = "http://localhost:5173"
$env:ADMIN_USERNAME = "admin"
$env:ADMIN_PASSWORD = "choose-a-local-password"
$env:JWT_SECRET = "local-only-secret-change-this-to-32-characters-minimum"

Set-Location backend
.\mvnw.cmd spring-boot:run
```

The API runs at `http://localhost:8080`. Check `http://localhost:8080/api/health` for its health response.

### 3. Start the frontend

Open another terminal at the repository root:

```powershell
Set-Location frontend
Copy-Item .env.example .env.local
npm ci
npm run dev
```

Open `http://localhost:5173`. The example frontend environment points to the local API. Sign in at `/admin` with the local `ADMIN_USERNAME` and `ADMIN_PASSWORD` values.

### Shared local demo over Wi-Fi

For a group demo, run **one** backend and frontend and have everyone use that computer’s network address. Configure `VITE_API_BASE_URL` in `frontend/.env.local` as `http://<host-lan-ip>:8080`, set the backend’s `CORS_ALLOWED_ORIGINS` to `http://<host-lan-ip>:5173`, then start Vite with:

```powershell
npm run dev -- --host 0.0.0.0
```

Allow ports 5173 and 8080 through the host computer’s firewall if prompted. Each friend running their own clone has a separate local app connection; for shared live orders, everyone must use the same app host and database.

## Tests and build

```powershell
# Backend tests use DATABASE_URL_TEST, never DATABASE_URL
Set-Location backend
.\mvnw.cmd test

# Frontend tests and production build
Set-Location ..\frontend
npx vitest run
npm run build
```

Backend integration tests apply migrations to the test database and clear transactional data between tests. Keep `DATABASE_URL_TEST` pointed at a separate test database.

## Deploy

- **Backend:** `render.yaml` describes the Render Docker service. Set `DATABASE_URL`, `CORS_ALLOWED_ORIGINS`, `ADMIN_USERNAME`, `ADMIN_PASSWORD`, and a strong `JWT_SECRET` in Render. Production cookies require `COOKIE_SECURE=true` and `COOKIE_SAME_SITE=None`. Apply migrations to the production database before the service handles orders. The health check is `/api/health`.
- **Frontend:** `frontend/vercel.json` configures the Vite build and SPA routes. Set Vercel’s project root to `frontend` and `VITE_API_BASE_URL` to the Render API origin, with no `/api` suffix. Set `CORS_ALLOWED_ORIGINS` on Render to the exact Vercel site origin.

Do not commit `.env` files, database URLs, admin passwords, or JWT secrets.
