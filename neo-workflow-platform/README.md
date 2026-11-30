# NEO Workflow Platform

A production-oriented monorepo implementing a **Centralized Shared Flowable Workflow
Engine**, a **Better Auth identity layer with a Unified Inbox frontend**, and three
**interdependent dummy Java services** (`claims-backend`, `mandate-backend`,
`procurement-backend`).

The engine owns only Flowable `ACT_*` tables and has zero business-domain entities.
The three services implement their own business state and exchange data purely through
Flowable process variables and external worker topics.

---

## Architecture

```
                         ┌────────────────────────────┐
                         │        apps/web (3000)      │
                         │  Next.js 15 + Better Auth   │
                         │  JWT/JWKS + Unified Inbox   │
                         └──────────────┬─────────────┘
                         Bearer JWT     │  /api/auth/jwks
          ┌──────────────────────────────┼──────────────────────────────┐
          │                             │                               │
          ▼                             ▼                               ▼
┌───────────────────┐        ┌───────────────────┐        ┌───────────────────┐
│ flowable-central  │◄───────│ claims-backend    │        │ mandate/procurement│
│ (8080) Flowable 7 │        │ (8081) Claim+PO   │        │ (8082/8083)       │
│ shared engine     │  start │ worker(claims-    │        │ external workers  │
│ /api/v1/workflows │        │ mark-paid)        │        │                   │
└─────────┬─────────┘        └───────────────────┘        └───────────────────┘
          │  /external-job-api  (basic auth for internal workers)
          │   topics: mandate-budget-lock, procurement-create-po, claims-mark-paid
          ▼
        MySQL 8 (flowable_central_db, claims_db, mandate_db, procurement_db, neo_auth_db)
```

- **User-facing** requests are authenticated with Better Auth JWTs (RS256) validated
  against `http://web:3000/api/auth/jwks`.
- **Worker-facing** requests hit Flowable's `/external-job-api` and authenticate with
  shared HTTP Basic credentials (`flowable-worker`).

---

## Monorepo layout

```
neo-workflow-platform/
├── docker-compose.yml
├── pom.xml                    # Maven parent (Java 21, Spring Boot 3.3, Flowable 7)
├── package.json               # npm workspaces (apps/web, packages/shared-types)
├── Dockerfile.java            # shared multi-stage builder for the 4 Java apps
├── infra/mysql/init-databases.sql
├── packages/
│   ├── workflow-contracts/    # shared Java DTOs, JWT security helpers, topics
│   └── shared-types/          # shared TypeScript interfaces
└── apps/
    ├── web/                   # Next.js 15 + Better Auth + Tailwind + shadcn/ui
    ├── flowable-central/      # port 8080 — shared Flowable engine
    ├── claims-backend/        # port 8081 — claims + external worker
    ├── mandate-backend/       # port 8082 — budget/mandate + external worker
    └── procurement-backend/   # port 8083 — vendor PO + external worker
```

> Note: `init-databases.sql` creates the four business schemas plus `neo_auth_db`,
> which Better Auth uses as its identity store (users, sessions, accounts, JWKS).

---

## Prerequisites

- Docker (with BuildKit / Compose v2)
- Optionally: JDK 21 + Maven 3.9 for local Maven builds, Node 20 for local web runs

---

## 1. Build the Java modules

```bash
mvn clean package
```

This builds `packages/workflow-contracts` and all four Spring Boot apps from the root
POM.

---

## 2. Single-command startup

```bash
docker compose up --build
```

Once healthy:

| Service              | URL                                            |
| -------------------- | ---------------------------------------------- |
| Unified Inbox / web  | http://localhost:3000                          |
| Flowable central     | http://localhost:8080/api/v1/workflows         |
| Claims backend       | http://localhost:8081/api/claims               |
| Mandate backend      | http://localhost:8082/api/mandates             |
| Procurement backend  | http://localhost:8083/api/purchase-orders      |
| MySQL                | localhost:3306 (root / root)                   |

On first boot, the web app runs Better Auth migrations and seeds three users:

| Email                | Role                  | Department |
| -------------------- | --------------------- | ---------- |
| `employee@neo.local` | `ROLE_EMPLOYEE`       | ENGINEERING |
| `finance@neo.local`  | `ROLE_FINANCE_APPROVER` | FINANCE  |
| `director@neo.local` | `ROLE_DIRECTOR`       | EXECUTIVE  |

