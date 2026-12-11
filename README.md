<p align="center"><img src="docs/branding/logo-light.svg" alt="ShopSphere" width="360"></p>

# ShopSphere × REST Assured: Testing Tool Demo Repository

**Software Testing course · Project "Learn & Demo a Testing Tool" · Deliverable D3: Demo Repository**

This repository holds everything needed to reproduce our demo: the **system under test** (ShopSphere, a mini e-commerce REST API built with Spring Boot plus a React website), **221 automated API test cases** written with REST Assured, run scripts for Windows / macOS / Linux, and a GitHub Actions pipeline.

> **REST Assured** is a Java library for testing REST APIs. You write tests in a readable *given / when / then* style (`given().body(...).when().post("/api/cart").then().statusCode(201)`), and it sends real HTTP requests, then checks status codes, headers and JSON bodies. You can also validate a response against a JSON schema. It plugs into JUnit 5 and Maven, so the tests run in an IDE, from the command line, or in CI.

---

## Contents
1. [Prerequisites](#1-prerequisites)
2. [Quick start in 3 commands](#2-quick-start-in-3-commands)
3. [Run everything with one script](#3-run-everything-with-one-script)
4. [Run one test group (by tag)](#4-run-one-test-group-by-tag)
5. [View the report](#5-view-the-report)
6. [Reproduce the live demo (incl. injected defect)](#6-reproduce-the-live-demo)
7. [Run the website (optional)](#7-run-the-website-optional)
8. [Repository structure](#8-repository-structure)
9. [Test design and test case table](#9-test-design-and-test-case-table)
10. [Continuous integration](#10-continuous-integration)
11. [Troubleshooting](#11-troubleshooting)
12. [Team and AI-use disclosure](#12-team-and-ai-use-disclosure)
13. [References](#13-references)

---

## 1. Prerequisites

| Tool | Version | Needed for | Download |
|---|---|---|---|
| **JDK** | **17 or newer** (17 / 21 LTS recommended) | backend + tests | [Adoptium Temurin](https://adoptium.net/temurin/releases/?version=17) |
| **Git** | any recent | cloning | [git-scm.com](https://git-scm.com/downloads) |
| Node.js | 18 or newer | *only* for the optional website | [nodejs.org](https://nodejs.org/en/download) |
| IntelliJ IDEA | Community is fine | *optional*, to read/run tests in an IDE | [jetbrains.com/idea](https://www.jetbrains.com/idea/download/) |

**You do NOT need** Maven (each project ships with the Maven wrapper `mvnw` / `mvnw.cmd`), MySQL (tests use an in-memory H2 database), Docker or Node to run the tests.

Check Java before you start:

```bash
java -version        # must print 17 or higher
```

> On Windows, `JAVA_HOME` must point to the JDK folder (e.g. `C:\Program Files\Eclipse Adoptium\jdk-17...`). The Temurin installer can set it for you: tick **"Set JAVA_HOME variable"**.

The **first** run downloads Maven and the dependencies (~150 MB, 2–4 minutes). Later runs take about 1 minute.

---

## 2. Quick start in 3 commands

Use two terminals.

**① Clone**
```bash
git clone https://github.com/ahmeddwwalid/shopsphere-rest-assured-demo.git
cd shopsphere-rest-assured-demo
```

**② Start the backend** (terminal 1; leave it running)
```bash
# Windows (PowerShell or cmd)
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=test"

# macOS / Linux
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=test
```
Wait for `Started EcommerceApplication`. Check it in a browser: http://localhost:8080/api/health shows `{"status":"UP",...}`.

**③ Run the tests** (terminal 2, from the repository folder)
```bash
# Windows
cd api-tests
.\mvnw.cmd test

# macOS / Linux
cd api-tests
./mvnw test
```
Expected result: `Tests run: 221, Failures: 0, Errors: 0` and `BUILD SUCCESS`.

> The `test` profile uses an in-memory H2 database, and every test calls `POST /api/test/reset` first. You can re-run the tests as often as you like and always get the same result.

---

## 3. Run everything with one script

The scripts build and start the backend, wait until `/api/health` is `UP`, run the tests, create the HTML report, open it, and stop the backend.

| OS | Command |
|---|---|
| Windows (double-click, or in cmd) | `run-all.cmd` |
| Windows PowerShell | `.\run-all.ps1` |
| macOS / Linux | `./run-all.sh` |

Options:

```powershell
.\run-all.ps1 -Groups bva          # only one tag
.\run-all.ps1 -NoOpen              # do not open the browser
.\run-all.ps1 -ReuseBackend        # use a backend you already started (step 2 above)
.\run-all.ps1 "-Dtest=CouponTests" # anything else is passed to Maven
```
```bash
./run-all.sh -Dgroups=bva
REUSE_BACKEND=1 ./run-all.sh
NO_OPEN=1 ./run-all.sh
```

> If PowerShell says *"running scripts is disabled on this system"*, use `run-all.cmd`. It starts the same script with `-ExecutionPolicy Bypass` for that one run only.

The backend log is written to `logs/backend.log`. Port 8080 must be free (the script stops if something else is already answering there).

---

## 4. Run one test group (by tag)

Each test carries JUnit 5 tags named after its test-design technique. Run the tag from inside `api-tests/` (backend running):

| Tag | What it covers | Cases | Windows | macOS / Linux |
|---|---|---|---|---|
| `smoke` | fast happy paths for every area | 27 | `.\mvnw.cmd test "-Dgroups=smoke"` | `./mvnw test -Dgroups=smoke` |
| `ep` | equivalence partitioning | 68 | `.\mvnw.cmd test "-Dgroups=ep"` | `./mvnw test -Dgroups=ep` |
| `bva` | boundary value analysis | 66 | `.\mvnw.cmd test "-Dgroups=bva"` | `./mvnw test -Dgroups=bva` |
| `decision-table` | coupon decision table | 12 | `.\mvnw.cmd test "-Dgroups=decision-table"` | `./mvnw test -Dgroups=decision-table` |
| `state-transition` | order status state machine | 31 | `.\mvnw.cmd test "-Dgroups=state-transition"` | `./mvnw test -Dgroups=state-transition` |
| `security` | 401 / 403 / role checks | 35 | `.\mvnw.cmd test "-Dgroups=security"` | `./mvnw test -Dgroups=security` |
| `schema` | JSON schema (contract) validation | 14 | `.\mvnw.cmd test "-Dgroups=schema"` | `./mvnw test -Dgroups=schema` |
| `demo-defect` | the one test the injected defect breaks | 1 | `.\mvnw.cmd test "-Dgroups=demo-defect"` | `./mvnw test -Dgroups=demo-defect` |

More ways to select tests:
```bash
./mvnw test -Dgroups="bva,decision-table"      # several tags (OR)
./mvnw test -DexcludedGroups=demo-defect       # everything except one tag
./mvnw test -Dtest=CouponTests                 # one class
./mvnw test -Dtest="CouponTests#save20*"       # methods by name pattern
./mvnw test -DbaseUrl=http://localhost:9090    # backend on another URL (or env BASE_URL)
```
> Some cases have two tags (e.g. a boundary on an input partition is both `ep` and `bva`), so the per-tag numbers add up to more than 221.
> **Windows tip:** keep the quotes around `"-Dgroups=..."` in PowerShell.

---

## 5. View the report

**Surefire HTML report** (used in the demo; works offline, no extra install). `run-all` creates and opens it automatically. To create it by hand after `mvnw test`:

```bash
cd api-tests
./mvnw surefire-report:report-only site -DgenerateReports=false     # Windows: .\mvnw.cmd ... "-DgenerateReports=false"
```
Then open **`api-tests/target/reports/surefire.html`**. It shows totals, a per-class summary, and every test with its `@DisplayName`. Failures show the expected and actual values.

**Allure report** (optional, nicer UI). Every HTTP request and response is attached to its test:
```bash
cd api-tests
./mvnw allure:serve        # builds the report from target/allure-results and opens it in the browser
```
(The first time, the Allure command-line tool is downloaded through Maven.)

**Console**: when an assertion fails, REST Assured prints the full request and response. Successful tests stay quiet.

**Raw results**: `api-tests/target/surefire-reports/*.xml` / `*.txt`.

---

## 6. Reproduce the live demo

A presenter's script with timings is in [docs/DEMO-SCRIPT.md](docs/DEMO-SCRIPT.md). The short version:

### Part A: everything green (≈ 2 min)
```powershell
.\run-all.ps1            # macOS/Linux: ./run-all.sh
```
Show the console summary (`Tests run: 221, Failures: 0`), then the HTML report.

### Part B: walk through one test in the IDE (≈ 3 min)
Open `api-tests/src/test/java/com/shop/apitests/tests/CouponTests.java` and point out:
- `given()` → request body · `when()` → `POST /api/coupons/validate` · `then()` → status + JSON assertions
- `@ParameterizedTest` + `@CsvSource` = the decision table written as data
- `money("400.00")`: money is compared as `BigDecimal`, so `400.00 == 400`

### Part C: the injected defect: **fail → fix → pass** (≈ 4 min)
The backend has a demo switch. `--app.demo.inject-boundary-defect=true` turns the coupon minimum check from `>=` (correct: *"orders of EGP 2,000 **or more**"*) into `>` (an off-by-one bug).

**1. FAIL**: start the backend with the defect and run the BVA tests:
```powershell
.\run-demo-defect.ps1        # or run-demo-defect.cmd ;  macOS/Linux: ./run-demo-defect.sh
```
Result: `Tests run: 66, Failures: 1`. The failing test is
**COUP-04 [DEMO] SAVE20 with order amount exactly 2000.00 → 200**, with `Expected status code <200> but was <400>`. The neighbouring cases 1999.99 → 400 and 2000.01 → 200 still pass. Only a test placed **exactly on the boundary** catches this bug.

You can confirm the defect is on: http://localhost:8080/api/health shows `"boundaryDefectInjected": true` while the demo runs.

**2. FIX**: restart the backend without the flag (this stands in for deploying the fixed code).

**3. PASS**:
```powershell
.\run-all.ps1 -Groups bva    # macOS/Linux: ./run-all.sh -Dgroups=bva
```
Result: `Tests run: 66, Failures: 0`.

Manual version, if you prefer two terminals:
```bash
# terminal 1 — defective backend
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=test -Dspring-boot.run.arguments=--app.demo.inject-boundary-defect=true
# Windows: .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=test" "-Dspring-boot.run.arguments=--app.demo.inject-boundary-defect=true"

# terminal 2
cd api-tests
./mvnw test -Dgroups=demo-defect        # FAILS
# stop terminal 1 (Ctrl+C), start it again WITHOUT the arguments, then:
./mvnw test -Dgroups=demo-defect        # PASSES
```

### Backup video

If the live demo cannot run, play the recorded backup: [docs/demo-video/ShopSphere-REST-Assured-backup-demo.mp4](docs/demo-video/ShopSphere-REST-Assured-backup-demo.mp4) (about 3 min, captions on every step). It shows Swagger, the code in IntelliJ, LiveDemoTests passing, the injected defect making COUP-04 fail, the HTML report, and the fix.

The IntelliJ run configurations used in the video are in [.run/](.run): 1 and 4 start the backend (normal / with defect), 2 runs all tests, 3 runs the defect demo test, 5 builds the HTML report, 6 runs LiveDemoTests, 7 sends the SAVE20 on 2000.00 request by hand.

---

## 7. Run the website (optional)

The React website is not needed for the tests, but it helps the audience see what is being tested. With the backend running:

```bash
cd frontend
npm install        # first time only
npm run dev
```
Open http://localhost:5173 and log in with a demo account:

| Role | E-mail | Password |
|---|---|---|
| Admin | `admin@shop.com` | `Admin@123` |
| Customer | `john@shop.com` | `John@1234` (has 2 orders) |
| Customer | `sara@shop.com` | `Sara@1234` (no orders) |

Swagger UI (try every endpoint in the browser): http://localhost:8080/swagger-ui.html

The full API reference, business rules and seed data are in [docs/SUT-API-REFERENCE.md](docs/SUT-API-REFERENCE.md). To run the backend on MySQL instead of H2, see section 4 of that file (`docker compose up -d` starts MySQL for you).

---

## 8. Repository structure

```
shopsphere-rest-assured-demo/
├── README.md                     ← you are here
├── run-all.cmd / .ps1 / .sh      build + start backend, run tests, open report, stop backend
├── run-demo-defect.cmd/.ps1/.sh  same, with the injected boundary defect (live demo)
├── docker-compose.yml            optional MySQL 8 for the default (non-test) profile
├── .github/workflows/
│   └── api-tests.yml             CI: build → start backend → health check → tests → upload report
│
├── backend/                      SUT: Spring Boot 3.4 REST API (Java 17, Maven wrapper)
│   ├── pom.xml, mvnw, mvnw.cmd
│   └── src/main/java/com/shop/ecommerce/
│       ├── controller/  service/  repository/  entity/  dto/  security/  exception/  config/
│       └── resources/application.properties, application-test.properties (H2)
│
├── frontend/                     SUT: React 18 + Vite website (optional)
│
├── api-tests/                    ★ REST Assured test project (separate Maven project)
│   ├── pom.xml, mvnw, mvnw.cmd   JUnit 5, REST Assured 5.5.6, JSON schema validator, Hamcrest, Allure
│   └── src/test/
│       ├── java/com/shop/apitests/
│       │   ├── base/
│       │   │   ├── BaseTest.java     base URI, reset before each test, login/token helpers,
│       │   │   │                     request/response specs, log-on-failure, Allure filter
│       │   │   ├── TestData.java     request bodies + seed-data constants
│       │   │   └── TestTags.java     tag names
│       │   └── tests/
│       │       ├── AuthTests.java         register / login (EP, BVA)
│       │       ├── ProductTests.java      list, search, filter, sort, CRUD, validation (EP, BVA)
│       │       ├── CartTests.java         add / update / remove, quantity + stock boundaries (BVA)
│       │       ├── OrderTests.java        checkout, totals, free-shipping boundary, cancel, 403
│       │       ├── CouponTests.java       decision table, SAVE20 boundaries, cap, demo defect
│       │       ├── OrderStatusTests.java  5×5 state transition table
│       │       ├── SecurityTests.java     401 / 403 / 200 per role, bad tokens
│       │       └── SchemaTests.java       JSON schema validation
│       └── resources/
│           ├── schemas/              product, product-page, cart, order, error, auth, coupon (JSON Schema draft-04)
│           ├── junit-platform.properties, allure.properties, simplelogger.properties
│
├── database/init.sql             optional MySQL setup
└── docs/
    ├── SUT-API-REFERENCE.md      original SUT README: endpoints, sample JSON, business rules
    ├── TEST-CASES.md             full test case table (all 91 test methods / 221 cases)
    ├── DEMO-SCRIPT.md            step-by-step presenter script with timings
    └── branding/                 logos
```

---

## 9. Test design and test case table

**221 executed test cases** in **91 test methods** across 8 classes. Every test is independent: `@BeforeEach` resets the database to the seed data.

| Class | Cases | Main techniques |
|---|---|---|
| AuthTests | 22 | EP, BVA |
| ProductTests | 46 | EP, BVA |
| CartTests | 24 | BVA, EP |
| OrderTests | 21 | BVA, EP, decision table, security |
| CouponTests | 27 | decision table, BVA |
| OrderStatusTests | 36 | state transition |
| SecurityTests | 31 | security (role matrix) |
| SchemaTests | 14 | contract / schema |
| **Total** | **221** | |

Selected test cases. The complete table with all 91 rows is in **[docs/TEST-CASES.md](docs/TEST-CASES.md)**.

| ID | Technique | Endpoint | Input | Expected result |
|---|---|---|---|---|
| AUTH-01 | EP (valid) | `POST /api/auth/register` | new name, e-mail, `Mona@1234` | 201, JWT, role `CUSTOMER`, e-mail lower-cased |
| AUTH-02 | EP + BVA | `POST /api/auth/register` | password 7 / 8 chars, no upper / lower / digit, name 1 / 2 chars, bad e-mail | 400 + `fieldErrors.<field>` for invalid, 201 for valid |
| AUTH-03 | BVA | `POST /api/auth/register` | password length 64 / 65 | 201 / 400 |
| AUTH-04 | EP | `POST /api/auth/register` | `john@shop.com`, `JOHN@Shop.com` | 409 "Email is already registered" |
| AUTH-06 | EP | `POST /api/auth/login` | wrong password / unknown e-mail / wrong case | 401 "Invalid email or password" |
| PROD-05 | BVA | `GET /api/products` | `minPrice=maxPrice=4199.00` | 200, exactly 1 product (range is inclusive) |
| PROD-09 | BVA + EP | `GET /api/products` | `size` 0/1/100/101, `page` −1/0, negative prices, bad `sort` | 400 outside the range, 200 inside |
| PROD-12 | EP | `GET /api/products/999` | unknown id | 404 "Product not found with id 999" |
| PROD-19 | BVA + EP | `POST /api/products` (admin) | price 0 / 0.01 / 1,000,000 / 1,000,000.01, stock −1 / 0, name 1 / 2 chars, rating 5.1 … | 400 + field error, or 201 |
| CART-03 | BVA | `POST /api/cart` | quantity −1, 0, 1, 2, 9, 10, 11 | 400, 400, 201, 201, 201, 201, 400 |
| CART-06 | EP | `POST /api/cart` | product 8 (stock 0) | 409 "out of stock" |
| CART-07 | BVA | `POST /api/cart` | product 11 (stock 3), qty 3 / 4 | 201 / 409 |
| CART-08 | EP | `POST /api/cart` | qty 2, then 2 more of product 11 | 409 "Available: 3" |
| ORD-01 | EP (valid) | `POST /api/orders` | cart: 1 × EGP 6,499 | 201 `PENDING`, total 6,499, stock 25 → 24, cart empty |
| ORD-02 | EP | `POST /api/orders` | empty cart | 400 "Cannot place an order with an empty cart" |
| ORD-04 | BVA | `POST /api/orders` | subtotal 2,499.99 / 2,500.00 / 2,500.01 | shipping 85 / 0 / 0 |
| ORD-05 | BVA + DT | `POST /api/orders` | 2,749.99 or 2,750.00 with `FLAT250` | after discount 2,499.99 → shipping 85; 2,500.00 → 0 |
| ORD-09 | state | `POST /api/orders/{id}/cancel` | order of 3 sneakers (stock 3) | `CANCELLED`, stock 3 → 0 → 3 |
| ORD-11 | security | `GET /api/orders/1` as sara | another customer's order | 403 "You do not have access to this order" |
| COUP-01 | decision table | `POST /api/coupons/validate` | WELCOME10 / SAVE20 / FLAT250 on 3,000 | 200, discount 300 / 600 / 250 |
| COUP-02 | decision table | `POST /api/coupons/validate` | NOPE / EXPIRED5 / FUTURE25 / LIMITED500 / below minimum | 404 / 400 / 400 / 409 / 400 |
| COUP-03 | BVA | `POST /api/coupons/validate` | SAVE20 on 1,999.99 / 2,000.01 | 400 / 200 |
| **COUP-04** | **BVA (demo)** | `POST /api/coupons/validate` | **SAVE20 on exactly 2,000.00** | **200, discount 400.00** (fails with the injected defect) |
| COUP-05 | BVA | `POST /api/coupons/validate` | SAVE20 on 4,999.95 / 5,000.00 / 5,000.05 / 12,998 | discount 999.99 / 1,000 / 1,000 / 1,000 (cap) |
| STATE-01 | state transition | `PATCH /api/orders/2/status` (admin) | all 25 (from, to) pairs | 200 for the 5 valid transitions, 409 for the other 20 |
| STATE-03 | state transition | `POST /api/orders/2/cancel` (customer) | from PENDING / CONFIRMED / SHIPPED / DELIVERED / CANCELLED | 200, 200, 409, 409, 409 |
| SEC-01..03 | security | 5 admin endpoints | no token / customer / admin | 401 / 403 / 2xx |
| SEC-05 | security | `GET /api/auth/me` | garbage, forged-signature, Basic, empty Bearer | 401 |
| SCHEMA-08 | contract | 7 error situations | 400 / 401 / 403 / 404 / 409 | every body matches `error.json` |

State model tested by `OrderStatusTests`:
```
PENDING ──► CONFIRMED ──► SHIPPED ──► DELIVERED
   │            │
   └────────────┴──► CANCELLED            (any other transition → 409)
```

---

## 10. Continuous integration

`.github/workflows/api-tests.yml` runs on every push to `main`, on every pull request, and on demand (Actions tab → *Run workflow*). It has three jobs:

| Job | Runner | What it proves |
|---|---|---|
| **Backend (H2) + REST Assured** | Ubuntu | builds and starts the backend, waits for `/api/health`, runs all 221 tests, writes a pass/fail table to the job summary, uploads the **`api-test-report`** artifact (HTML report, surefire XML, Allure results, backend log) |
| **Injected-defect demo** | Ubuntu | runs `run-demo-defect.sh` and checks that **exactly one** test fails, and that it is COUP-04 |
| **Windows scripts** | Windows | runs `run-all.cmd` (all tests must pass) and `run-demo-defect.cmd` (must fail), so the Windows instructions in this README are tested on every push |

To see the report: GitHub → **Actions** → latest run → **Artifacts** → download `api-test-report` → open `reports/surefire.html`.

---

## 11. Troubleshooting

| Problem | Fix |
|---|---|
| `'java' is not recognized` / `JAVA_HOME not found` / `JAVA_HOME is set to an invalid directory` | Install JDK 17+. Windows: *System Properties → Environment Variables* → set `JAVA_HOME` to the JDK folder (without `\bin`) and add `%JAVA_HOME%\bin` to `Path`. Open a **new** terminal and run `java -version`. |
| `release version 17 not supported` | Your `java` is older than 17. Check `java -version` and `JAVA_HOME`. |
| **Port 8080 already in use** / script says "Something is already answering" | A previous backend is still running. Windows: `netstat -ano \| findstr :8080`, then `taskkill /PID <pid> /F`. macOS/Linux: `lsof -i :8080`, then `kill <pid>`. Or run the backend on another port with `--server.port=9090` and run the tests with `-DbaseUrl=http://localhost:9090`. |
| Port 5173 in use (website) | Stop the other Vite server, or edit `frontend/vite.config.js`. |
| Every test fails with *"Cannot reach the backend at http://localhost:8080"* | Start the backend first (section 2 ②), or use `run-all`. |
| **401** on protected endpoints (Postman/Swagger) | Add the header `Authorization: Bearer <token>` (get the token from `POST /api/auth/login`). Tokens expire after 24 h. |
| 401/403 in your *own* new test | Use `asJohn()` / `asAdmin()` from `BaseTest` instead of `given()`. |
| Tests fail with unexpected ids or counts | Something skipped the reset. Make sure your test class `extends BaseTest`, and that the backend runs with the `test` profile (`/api/test/reset` must return 200). |
| `running scripts is disabled on this system` | Use `run-all.cmd`, or `powershell -ExecutionPolicy Bypass -File .\run-all.ps1`. |
| `./run-all.sh: Permission denied` | `chmod +x run-all.sh run-demo-defect.sh backend/mvnw api-tests/mvnw` |
| `/usr/bin/env: 'bash\r'` | The file got Windows line endings. `git config core.autocrlf input`, then re-clone (`.gitattributes` keeps `.sh` files LF). |
| Maven download fails behind a proxy | Set `HTTPS_PROXY`, or configure a proxy in `~/.m2/settings.xml`. |
| Report page has no styling | Run the report command with `site -DgenerateReports=false` (it copies the CSS). |
| Product images missing on the website | Photos load from images.unsplash.com, so the website needs internet. The API and tests do not. |

---

## 12. Team and AI-use disclosure

| Member | GitHub | Role / deliverable |
|---|---|---|
| **Member 1: Lelwar Sadek** | [@Lelwarsadek](https://github.com/Lelwarsadek) | **D1 Presentation slides**: covers all six project questions (what it is, where it fits, how it works, the demo, the link to the course, how good it is) |
| **Member 2: Marwan Mohamed Ahmed** | [@marwanelshamy](https://github.com/marwanelshamy) | **D2 Live demo**: setup, writing and running tests, the failing test and its defect, reading the reports, the backup video |
| **Member 3: Mahmoud Amr** | [@mahmoud552amr-gif](https://github.com/mahmoud552amr-gif) | **D4 Report and quick-start guide**: the written report on all six points with demo screenshots, plus the 2–3 page quick-start guide |
| **Member 4: Ahmed Walied** | [@ahmeddwwalid](https://github.com/ahmeddwwalid) | **D3 Demo repository** (repository owner): SUT integration, test project, scripts, CI, README |

**AI-use disclosure.** We used an AI assistant (Anthropic's Claude) to help build this repository: organising the SUT, scaffolding the REST Assured test project, drafting test cases from the business rules in `docs/SUT-API-REFERENCE.md`, the run scripts, the CI workflow and this README. The team is responsible for reviewing the tests and checking that the expected values match the specification. No mock APIs or fabricated results are used. Every result comes from real runs against the running backend, and you can see them in the repository's **Actions** tab.

---

## 13. References

We learned the tool and built the tests from the official documentation below. No tutorial project was copied. The SUT (ShopSphere) was written by our group.

| Source | Used for |
|---|---|
| [REST Assured: official site](https://rest-assured.io/) and [Usage guide](https://github.com/rest-assured/rest-assured/wiki/Usage) | `given / when / then` syntax, request and response specifications, JSON path assertions, logging on failure |
| [REST Assured: JSON Schema validation](https://github.com/rest-assured/rest-assured/wiki/Usage#json-schema-validation) | `matchesJsonSchemaInClasspath(...)` in `SchemaTests` |
| [JUnit 5 User Guide](https://junit.org/junit5/docs/current/user-guide/) | `@ParameterizedTest`, `@CsvSource`, `@MethodSource`, `@Tag`, `@DisplayName` |
| [Hamcrest](https://hamcrest.org/JavaHamcrest/tutorial) | matchers such as `equalTo`, `hasSize`, `closeTo` |
| [Maven Surefire Plugin](https://maven.apache.org/surefire/maven-surefire-plugin/) and [Surefire Report Plugin](https://maven.apache.org/surefire/maven-surefire-report-plugin/) | running tests by tag (`-Dgroups`) and the HTML report |
| [Allure Report: JUnit 5 integration](https://allurereport.org/docs/junit5/) | the optional Allure report and the REST Assured request/response attachments |
| [Spring Boot reference documentation](https://docs.spring.io/spring-boot/) | building the SUT backend and its `test` profile |
| [GitHub Actions documentation](https://docs.github.com/en/actions) | the CI workflow in `.github/workflows/api-tests.yml` |
| Course material (Software Testing) | equivalence partitioning, boundary value analysis, decision tables, state transition testing |

> If you adapt an example from any other tutorial, add a row to this table with its link.
