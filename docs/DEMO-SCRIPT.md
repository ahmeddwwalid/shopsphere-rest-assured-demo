# Live demo script (≈ 12 minutes)

A step-by-step script for presenting REST Assured on ShopSphere. Commands are shown for Windows. On macOS/Linux use `./run-all.sh`, `./run-demo-defect.sh` and `./mvnw`.

## Before the session (do this 10 minutes early)

1. `git pull` and run `run-all.cmd` once. This downloads every dependency, so the live run is fast and works even on bad Wi-Fi.
2. Open in tabs: IntelliJ with the `api-tests` folder, a terminal in the repo root, a browser.
3. Make sure nothing is running on port 8080.
4. Optional: start the website (`cd frontend && npm run dev`) to show the shop.

## 1. What we are testing (1 min)

- Browser: http://localhost:5173 (shop) or http://localhost:8080/swagger-ui.html (API).
- One sentence: *"Every business rule (cart limits, coupons, shipping, order states) lives in the REST API, so we can test all of it without the UI."*

## 2. Anatomy of a REST Assured test (3 min)

Open `CouponTests.java` → `save20AtExactMinimum`:

```java
anonymous()                                              // given: JSON request spec, base URI
        .body(TestData.couponCheck("SAVE20", "2000.00"))
.when()
        .post("/api/coupons/validate")                   // when: real HTTP call
.then()
        .statusCode(200)                                 // then: assertions on the response
        .body("discount", money("400.00"))
        .body("finalAmount", money("1600.00"));
```

Then show:
- `BaseTest`: `@BeforeEach` reset, `asAdmin()` / `asJohn()` token helpers, log-on-failure, request and response specs.
- `@ParameterizedTest` + `@CsvSource` in `usableCoupons`: *"the decision table is the test data."*
- `OrderStatusTests.allTransitions()`: 25 state-transition cases generated from the spec.
- `SchemaTests`: one line validates a whole response against `schemas/order.json`.

## 3. Run the full suite (2 min)

```powershell
.\run-all.ps1
```
Narrate as it runs: the backend starts with the in-memory database, the script waits for `/api/health`, then 221 tests run. The HTML report opens: show totals, then one class, then the `@DisplayName` texts.

## 4. Catch a real bug: fail → fix → pass (4 min)

*"A developer changes `>=` to `>` in the coupon minimum check. Every normal test still passes. Will our suite notice?"*

```powershell
.\run-demo-defect.ps1
```
- Health line shows `boundaryDefectInjected=True`.
- Result: **1 failure**: `COUP-04 [DEMO] SAVE20 with order amount exactly 2000.00 → 200`, `Expected status code <200> but was <400>`.
- Point out that 1999.99 and 2000.01 passed. Only the test **on** the boundary caught it. That is boundary value analysis.
- The console shows the full request and response of the failing call (REST Assured logs on failure).

Fix (restart without the defect) and re-run:
```powershell
.\run-all.ps1 -Groups bva
```
All BVA tests pass.

## 5. CI (1 min)

GitHub → Actions → latest **REST Assured API tests** run → summary table → download the `api-test-report` artifact.

## Backup plan

| If… | Do |
|---|---|
| No internet | Everything is already downloaded from the dry run. The tests do not need the internet. |
| Port 8080 busy | `netstat -ano \| findstr :8080`, then `taskkill /PID <pid> /F` |
| Script blocked by policy | Use `run-all.cmd` / `run-demo-defect.cmd` |
| Something breaks live | Show the last green CI run and its downloaded report |
