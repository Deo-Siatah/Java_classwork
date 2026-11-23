# Build Plan & Status

Status legend: **DONE** = implemented, tested, committed · **IN PROGRESS** = current phase ·
**REMAINING** = not started. Last updated: **2026-11-23**.

| Phase | Title | Status |
| :--- | :--- | :--- |
| 0 | Toolchain, repo scaffold, house rules | **DONE** |
| 1 | Schema migrations on Neon (dev + test) | **DONE** |
| 2 | Backend test harness (Neon test DB, dbmate, truncation) | **DONE** |
| 3 | Domain entities + repositories | **DONE** |
| 4 | Order processing service (stock deduction, totals, alerts) | **DONE** |
| 5 | REST API + admin auth | REMAINING |
| 6 | WebSocket (STOMP `/topic/reports`, `/topic/alerts`) | REMAINING |
| 7 | Frontend scaffold (Vite, TS, Tailwind, shadcn, clients) | REMAINING |
| 8 | Customer order view `/order` | REMAINING |
| 9 | Admin dashboard `/admin` (auth gate, KPIs, 3 tabs, restock) | REMAINING |
| 10 | Deployment artifacts + docs | REMAINING |

---

## Phase 0 — Toolchain, repo scaffold, house rules — DONE (2026-11-23)

- [x] `git init`, root `.gitignore` (env, target, node_modules, dbmate schema dump)
- [x] Monorepo layout: `backend/`, `frontend/`, `db/migrations/`, `docs/`, `scratch/`
- [x] `Main.java` / `Main.class` moved to `scratch/`
- [x] Spring Boot **4.2.0** generated from Spring Initializr (webmvc, data-jpa, websocket, validation,
      postgresql, lombok, security, actuator) — Maven wrapper only, no global Maven
- [x] **JDK 27 verdict:** Lombok 1.18.48 compiles and Mockito 5.24 mocks on JDK 27 → keep both.
      Cosmetic warnings only (`sun.misc.Unsafe` from Lombok, self-attach from Mockito).
- [x] `AGENTS.md` house rules written
- [x] `opencode.json` (V2): instructions, formatter, watcher ignores, guarded `git push`/`.env` edits,
      commands `/verify`, `/red`, `/green`, `/phase`, `/migrate`
- Note: Initializr's `4.2.0.RELEASE` id is not a Maven version — POM parent is `4.2.0`.

## Phase 1 — Schema migrations — DONE (2026-11-23)

- [x] `20261123120001_init.sql`: branches, drinks, inventory, customers, orders, order_items +
      CHECK constraints, FKs, unique `(branch_id, drink_id)`, indexes on all FK/date/phone columns
- [x] `20261123120002_seed_branches_drinks.sql`: 4 branches, 10 drinks (idempotent)
- [x] `dbmate up` applied to **dev** Neon database — status `[X] [X]`
- [x] `dbmate up` applied to **test** Neon database — status `[X] [X]`
- [x] Down-migrations written for both

## Phase 2 — Backend test harness — DONE (2026-11-23)

- [x] `PostgresUrl` normalizer (`postgresql://` → `jdbc:postgresql://`, userinfo → credentials,
      percent-decoded, `+` preserved, unknown schemes rejected) — 5 unit tests
- [x] `DataSourceConfig` building Hikari from the normalized URL (pool size/timeout from env)
- [x] `application-test.yml` + `test` profile
- [x] `DotEnv` + `TestEnvironment` reading only `DATABASE_URL_TEST`, refusing it if equal to `DATABASE_URL`
- [x] `TestDatabase` runs `dbmate up` against the test DB once per JVM
- [x] `IntegrationTestBase`: `@DynamicPropertySource` URL injection + truncation of
      `order_items, orders, inventory, customers` (branches/drinks are reference data)
- [x] gate: 3 harness tests green against real Neon Postgres

## Phase 3 — Domain entities + repositories — DONE (2026-11-23)

- [x] Entities: `Branch`, `Drink`, `Inventory`, `Customer`, `Order`, `OrderItem` (Lombok getters/setters,
      `NUMERIC(10,2)` ↔ `BigDecimal`, `TIMESTAMPTZ` ↔ `OffsetDateTime`, cascade + orphan removal on items)
- [x] `InventoryRepository`: `findByBranchIdAndDrinkId`, `findAllForBranch`, atomic
      `deductStock` (`quantity >= :quantity`) and `addStock`
- [x] `OrderRepository`: `salesByBranch()` (LEFT JOIN so all 4 branches appear, zeros included),
      `grandTotal()` (`COALESCE(SUM(...), 0)`), customer history, per-branch count
- [x] `BranchSales` projection record
- [x] 19 tests green; Hibernate `ddl-auto: validate` passes against the migrated schema

## Phase 4 — Order processing service — DONE (2026-11-23)

