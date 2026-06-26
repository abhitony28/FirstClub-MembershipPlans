# Membership Program — Design Notes & Interview Prep

> Companion doc for the follow-up discussion. Part 1 recaps the architecture, Part 2 is
> anticipated follow-up Q&A (concurrency is the deepest section), Part 3 is a full design
> for the **optional "Membership Benefits"** requirement that was intentionally left
> unimplemented, and Part 4 is a rapid-fire cheat sheet.

---

## Table of contents
1. [Architecture recap](#1-architecture-recap)
2. [Follow-up questions & answers](#2-follow-up-questions--answers)
   - [2.1 Concurrency (deep dive)](#21-concurrency-deep-dive)
   - [2.2 Persistence & transactions](#22-persistence--transactions)
   - [2.3 Extensibility & patterns](#23-extensibility--patterns)
   - [2.4 Tier progression model](#24-tier-progression-model)
   - [2.5 Lifecycle & business rules](#25-lifecycle--business-rules)
   - [2.6 API design](#26-api-design)
   - [2.7 Testing](#27-testing)
   - [2.8 Scale & production-readiness](#28-scale--production-readiness)
3. [Optional requirement: Membership Benefits — full design](#3-optional-requirement-membership-benefits--full-design)
4. [Rapid-fire cheat sheet](#4-rapid-fire-cheat-sheet)
5. [Known gaps & roadmap](#5-known-gaps--roadmap)

---

## 1. Architecture recap

**Layers:** `Controller` → `Service` → `Repository` (in-memory). DTOs at the edges, domain
models internal, enums for `Tier`/`Plan`/`SubscriptionAction`.

**Key abstractions:**
- `TierCriteria` (interface) — a single qualification rule (Strategy pattern). Implementations:
  `OrderCountTierCriteria`, `MonthlyOrderValueTierCriteria`.
- `Qualifier` — AND-composes a list of `TierCriteria` for one tier.
- `TierQualifierFactory` — Spring bean; builds one `Qualifier` per tier from
  `TierCriteriaProperties` (externalised `tier.criteria.*` config).
- `TierEvaluationContext` — immutable snapshot of the user signals a criterion reads.

**Why these choices:**
- **In-memory repos (`ConcurrentHashMap` + `AtomicInteger`)** — keeps the demo runnable with
  no DB; JPA/DataSource autoconfig is explicitly excluded in `MembershipApplication`.
- **Strategy + Factory for tiers** — adding a tier or a criterion is open/closed (no edits to
  existing logic).
- **Config-driven thresholds** — tiers are tunable without a redeploy.

**Core flows:** get eligible plans → subscribe (plan+tier) → modify (upgrade/downgrade) →
cancel → track current/expiry → history.

---

## 2. Follow-up questions & answers

### 2.1 Concurrency (deep dive)

> The prompt explicitly says *"bonus for thinking around concurrency."* Expect this to be
> pushed hard. The headline: **`ConcurrentHashMap` makes each individual map operation
> atomic, but every state transition here is a multi-step *check-then-act* that spans several
> operations — so the business invariants are NOT protected.**

#### Race 1 — Double subscribe (TOCTOU / check-then-act) ⚠️ most important

```mermaid
sequenceDiagram
    participant T1 as Thread 1 (POST subscribe)
    participant T2 as Thread 2 (POST subscribe)
    participant R as UserSubscriptionRepository
    T1->>R: findActiveByUserId(7) → empty
    T2->>R: findActiveByUserId(7) → empty
    T1->>R: save(new active sub A)
    T2->>R: save(new active sub B)
    Note over R: User 7 now has TWO active subscriptions ❌
```

The `findActiveByUserId(...).ifPresent(throw)` check and the `save(...)` are two separate
operations. Two requests (double-click, client retry, two devices) interleave between them.

**Fixes, cheapest → most robust:**

1. **Per-user lock** (single JVM). Serialize the whole transition for one user:
   ```java
   private final ConcurrentMap<Integer, ReentrantLock> userLocks = new ConcurrentHashMap<>();

   private <T> T withUserLock(Integer userId, Supplier<T> body) {
       ReentrantLock lock = userLocks.computeIfAbsent(userId, k -> new ReentrantLock());
       lock.lock();
       try { return body.get(); } finally { lock.unlock(); }
   }
   // subscribe/modify/cancel run inside withUserLock(userId, () -> {...})
   ```
   *Pros:* trivial, no infra. *Cons:* one JVM only; lock map grows unbounded (mitigate with a
   bounded/striped lock — e.g. Guava `Striped<Lock>` — so N locks cover all users); coarse.

2. **Push the invariant into the data structure** — keep `Map<userId, activeSubscriptionId>`
   and insert with `putIfAbsent`/`compute` so "one active sub per user" is enforced atomically
   by the map itself, not by a check.

3. **Optimistic locking** (best when moving to a DB) — version column + compare-and-set:
   ```java
   subscriptions.computeIfPresent(id, (k, cur) -> {
       if (cur.getVersion() != expectedVersion) throw new OptimisticLockException();
       updated.setVersion(expectedVersion + 1);
       return updated;
   });
   ```

4. **DB constraint (the real answer for production / multiple instances):**
   ```sql
   -- Postgres partial unique index: at most one ACTIVE row per user
   CREATE UNIQUE INDEX uq_active_sub_per_user
     ON user_subscription (user_id) WHERE status = 'ACTIVE';
   ```
   The database enforces it regardless of how many app instances race. App-level locks
   **do not** survive horizontal scaling.

5. **Idempotency key** on subscribe (client-supplied `Idempotency-Key` header) so a retried
   request returns the original result instead of creating a duplicate.

#### Race 2 — Lost update on modify (read-modify-write)
Two concurrent `PUT` modifies both read the same `UserSubscription`, both mutate, both save →
last writer wins; one change silently lost. **Fix:** optimistic version CAS, or per-user lock.

#### Race 3 — cancel vs modify
One thread cancels while another modifies. Final state can be a "cancelled" subscription that
also got re-planned, or the modify overwrites the cancel. **Fix:** serialize per user **and**
add a state machine that rejects illegal transitions (e.g. can't modify a `CANCELLED` sub).

#### Race 4 — Mutable shared entity / visibility (subtle)
`findActiveByUserId` returns the **live object reference stored in the map**. The service
mutates it in place (`setExpiredAt`, `setSubscriptionPlanId`) *before* `save`, so another
thread reading concurrently can observe a **half-updated** object (torn read). `ConcurrentHashMap`
guarantees safe publication of the *reference*, not isolation of *field mutations*.
**Fix:** return defensive copies (immutable snapshots) and replace the whole entry atomically
(`map.replace(id, expected, newImmutableCopy)`).

#### Race 5 — Non-atomic multi-write (no transaction)
`modify`/`subscribe` do `save(subscription)` then `save(history)`. If the second fails, the
first is already applied → state changed with no audit record. In-memory has no transactions.
**Fix:** wrap in a DB `@Transactional`, or use a transactional outbox for the history/event.

#### Things that ARE already safe
- `AtomicInteger` ID generation — atomic.
- `TierQualifierFactory` builds its `EnumMap` once in the constructor and only reads after →
  effectively immutable, safe to share across threads.
- CHM iteration in `findActiveByUserId` is weakly-consistent (no `ConcurrentModificationException`).

#### Talking points to volunteer
- **Thread-safe collection ≠ thread-safe operation.** The bug class here is compound actions.
- **Pessimistic vs optimistic:** locks favor high-contention/short critical sections;
  optimistic (version CAS + retry) favors low contention and scales better.
- **Single-node vs distributed:** in-JVM locks break under horizontal scaling → need a DB
  unique constraint or a distributed lock (Redis Redlock / ZooKeeper). Prefer the constraint.
- **Isolation levels:** with a DB, `READ_COMMITTED` + the unique index handles double-subscribe;
  `SELECT ... FOR UPDATE` for pessimistic modify; `SERIALIZABLE` only if truly needed (cost).

#### How I'd demonstrate it
```java
int threads = 20;
var pool = Executors.newFixedThreadPool(threads);
var start = new CountDownLatch(1);
var created = new AtomicInteger();
for (int i = 0; i < threads; i++) pool.submit(() -> {
    start.await();
    try { service.subscribe(7, req); created.incrementAndGet(); }
    catch (ActiveSubscriptionExistsException ignored) { }
    return null;
});
start.countDown();           // release all at once
// EXPECT created.get() == 1 ; today it can be > 1
```

---

### 2.2 Persistence & transactions
- **Current:** in-memory maps → no durability (data lost on restart), no transactions, no
  cross-instance sharing. `DataInitialiser` re-seeds on each boot.
- **Migration path:** swap repos for **Spring Data JPA + Postgres** (H2 for tests). Gives
  transactions, optimistic locking (`@Version`), unique constraints, and query derivation for
  free. The repository interfaces barely change because the service depends on repo methods,
  not on the storage.
- **Why excluded now:** deliberate — keeps the assignment runnable with zero infra.

### 2.3 Extensibility & patterns
- **Add a new criterion (e.g. the unimplemented cohort rule):**
  ```java
  public class CohortTierCriteria implements TierCriteria {
      private final Set<String> requiredCohorts;
      public CohortTierCriteria(Set<String> requiredCohorts) { this.requiredCohorts = requiredCohorts; }
      public String getName() { return "COHORT"; }
      public boolean isSatisfiedForTier(TierEvaluationContext ctx) {
          return ctx.getCohorts().stream().anyMatch(requiredCohorts::contains);
      }
  }
  ```
  Then add `cohorts` to `TierCriteriaProperties.Thresholds` and one line in
  `TierQualifierFactory.buildQualifier(...)`. No change to `Qualifier`, services, or controllers
  → open/closed.
- **Add a new tier:** add the enum constant + a `tier.criteria.<tier>.*` block. The factory
  loops `Tier.values()` so it's picked up automatically.
- **`Qualifier` semantics:** currently AND (all criteria must pass). Could generalize to
  AND/OR/weighted by making `Qualifier` itself a composite strategy.

### 2.4 Tier progression model
- **Current interpretation:** tier is an attribute of the *plan the user buys*, gated by a
  `Qualifier`. The user picks plan+tier and must qualify.
- **Problem statement implies automatic progression** ("users move through tiers based on
  criteria"). A stronger design **decouples earned tier from purchased plan**:
  - An event/listener on order-placed (or a nightly batch) recomputes the user's tier and
    snapshots it (`User.currentTier` + effective date).
  - Benefits/eligibility read the snapshot, not live counts → stable and auditable.
  - Avoids recomputing on every request and gives a tier history.
- Be ready to argue both: the current model is simpler and deterministic; the event-driven
  model matches the spec's "move through tiers" wording.

### 2.5 Lifecycle & business rules
- **Expiry:** nothing actively expires subscriptions; `findActiveByUserId` infers active from
  `expiredAt`. A scheduled sweeper (or status transition on read) would make state explicit.
- **Proration:** `modify` resets `expiredAt` to a full new term — simple but commercially
  wrong (free term on upgrade, lost time on downgrade). Real systems prorate / credit.
- **Renewal / auto-renew, grace periods, dunning, refunds** — all future scope.
- **Audit:** history now records `SUBSCRIBED`, `CANCELLED`, and modify up/downgrades.

### 2.6 API design
- **Versioning:** URI-based `/api/v1/...` via the shared `ApiVersion.V1` constant (a future v2
  is one line, side-by-side). Alternatives: header (`X-API-Version`) or media-type
  (`Accept: application/vnd.firstclub.v1+json`) — cleaner URLs, harder to test by hand.
- **Validation:** `jakarta.validation` (`@NotNull` + `@Valid`) with a `@RestControllerAdvice`
  that maps `MethodArgumentNotValidException` → 400 and a fallback `Exception` → 500 (no
  whitelabel leak).
  - *Nuance to mention:* a blanket `@ExceptionHandler(Exception.class)` can also swallow
    framework exceptions (405/415) into 500. For full correctness, extend
    `ResponseEntityExceptionHandler` so framework status codes are preserved.
- **DTOs at the boundary:** responses use `SubscriptionPlanResponse` / `SubscriptionHistoryResponse`
  records — internal models never leak.
- **Next:** idempotency keys on subscribe/modify, pagination on history, RFC-7807
  `application/problem+json` error bodies, auth on the admin plan-CRUD endpoints.

### 2.7 Testing
- **Unit:** qualifiers (boundary thresholds), `resolveModifyAction` (up/down/tier vs plan),
  service flows with mocked repos.
- **Concurrency:** `ExecutorService` + `CountDownLatch` race tests (see §2.1) asserting the
  one-active-subscription invariant.
- **Web slice:** `@WebMvcTest` for validation/status-code mapping.
- **Integration:** `@SpringBootTest` once a real datasource is wired (Testcontainers Postgres).

### 2.8 Scale & production-readiness
- **Statelessness:** services are stateless → scale horizontally, *but* in-JVM locks won't hold
  across instances → enforce invariants in the DB.
- **Caching:** plans/benefits change rarely → cache with explicit invalidation on admin edits.
- **Observability:** structured logging, metrics (subscribe/cancel counts, conversion), tracing.
- **Security:** authn/authz; the admin `POST/PUT/DELETE /subscription` endpoints are currently open.
- **Payments:** integrate a gateway with idempotent charge + webhook reconciliation; model
  subscribe→pay→activate as a saga so a failed payment never leaves an active sub.

---

## 3. Optional requirement: Membership Benefits — full design

> The PDF's section 2 (optional): free delivery, extra X% discount on selected
> items/categories, exclusive deals/early access, priority support — **each tier unlocks
> perks, and it "should be configurable."** Below is a design that mirrors the existing
> `TierCriteria` Strategy pattern for consistency.

### 3.1 Requirements → design drivers
| Requirement | Implication |
|---|---|
| Different benefit *kinds* with different params | Polymorphic benefit types (Strategy) |
| Each tier unlocks different/greater perks | Benefit ↔ Tier mapping with per-tier params |
| "Configurable" | Data-driven (DB-backed, admin-editable) + cache |
| Applied during checkout | A checkout-time evaluation entry point |

### 3.2 Domain model

```mermaid
classDiagram
    class BenefitType {
        <<enum>>
        FREE_DELIVERY
        PERCENTAGE_DISCOUNT
        EXCLUSIVE_DEALS
        EARLY_ACCESS
        PRIORITY_SUPPORT
    }
    class Benefit {
        +Long id
        +BenefitType type
        +String description
        +boolean active
    }
    class TierBenefit {
        +Tier tier
        +Long benefitId
        +Map~String,String~ params
    }
    class BenefitStrategy {
        <<interface>>
        +BenefitType type()
        +AppliedBenefit apply(CheckoutContext ctx, Map params)
    }
    class FreeDeliveryStrategy
    class PercentageDiscountStrategy
    class PrioritySupportStrategy
    BenefitStrategy <|.. FreeDeliveryStrategy
    BenefitStrategy <|.. PercentageDiscountStrategy
    BenefitStrategy <|.. PrioritySupportStrategy
    TierBenefit --> Benefit
    Benefit --> BenefitType
```

- **`Benefit`** = a configurable benefit definition (type + description + active flag).
- **`TierBenefit`** = which tiers get which benefit, with **per-tier params** (e.g. Gold = 5%,
  Platinum = 10%; free delivery threshold ₹500 vs ₹0). This is what makes "each tier unlocks
  greater perks" data-driven.
- **`BenefitStrategy`** = pluggable application logic per `BenefitType` (exactly parallel to
  `TierCriteria`). Spring injects `List<BenefitStrategy>` → indexed into `Map<BenefitType, …>`,
  the same shape as `TierQualifierFactory`.

Params are a typed map per type, e.g.:
- `FREE_DELIVERY` → `{ "minOrderValue": "0" }`
- `PERCENTAGE_DISCOUNT` → `{ "percent": "10", "categories": "ELECTRONICS,FASHION" }`
- `EARLY_ACCESS` / `EXCLUSIVE_DEALS` → `{ "flag": "true" }` (entitlement, surfaced in UI)
- `PRIORITY_SUPPORT` → `{ "slaHours": "4" }`

### 3.3 Checkout-time application

```mermaid
sequenceDiagram
    participant C as Client
    participant CO as CheckoutController
    participant US as UserSubscriptionService
    participant BS as BenefitService
    participant S as BenefitStrategy(s)
    C->>CO: POST /api/v1/checkout/preview (cart)
    CO->>US: getCurrentSubscription(userId) → tier
    CO->>BS: applyBenefits(checkoutContext, tier)
    BS->>BS: load TierBenefits(tier)  (cached)
    loop each configured benefit
        BS->>S: apply(context, params)
        S-->>BS: AppliedBenefit (discount / freeDelivery / entitlement)
    end
    BS-->>CO: CheckoutResult (lineDiscounts, deliveryWaived, finalTotal, entitlements)
    CO-->>C: 200 preview
```

- **`CheckoutContext`** — analogous to `TierEvaluationContext`: cart items (price, category),
  subtotal, base delivery fee. Keeps strategies pure/testable.
- **`BenefitService.applyBenefits(ctx, tier)`** resolves the tier's benefits, runs each
  strategy, aggregates into a `CheckoutResult` (total discount, delivery waiver, entitlement
  flags). Discount stacking/cap rules live here (e.g. max one % discount, cap at X).

### 3.4 APIs
| Method | Path | Purpose |
|---|---|---|
| `GET` | `/api/v1/tiers/{tier}/benefits` | Benefits configured for a tier |
| `GET` | `/api/v1/users/{userId}/benefits` | Benefits for the user's *current* tier |
| `POST` | `/api/v1/checkout/preview` | Apply benefits to a cart (discounts, free delivery) |
| `POST`/`PUT` | `/api/v1/benefits`, `/api/v1/tiers/{tier}/benefits` | Admin: define & assign |

### 3.5 Configurability — where benefits live
- **DB-backed + admin CRUD (recommended):** benefits/promotions change often and per business
  decision → must be editable at runtime without redeploy. Cache reads; invalidate on write.
- **vs `@ConfigurationProperties` (like the tier thresholds):** fine for rarely-changing,
  ops-owned values, but a redeploy per change is too rigid for promotions.
- *Trade-off line for the interview:* "tier *thresholds* are stable ops config → properties;
  *benefits/promos* are business data that change weekly → DB + cache."

### 3.6 Why this design scores well
- **Consistency:** reuses the exact Strategy+Factory shape already in the codebase
  (`TierCriteria`/`Qualifier`/`TierQualifierFactory`) → "I extended my own pattern."
- **Open/closed:** a new perk = new `BenefitStrategy` implementation; checkout untouched.
- **Separation:** definition (`Benefit`) vs assignment (`TierBenefit`) vs application
  (`BenefitStrategy`) are independent axes.
- **Concurrency:** read-heavy → cache; config writes are rare → guard the cache with a
  versioned/`ReadWriteLock` refresh; benefit *application* is stateless and side-effect-free
  at preview time.

---

## 4. Rapid-fire cheat sheet

- **Why `ConcurrentHashMap` and not `synchronizedMap`?** CHM gives lock-striping + atomic
  compound ops (`computeIfAbsent`, `putIfAbsent`) and weakly-consistent iteration;
  `synchronizedMap` is one global lock and still needs external sync for compound actions.
- **So is the app thread-safe?** The *collections* are; the *business transitions* (subscribe/
  modify/cancel) are not — they're check-then-act across operations. (Then give Race 1.)
- **How do you stop double-subscribe?** Per-user lock now; DB partial-unique index in prod;
  idempotency key for retries.
- **Optimistic vs pessimistic locking?** Optimistic = version + CAS + retry, best for low
  contention/scale; pessimistic = `SELECT … FOR UPDATE`/locks, best for hot short sections.
- **Why exclude JPA?** Demo simplicity; in-memory repos. Migration is mechanical.
- **Ordinal-based tier comparison risk?** Reordering enum constants silently breaks
  `isHigherThan`; fix with an explicit `rank` field.
- **Records vs classes for DTOs?** Records for immutable carriers (responses); Jackson supports
  them in Boot 3. Mutable entities stay classes.
- **Add a tier / criterion?** New enum + config block / new `TierCriteria` impl — no edits to
  existing logic.
- **What happens on restart?** All data lost (in-memory) and re-seeded by `DataInitialiser`.
- **How are benefits applied?** Resolve current tier → load tier's benefits → run a
  `BenefitStrategy` per benefit over a `CheckoutContext` → aggregate discounts/free delivery.
- **Eventual consistency in tier progression?** Acceptable — recompute on order events / batch,
  snapshot the tier.

---

## 5. Known gaps & roadmap
Deliberate shortcuts (good to name them before they're asked):
1. **Concurrency invariants** not enforced on subscribe/modify/cancel → per-user lock then DB
   constraint. *(highest priority)*
2. **Cancellation** infers active from `expiredAt` only; should also check `cancelledAt`/status.
3. **Subscribe** doesn't re-run the eligibility `Qualifier` (only `modify` does).
4. **No persistence/transactions** — move to JPA + Postgres.
5. **No proration** on upgrade/downgrade.
6. **Cohort criterion** modelled (`User.cohorts`) but not wired as a `TierCriteria`.
7. **Benefits** (optional req) — designed in §3, not yet built.
8. **No auth** on admin plan-CRUD; **no payments/checkout** integration.