All seeded users share the password `Password123!`.

`mandate-backend` also seeds an `ENGINEERING` budget of `50000.00`.

---

## 3. End-to-end happy path

1. Open http://localhost:3000 and sign in as `finance@neo.local`.
2. Go to the **Claims** tab and submit a claim (default `CLM-1001`, amount `1500.00`,
   department `ENGINEERING`). This persists the claim as `SUBMITTED` and calls
   Flowable central to start `crossAppProcurementFlow`.
3. Go to the **Unified Inbox** tab. A `financeApprovalTask` is waiting for the
   `ROLE_FINANCE_APPROVER` group. Click **Approve**.
4. The flow advances automatically:
   - `mandate-backend` polls `mandate-budget-lock`, locks `1500.00`, and returns
     `budgetLocked=true` + `mandateRef`.
   - `procurement-backend` polls `procurement-create-po`, creates a `PurchaseOrder`,
     and returns `poNumber`.
   - `claims-backend` polls `claims-mark-paid`, sets the claim to `COMPLETED`, and
     stores the `poNumber`.
5. Verify in the **Claims**, **Mandates**, and **Procurement** tabs, or with:

```bash
curl -s http://localhost:8083/api/purchase-orders
curl -s http://localhost:8082/api/mandates
```

To inspect the live process instance and its audit trail:

```bash
curl -s http://localhost:8080/api/v1/workflows/instances/CLM-1001
```

The response includes `status`, `activeActivityIds`, `activeExternalJobs`, and
`history`.

---

## 4. Outage resilience test

This demonstrates that Flowable central safely parks an external worker job while a
consumer is down, then recovers automatically when it returns.

1. Submit and approve a new claim (`CLM-1002`) as above.
2. Stop the mandate service before its worker can run:

   ```bash
   docker compose stop mandate-backend
   ```

3. Inspect the instance:

   ```bash
   curl -s http://localhost:8080/api/v1/workflows/instances/CLM-1002
   ```

   `status` is `RUNNING`, and `activeExternalJobs` contains an entry whose
   `elementId` is `lockMandateBudgetTask`. The job is held safely by the engine.

4. Bring the mandate service back:

   ```bash
   docker compose start mandate-backend
   ```

5. Within the worker polling interval (configured at `10s`), `mandate-backend`
   acquires `lockMandateBudgetTask`, then the flow automatically proceeds through
   `procurement-create-po` and `claims-mark-paid`. Verify:

   ```bash
   curl -s http://localhost:8080/api/v1/workflows/instances/CLM-1002
   curl -s http://localhost:8083/api/purchase-orders
   ```

---

## Configuration

Key environment variables (all have sensible defaults for Docker):

| Variable                    | Used by         | Default                          |
| --------------------------- | --------------- | -------------------------------- |
| `JWKS_URI`                  | all Java apps   | `http://web:3000/api/auth/jwks`  |
| `FLOWABLE_BASE_URL`         | worker clients  | `http://flowable-central:8080`   |
| `FLOWABLE_WORKER_USERNAME`  | workers + engine| `flowable-worker`                |
| `FLOWABLE_WORKER_PASSWORD`  | workers + engine| `flowable-worker-secret`         |
| `BETTER_AUTH_SECRET`        | web             | dev secret                       |
| `DATABASE_HOST` / `DB_HOST` | web / Java      | `localhost` / `localhost`        |

For a **local (non-Docker) run**, export `JWKS_URI=http://localhost:3000/api/auth/jwks`
and `FLOWABLE_BASE_URL=http://localhost:8080`, and point the DB hosts at `localhost`.

---

## Security notes

- Better Auth uses the `jwt()` plugin with `alg: "RS256"`. Spring resource servers
  fetch the public key from the JWKS endpoint and map the `role` claim into
  `ROLE_*` authorities.
- The three client apps run the official Flowable external worker client
  (`org.flowable.client.spring:flowable-external-worker-spring-boot-starter:1.0.0`,
  which targets Spring Boot 3.x / Jackson 2). Workers use `@FlowableWorker`,
  `AcquiredExternalWorkerJob`, and `WorkerResultBuilder`.
- `mandate-budget-lock` is idempotent: it checks `mandate_ledger.businessKey` and
  applies the balance deduction + ledger insert inside a transaction so retries never
  double-deduct funds.
