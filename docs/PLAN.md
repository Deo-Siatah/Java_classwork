# Build Plan & Status

Status legend: **DONE** = implemented, tested, committed · **IN PROGRESS** = current phase ·
**REMAINING** = not started. Last updated: **2026-11-25**.

| Phase | Title | Status |
| :--- | :--- | :--- |
| 0 | Toolchain, repo scaffold, house rules | **DONE** |
| 1 | Schema migrations on Neon (dev + test) | **DONE** |
| 2 | Backend test harness (Neon test DB, dbmate, truncation) | **DONE** |
| 3 | Domain entities + repositories | **DONE** |
| 4 | Order processing service (stock deduction, totals, alerts) | **DONE** |
| 5 | REST API + admin auth | **DONE** |
| 6 | WebSocket (STOMP `/topic/reports`, `/topic/alerts`) | **DONE** |
| 7 | Frontend scaffold (Vite, TS, Tailwind, shadcn, clients) | **DONE** |
| 8 | Customer order view `/order` | **DONE** |
| 9 | Admin dashboard `/admin` (auth gate, KPIs, 3 tabs, restock) | **DONE** |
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
- [x] `20261126120003_seed_inventory.sql` (2026-11-26): opening stock for every branch × drink pair.
      Without it `inventory` was empty, so the catalogue rendered nothing and restock returned 404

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

## Phase 5 — REST API + admin auth — DONE (2026-11-24)

- [x] `SecurityConfig`: stateless chain, cookie JWT filter, CSRF double-submit repo, JSON 401/403 handlers,
      explicit-origin CORS with credentials (rejects `*`), route table per `AGENTS.md`
- [x] `JwtService` / `JwtAuthFilter` / `AuthService` / `AuthCookieFactory` / `AuthController` — HS256 via
      JJWT 0.12.6, HttpOnly `admin_token` cookie (`Secure`/`SameSite` from env), bearer also accepted
- [x] `POST /api/auth/login` (open, BCrypt check, 401 envelope without `WWW-Authenticate`),
      `GET /api/auth/me`, `POST /api/auth/logout` (clears cookie)
- [x] Controllers + services: `Catalog` (branches, drinks, per-branch inventory), `Customer`
      (search by phone, register with duplicate 409), `Order` (201 with receipt lines), `InventoryAdmin`
      (all-branch stock, restock), `Report` (sales-by-branch, grand-total, customer-orders), `Health`
- [x] DTO records for every response/request; entities stay inside the service layer
- [x] `@RestControllerAdvice` error envelope for 400 validation/malformed JSON, 404, 409 stock/duplicate,
      401 admin, 500 fallback; security filters emit the same shape
- [x] CSRF enforced on admin mutations only (login and the open customer/order POSTs are exempt because
      they carry no admin cookie); a cookie-authenticated restock without `X-XSRF-TOKEN` is 403
- [x] `CsrfErrorBodyFilter` replaces Spring Security 7's bodyless 403 with the standard envelope, since
      `CsrfConfigurer` no longer exposes the filter's denied handler
- [x] 38 API tests green; full suite **77/77 green**

## Phase 6 — WebSocket — DONE (2026-11-25)

- [x] `WebSocketConfig`: `@EnableWebSocketMessageBroker`, simple broker `/topic`, app prefix `/app`, and
      **two** endpoint registrations on `/ws-stock-alerts` — bare (native `ws://`) plus `.withSockJS()` —
      both restricted to the `app.cors.allowed-origins` list
- [x] `SalesUpdate(BigDecimal grandTotal, List<BranchSales> branchSales)` payload for `/topic/reports`
- [x] `RealtimePublisher`: `@TransactionalEventListener(AFTER_COMMIT)` on `OrderPlacedEvent` sends the
      report snapshot to `/topic/reports` and each `LowStockAlert` to `/topic/alerts`
- [x] `RealtimeTestBase`: `RANDOM_PORT` Spring context, test-DB `@DynamicPropertySource`, truncation per
      test, native + SockJS `WebSocketStompClient` factories with a shared task scheduler, probe-echo
      subscription barrier
- [x] `StockRealtimeTopicTest` against a real broker: reports over native WebSocket, alerts over SockJS,
      and reports still flowing when nothing is below threshold
- [x] Full suite **80/80 green**

## Phase 7 — Frontend scaffold — DONE (2026-11-25)

- [x] Vite 8 + React 19 + TypeScript 7 (`strict`, no `any`), `@` → `src` alias, `tsc --noEmit` in the build
- [x] Tailwind 4 through `@tailwindcss/vite` (no `tailwind.config.js`) with shadcn CSS-variable theme;
      `components.json`, `cn()` helper, `Button` (cva + Slot) and `Card` primitives
