# AGENTS.md — House Rules

Multi-branch drinks distribution POS. React SPA on Vercel → Spring Boot API on Render → Neon PostgreSQL.
Four branches. Customers order from NAKURU / MOMBASA / KISUMU; Nairobi HQ administers stock and reports.

**Spec:** the assignment brief (REQ-1…REQ-6). **Progress tracker:** `docs/PLAN.md`. When a phase changes
state, update `docs/PLAN.md` in the same commit.

## Layout

```
db/migrations/          dbmate migrations (the ONLY source of schema truth)
db/seed-dev.sql         optional demo data, never applied automatically
pom.xml                 IDE-only Maven aggregator so VS Code imports backend/ (nested poms are ignored)
backend/                Spring Boot 4.2 / Java 27 / Maven wrapper (com.classwork.drinks)
  src/main/java/com/classwork/drinks/
    config/             security, CORS, WebSocket, datasource, Jackson
    domain/             @Entity classes (no Lombok in DTOs)
    repository/         Spring Data JPA interfaces
    service/            transactional business logic
    web/                @RestController + @RestControllerAdvice + DTO records
    realtime/           STOMP publisher + payload records
  src/test/java/...     unit + integration tests
frontend/               Vite + React + TS + Tailwind + shadcn/ui
scratch/                throwaway classwork files, not part of the app
```

## Prerequisites

JDK 27 on PATH, Node 22+, `dbmate` 2.33+, Docker optional. No global Maven — always `backend\mvnw.cmd`.

## Commands

| Task | Command |
| --- | --- |
| Backend tests | `cd backend; .\mvnw.cmd test` |
| One test class | `cd backend; .\mvnw.cmd test -Dtest=OrderServiceTest` |
| Run backend | `cd backend; .\mvnw.cmd spring-boot:run` |
| Package | `cd backend; .\mvnw.cmd -DskipTests package` |
| Migrate dev DB | `dbmate --env-file backend/.env --migrations-dir db/migrations up` |
| Migrate test DB | `$env:DATABASE_URL=$env:DATABASE_URL_TEST; dbmate ... up` |
| New migration | `dbmate new <snake_case_name>` then edit the file |
| Frontend dev | `cd frontend; npm run dev` |
| Frontend tests | `cd frontend; npx vitest run` |
| Full gate | `docs/PLAN.md` → Phase gates |

Tests need `DATABASE_URL_TEST` in `backend/.env`. Integration tests run the migrations with `dbmate`
against that database, then truncate between tests. **Never** run tests against `DATABASE_URL`.

## TDD protocol (non-negotiable)