- [x] `PlaceOrderCommand` (customerId, branchId, items[drinkId, quantity]) — deliberately carries **no**
      prices, so a tampered client cannot change what is charged
- [x] `PlacedOrder` result record
- [x] `OrderService.placeOrder` `@Transactional`: validates, resolves customer/branch, merges duplicate
      drink lines, deducts each line atomically, prices from the catalogue, totals server-side, flushes,
      collects low-stock alerts, publishes `OrderPlacedEvent`
- [x] Errors: `InvalidOrderException` (400), `ResourceNotFoundException` (404),
      `InsufficientStockException` carrying branch/drink/requested/available (409)
- [x] `LowStockAlert` + `OrderPlacedEvent` payload records for the realtime layer
- [x] Alerts fire only when the post-deduction balance is **below** `min_threshold`
- [x] Rollback proven: a failing second line leaves the first deduction untouched and no order behind
- [x] Oversell proven: two concurrent orders for the last 3 units — exactly one wins, stock lands on 0
- [x] 12 service tests green (39 total)

## Phase 5 — REST API + admin auth (REMAINING)

Endpoints per `AGENTS.md` (including the added `GET /api/customers`, `POST /api/customers`,
`GET /api/inventory`). Admin auth is **JWT in an HttpOnly cookie**: `POST /api/auth/login` verifies the
env-configured admin against a BCrypt hash, issues an HS256 JWT (`JWT_SECRET`, ~8h) as `admin_token`,
also accepted as `Authorization: Bearer` for curl/Postman. Never in a URL/query string. CSRF stays on via
the double-submit cookie (`XSRF-TOKEN` + `X-XSRF-TOKEN`), CORS `allowCredentials=true` with explicit
origins. Protected: `/api/reports/**`, `GET /api/inventory`, `POST /api/inventory/restock`,
`/api/auth/me`, `/api/auth/logout`. Error contract via `@RestControllerAdvice`. Gate: MockMvc happy +
failure path per endpoint, 401 without a valid cookie/bearer token, 403 on CSRF failures.

## Phase 6 — WebSocket (REMAINING)

STOMP endpoint `/ws-stock-alerts` with SockJS fallback, `/topic/reports` on every order,
`/topic/alerts` on post-deduction `quantity < min_threshold`. Gate: real STOMP client receives both
payload shapes.

## Phase 7 — Frontend scaffold (REMAINING)

Vite + React + TS + Tailwind + shadcn/ui, router (`/order`, `/admin`), Axios instance, React Query,
STOMP client, shared types, Vitest + RTL + MSW. Gate: build + placeholder route tests.

## Phase 8 — Customer order view `/order` (REMAINING)

Branch lock (NAKURU/MOMBASA/KISUMU), customer search/register, catalog with live stock, cart drawer,
checkout, 409 handling. Gate: component tests for cart math and stock-out.

## Phase 9 — Admin dashboard `/admin` (REMAINING)

Login gate (JWT cookie via `POST /api/auth/login`), KPI cards, `/topic/alerts` toasts, tabs: customer
activity, branch breakdown, stock monitor + restock. Gate: tests for auth gate, alert toast, restock mutation.

## Phase 10 — Deployment + docs (REMAINING)

Multi-stage Dockerfile, `render.yaml`, Vercel config, prod CORS/env docs, README with architecture and
demo script.

---

## Decisions log

| Date | Decision |
| :--- | :--- |
| 2026-11-23 | JDK 27 + Spring Boot 4.2 (user choice). Lombok/Mockito verified working. |
| 2026-11-23 | Tests run against the Neon **test branch** (`DATABASE_URL_TEST`), not Testcontainers/H2. |
| 2026-11-23 | Frontend: Vite + React + TypeScript + Tailwind + shadcn/ui. |
| 2026-11-23 | Admin auth: **JWT (HS256) in an HttpOnly cookie** + `Authorization: Bearer` accepted, login endpoint,
      BCrypt-verified env credentials. Replaces the earlier HTTP Basic plan. CSRF double-submit stays on
      because auth is cookie-based. Tokens are never placed in URLs/query strings. |
| 2026-11-23 | Added endpoints the brief implies but omits: `GET /api/inventory` (all branches),
      `GET /api/customers?phone=`, `POST /api/customers`. |
| 2026-11-23 | Deploy artifacts deferred to Phase 10. |
| 2026-11-23 | Spring Boot 4 uses Jackson 3: `spring.jackson.serialization.write-dates-as-timestamps` was removed
      (fails property binding). ISO-8601 is the Jackson 3 default, so the setting was dropped. |
| 2026-11-23 | Branches/drinks are reference data and are never truncated; tests that reprice a drink restore it in
      `@AfterEach`, and money assertions derive from the catalogue price instead of hardcoded seed values. |
| 2026-11-23 | Ordering never pre-checks stock: the conditional `UPDATE ... WHERE quantity >= :qty` *is* the check,
      so concurrent orders cannot oversell. |