- [x] Router (`/` → `/order`, `/order`, `/admin`, `*` → not found) with a shared header nav
- [x] `src/types/api.ts` mirroring every backend DTO plus the two STOMP payloads
- [x] `lib/api.ts` — Axios with `VITE_API_BASE_URL`, cookies, `XSRF-TOKEN`/`X-XSRF-TOKEN`, fetch adapter
- [x] `lib/queryKeys.ts` key factory; `lib/money.ts` KES formatter; `lib/realtime.ts` STOMP client
      (native `VITE_WS_URL` or SockJS fallback)
- [x] Vitest + RTL + jest-dom + MSW 3 harness (`test/setup.ts`, `test/server.ts`, `renderWithProviders`)
- [x] 13 tests green; `npm run build` green; red step observed first (four suites, unresolved modules)

## Phase 8 — Customer order view `/order` — DONE (2026-11-25)

- [x] `features/order/cart.ts` — pure cart model: merge duplicates, clamp to branch stock, drop lines at
      zero, total in **cents** so `3 × 49.99 + 0.02` is exactly `149.99`
- [x] `features/order/hooks.ts` — `useBranches` (filtered to NAKURU/MOMBASA/KISUMU), `useBranchInventory`,
      `useCustomerLookup` (404 → `null`, not an error), `useRegisterCustomer`, `usePlaceOrder`
- [x] Branch lock: only the three customer branches render; changing branch clears the cart because stock
      differs per branch
- [x] Customer step: search by phone, register first-time buyers, then "Ordering for …"
- [x] Catalogue with live stock, per-unit KES price, sold-out rows disabled
- [x] Cart with ±/remove, per-line subtotal, total, and a checkout button gated on customer + lines
- [x] Checkout posts only `customerId`, `branchId` and `{drinkId, quantity}` — no client price ever leaves
      the browser (asserted on the request body)
- [x] 409 shows the server message in `role="alert"`, keeps the cart, and refreshes branch stock
      (`onSettled` invalidation), so a lost race cannot leave stale quantities on screen
- [x] Receipt card with server total and line subtotals
- [x] 13 new tests (7 cart, 6 page); frontend suite **26/26 green**; `npm run build` green; red observed first

## Phase 9 — Admin dashboard `/admin` — DONE (2026-11-26)

- [x] `features/admin/hooks.ts` — session probe (`401 → null`), login, logout, grand total, sales by
      branch, customer orders, all-branch stock, all branches (Nairobi included), drinks, restock
- [x] Login gate: the dashboard never renders before `GET /api/auth/me` answers; a 401 shows
      "Admin sign-in"; signing in stores the session in the query cache and reveals the KPIs
- [x] Sign-out clears the local session even if the request fails, so a dead cookie cannot strand the UI
- [x] KPI card with the formatted grand total; **Branch breakdown** lists all four branches including
      branches with zero sales
- [x] **Customer activity** table (customer, phone, branch, amount) driven by
      `GET /api/reports/customer-orders`
- [x] **Stock monitor**: all-branch table, below-threshold rows flagged, restock form posting
      `{branchId, drinkId, quantity}` and refetching stock plus reports
- [x] `/topic/alerts` via `useStockAlerts`: toasts with drink, branch, remaining quantity and threshold,
      dismissable, and each alert invalidates the stock/report queries — the socket is built once and the
      callback lives in a ref, so re-renders never reconnect
- [x] 6 admin tests (gate, sign-in, alert toast, restock, tabs, sign-out); frontend suite **32/32 green**
      on three consecutive runs; `npm run build` green; red observed first
- [x] Test harness hardened for this machine: single Vitest worker, 5 s Testing Library async timeout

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
| 2026-11-24 | JWT uses JJWT 0.12.6 (`jjwt-api`/`impl`/`jackson`). Secret must be ≥32 bytes or startup fails. |
| 2026-11-24 | CSRF applies only to admin mutations. The open customer/order POSTs carry no admin cookie, so
      requiring `X-XSRF-TOKEN` there would break the public SPA without protecting anything. |
| 2026-11-24 | Spring Security 7's `CsrfConfigurer` no longer exposes the filter's denied handler, so
      `CsrfErrorBodyFilter` wraps `sendError(403)` and writes the standard error envelope instead. |
| 2026-11-24 | Added a root `pom.xml` aggregator (`pom` packaging, module `backend`) because vscode-java's Maven
      importer only checks the workspace root for `pom.xml`; without it the monorepo became an "invisible
      project" with a bare JRE classpath and thousands of false errors. Builds still use `backend\mvnw.cmd`. |