1. Write the smallest failing test for one behaviour.
2. Run it. **Confirm the failure message is the expected one** (compilation failure counts as red only
   when the production type genuinely doesn't exist yet).
3. Write the minimum production code to go green. No speculative extras.
4. Run the whole suite.
5. Commit: `test(scope): ...` for the red step if it was a separate change, `feat|fix(scope): ...` for green.

No implementation PR without tests. A behaviour that only exists in code and not in a test is not done.

## Backend rules

- `ddl-auto: validate` forever. Schema changes happen only in `db/migrations/*.sql` via dbmate.
- No H2, no in-memory DB, no `@DataJpaTest` against H2. Integration tests hit Postgres.
- Money: `BigDecimal` + `NUMERIC(10,2)`. Never `double`/`float`. `@Column(precision = 10, scale = 2)`.
  Compare with `compareTo`, never `equals`.
- Timestamps: `OffsetDateTime` + `TIMESTAMP WITH TIME ZONE`, stored in UTC.
- Order totals are computed server-side from `drinks.unit_price`. **A client-supplied price or total is a bug.**
- Stock deduction must be atomic in SQL:
  `UPDATE inventory SET quantity = quantity - :qty WHERE branch_id = :b AND drink_id = :d AND quantity >= :qty`
  Zero rows affected → 409 `INSUFFICIENT_STOCK`. Never read-then-write without a row lock.
- `@Transactional` lives on service methods, not controllers or repositories.
- Layers: controller → service → repository. Entities never leave the `web` package; map to DTO records.
- Errors: `@RestControllerAdvice` returning
  `{ "timestamp", "status", "error", "message", "path", "details": [ ... ] }`.
  400 validation, 404 missing resource, 409 conflict/insufficient stock, 401 admin auth.
- Bean validation annotations on request DTOs; `@Valid` in controllers.
- CORS: only `app.cors.allowed-origins` (env `CORS_ALLOWED_ORIGINS`), methods GET/POST/PUT/PATCH/DELETE,
  headers `Authorization, Content-Type`.
- Logging: SLF4J via Lombok `@Slf4j`. No `System.out`.
- Constructor injection only (no field `@Autowired`).
- Lombok is allowed for entities only (`@Getter/@Setter/@NoArgsConstructor`); DTOs are records.
  If JDK 27 breaks Lombok, hand-write accessors and delete the dependency — record the verdict in `docs/PLAN.md`.

## Auth

- Customer surface is open: branches, drinks, inventory reads, customers, orders.
- Admin surface: one account from `ADMIN_USERNAME` / `ADMIN_PASSWORD` (env only, never committed).
  `POST /api/auth/login` verifies the BCrypt password and issues a signed JWT (HS256, `JWT_SECRET`,
  ~8h expiry, claims `sub` + `role=ADMIN`).
- The JWT is delivered as an **HttpOnly cookie** (`admin_token`, `Secure`, `SameSite=None` in production)
  and is also accepted as `Authorization: Bearer <jwt>` for curl/Postman.
- **Never put the token in a query string or path.** Tokens in URLs leak through server logs, proxy logs,
  `Referer` headers and browser history. Cookies + headers only.
- Because auth rides on a cookie, CSRF protection stays **on** for unsafe admin methods using the
  double-submit pattern: `XSRF-TOKEN` cookie + `X-XSRF-TOKEN` header (Axios configured with
  `withCredentials` and `xsrfCookieName`/`xsrfHeaderName`). CORS uses `allowCredentials=true` with
  explicit origins — never `*`.
- Protected: `/api/reports/**`, `GET /api/inventory`, `POST /api/inventory/restock`,
  `/api/auth/me`, `/api/auth/logout`.
- `/admin` in React shows a login gate; a 401 clears local auth state and returns to the gate.
  Logout clears the cookie server-side.
- Cross-site cookie caveat: Vercel (frontend) and Render (backend) are different sites, so the browser
  treats the cookie as third-party. `SameSite=None; Secure` is required, and Safari/ITP + private modes may
  still drop it. If that bites, fall back to keeping the JWT in memory and sending `Authorization: Bearer`.

## Testing rules (backend)

- JUnit 5 + AssertJ + MockMvc. Mockito only where a real collaborator is impossible.
- One happy path + one failure path per endpoint. Assert HTTP status and the error body shape.
- Integration tests share one Spring context; the DB is truncated (`RESTART IDENTITY CASCADE`) before each test.
- Test names describe behaviour: `orderWithQuantityAboveStockReturns409`.
- Concurrency: the oversell test fires parallel transactions through the service, not MockMvc.

## Frontend rules

- TypeScript `strict`, no `any` in app code. Shared API types in `src/types/api.ts` mirror backend DTOs.
- React Query for every server state read/write; query keys from `src/lib/queryKeys.ts`. No `useEffect` fetching.
- Axios instance in `src/lib/api.ts` with base URL from `VITE_API_BASE_URL`; `withCredentials` plus
  `XSRF-TOKEN`/`X-XSRF-TOKEN` (and `withXSRFToken: true`, because Vercel → Render is cross-origin).
  The **fetch** adapter is selected explicitly so MSW can intercept requests in jsdom.
- STOMP client in `src/lib/realtime.ts` using `VITE_WS_URL`; without it, SockJS against the API origin.
  `sockjs-client` needs a `global` shim in Vite.
- Money rendering: `Intl.NumberFormat("en-KE", { style: "currency", currency: "KES" })`.
- Branch selector locks to NAKURU / MOMBASA / KISUMU. NAIROBI appears only in admin views.
- Component tests: Vitest + React Testing Library + MSW. No snapshot tests.

## Contracts

### REST

| Method | Endpoint | Auth |
| --- | --- | --- |
| GET | `/api/branches` | open |
| GET | `/api/drinks` | open |
| GET | `/api/inventory/{branchId}` | open |
| GET | `/api/inventory` | admin |
| POST | `/api/inventory/restock` | admin |
| GET | `/api/customers?phone=` | open |
| POST | `/api/customers` | open |
| POST | `/api/orders` | open |
| GET | `/api/reports/sales-by-branch` | admin |
| GET | `/api/reports/grand-total` | admin |
| GET | `/api/reports/customer-orders` | admin |
| GET | `/api/health` | open |
| POST | `/api/auth/login` | open |
| GET | `/api/auth/me` | admin |
| POST | `/api/auth/logout` | admin |

### WebSocket (`/ws-stock-alerts`, STOMP + SockJS)

- `/topic/reports` after every successful order:
  `{ grandTotal, branchSales: [{ branchName, sales }] }`
- `/topic/alerts` when post-deduction `quantity < min_threshold`:
  `{ branchName, drinkName, remainingQuantity, threshold, alertTimestamp, message }`

## Definition of done (per phase)

- Failing tests were written first and observed failing.
- `cd backend; .\mvnw.cmd test` green; `cd frontend; npm run test -- --run; npm run build` green.
- No secrets, no `*.env` content, no `target/` in git.
- `docs/PLAN.md` status updated.
- Commit made with a conventional message.