| 2026-11-25 | `/ws-stock-alerts` is registered **twice**: once bare for native WebSocket clients and once
      `.withSockJS()`. A single SockJS-only registration answers the raw `ws://` upgrade with 400. |
| 2026-11-25 | Realtime publishing is a `@TransactionalEventListener(AFTER_COMMIT)`, so a rolled-back order can
      never broadcast a total the database rejected. |
| 2026-11-25 | The simple broker does not send `RECEIPT` frames for `SUBSCRIBE`, so tests synchronise with a
      probe `SEND` on the same session (frames from one session are processed in order). |
| 2026-11-25 | `JsonPath.read` is generic: `String.valueOf(JsonPath.read(...))` silently infers `char[]` and
      throws `ClassCastException`. Bind the result to `Object` first. |
| 2026-11-25 | Frontend stack pinned by what npm resolved: Vite 8, React 19, TypeScript 7, Tailwind 4,
      Vitest 5, MSW 3, React Router 7, React Query 5. |
| 2026-11-25 | Axios uses the **fetch** adapter: a probe test proved MSW 3 intercepts `fetch` but not
      jsdom's `XMLHttpRequest`, so the default XHR adapter would leave every component test unmocked. |
| 2026-11-25 | `withXSRFToken: true` on the Axios instance. Axios withholds the CSRF header on cross-origin
      requests by default, which would break the deployed Vercel → Render double-submit flow. |
| 2026-11-25 | TypeScript 7 removed `baseUrl`; the `@/*` alias uses relative `paths` (`./src/*`). |
| 2026-11-25 | MSW 3 renamed `listen({ onUnhandledRequest })` to `listen({ onUnhandledFrame })`. |
| 2026-11-25 | Tailwind 4 via `@tailwindcss/vite` and CSS variables — no `tailwind.config.js`. shadcn
      primitives (`button`, `card`) are vendored copies rather than CLI output, so installs stay deterministic. |
| 2026-11-25 | Cart math rounds to cents before summing. The UI total is advisory only: the server still
      prices and totals every order from `drinks.unit_price`. |
| 2026-11-25 | `formatMoney` emits a non-breaking space (U+00A0) after `Ksh`. Testing Library normalizes the
      DOM text but not the query string, so money assertions use patterns like `/371\.00/`. |
| 2026-11-25 | Branch changes clear the cart: stock is per branch, and carrying quantities across would show
      availability that does not exist. |
| 2026-11-25 | A 404 from `GET /api/customers?phone=` is a normal "not registered" answer, so the query
      maps it to `null` instead of entering an error state. |
| 2026-11-26 | Admin session probe maps 401 to `null` (same trick as the customer lookup). Login and logout
      write the query cache directly; logout also clears locally when the request fails. |
| 2026-11-26 | `useStockAlerts` builds the STOMP client once and keeps the callback in a ref. Rebuilding on
      every render would reconnect on each keystroke; a malformed frame is swallowed rather than thrown. |
| 2026-11-26 | Admin reuses `queryKeys.branches` for the unfiltered list while the customer page filters via
      `select` — React Query caches the raw response, so `select` is per-observer and costs no extra request. |
| 2026-11-26 | Vitest runs with `fileParallelism: false` / `maxWorkers: 1`: seven parallel jsdom workers
      aborted the process (exit 134 / 0xC0000409) when free RAM fell under ~0.3 GB. |
| 2026-11-26 | Testing Library async timeout raised to 5 s; on a starved box the 1 s default produced
      intermittent "unable to find" failures that were pure scheduling noise. |
| 2026-11-26 | Tests await each rendered button individually — the MutationObserver can fire between DOM
      appends of a list, so `findByRole` on the first item followed by `getByRole` on the rest races. |
| 2026-11-26 | Opening stock lives in a migration (`20261126120003_seed_inventory.sql`, 4 branches × 10
      drinks, 12–59 units, threshold 10, `ON CONFLICT DO NOTHING`). The first two migrations seeded only
      reference data, so `inventory` was empty: the catalogue showed nothing and `POST
      /api/inventory/restock` matched zero rows and answered 404. Tests truncate `inventory` before each
      test, so the seed cannot leak into assertions. |
| 2026-11-26 | The **test** Neon branch rejects its stored credentials (`password authentication failed for
      user 'neondb_owner'` over both lib/pq and JDBC), so `DATABASE_URL_TEST` must be refreshed from the
      Neon console before `dbmate up` / `mvnw test` can run again. Dev credentials are unaffected. |
