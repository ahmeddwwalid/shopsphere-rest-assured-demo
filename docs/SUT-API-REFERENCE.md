<p align="center"><img src="branding/logo-light.svg" alt="ShopSphere" width="420"></p>

# ShopSphere — Mini E-Commerce System (SUT for REST Assured)

> **Note:** this is the original README of the system under test. In this repository the backend lives in `/backend` and the website in `/frontend`, and the commands below work from those folders. For running the REST Assured tests, see the [root README](../README.md).

A complete online shop (Spring Boot REST API + MySQL + React) built as the **System Under Test** for the Software Testing project *"Learn & Demo a Testing Tool — REST Assured"*.

Every business rule lives in the backend and is reachable through the REST API, so it can be tested with REST Assured without touching the UI. Prices are in **Egyptian pounds (EGP)**.

---

## Contents
1. [Tech stack](#1-tech-stack)
2. [Project structure](#2-project-structure)
3. [Quick start (≈ 5 minutes)](#3-quick-start--5-minutes)
4. [Running with MySQL](#4-running-with-mysql)
5. [Running in IntelliJ IDEA](#5-running-in-intellij-idea)
6. [Swagger / OpenAPI](#6-swagger--openapi)
7. [Sample data & demo accounts](#7-sample-data--demo-accounts)
8. [Business rules](#8-business-rules)
9. [Error format & status codes](#9-error-format--status-codes)
10. [API reference with sample JSON](#10-api-reference-with-sample-json)
11. [Testing support (reset, isolated DB, injected defect)](#11-testing-support)
12. [Ideas for REST Assured tests (EP / BVA / decision tables / state diagrams)](#12-ideas-for-rest-assured-tests)
13. [Troubleshooting](#13-troubleshooting)

---

## 1. Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 17+, Spring Boot 3.4, Spring Web, Spring Data JPA, Spring Validation, Spring Security (JWT), Maven (wrapper included) |
| Database | MySQL 8 (default profile) · H2 in-memory (`test` profile, no install needed) |
| API docs | springdoc-openapi / Swagger UI |
| Frontend | React 18 + Vite 5, React Router, lucide-react icons |

## 2. Project structure

```
mini-ecommerce/
├── backend/                         Spring Boot REST API
│   ├── pom.xml, mvnw, mvnw.cmd      Maven build (wrapper: no Maven install needed)
│   ├── .run/                        IntelliJ run configurations
│   └── src/main/java/com/shop/ecommerce/
│       ├── controller/              REST endpoints (Auth, Product, Cart, Order, Coupon, Admin, Store, TestSupport)
│       ├── service/                 Business logic (all rules live here)
│       ├── repository/              Spring Data JPA repositories
│       ├── entity/                  JPA entities: User, Product, Cart, CartItem, Order, OrderItem, Coupon
│       ├── dto/                     Request / response records with validation annotations
│       ├── security/                JWT creation + filter
│       ├── exception/               Custom exceptions + global JSON error handler
│       └── config/                  Security, CORS, Swagger, sample-data seeder
│   └── src/main/resources/
│       ├── application.properties       default profile (MySQL)
│       └── application-test.properties  "test" profile (H2 in-memory)
├── frontend/                        React website (Vite)
│   └── src/ pages/, components/, context/, api.js, styles.css
├── database/init.sql                Creates the MySQL database (+ optional user)
├── docker-compose.yml               Optional MySQL in Docker
└── branding/                        Logo files (SVG)
```

### Entity relationships

```
User 1 ──── 1 Cart 1 ──── * CartItem * ──── 1 Product
User 1 ──── * Order 1 ──── * OrderItem * ──── 1 Product
Order * ──── 0..1 Coupon
```

## 3. Quick start (≈ 5 minutes)

**Requirements:** JDK 17 or newer, Node.js 18 or newer. Maven and MySQL are *not* required for the quick start.

**Terminal 1 — backend (in-memory H2 database):**

```bash
cd backend
# Windows
mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=test
# macOS / Linux
./mvnw spring-boot:run -Dspring-boot.run.profiles=test
```

Wait for `Started EcommerceApplication` → API at **http://localhost:8080**.

**Terminal 2 — frontend:**

```bash
cd frontend
npm install
npm run dev
```

Open **http://localhost:5173**. The dev server forwards every `/api` call to port 8080.

## 4. Running with MySQL

1. Start MySQL 8, either installed locally or with Docker: `docker compose up -d` (root password `root`).
2. (Optional) run `database/init.sql`. The app also creates the database itself (`createDatabaseIfNotExist=true`).
3. Start the backend **without** a profile:

```bash
cd backend
mvnw.cmd spring-boot:run          # Windows
./mvnw spring-boot:run            # macOS / Linux
```

Default connection: `jdbc:mysql://localhost:3306/mini_ecommerce`, user `root`, password `root`. Override with environment variables:

| Variable | Default |
|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/mini_ecommerce?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` |
| `DB_USERNAME` | `root` |
| `DB_PASSWORD` | `root` |
| `JWT_SECRET` | demo secret (at least 32 characters) |

Hibernate creates the tables on first start and `DataSeeder` loads the sample data when the `users` table is empty.

## 5. Running in IntelliJ IDEA

1. **File → Open…** and choose the `backend` folder (or the `pom.xml`). IntelliJ imports it as a Maven project.
2. **File → Project Structure → SDK**: pick JDK 17 or newer.
3. Use one of the included run configurations (top-right dropdown):
   - **Backend (H2 test DB)**: no database needed.
   - **Backend (MySQL)**: needs MySQL running.
   Or open `EcommerceApplication.java` and press the green ▶ next to `main` (default profile = MySQL).
4. For the frontend, open the `frontend` folder in IntelliJ's terminal and run `npm install` then `npm run dev`.

## 6. Swagger / OpenAPI

- Swagger UI: **http://localhost:8080/swagger-ui.html**
- OpenAPI JSON: **http://localhost:8080/v3/api-docs**

To call protected endpoints in Swagger: run `POST /api/auth/login`, copy `token`, click **Authorize**, paste the token.

## 7. Sample data & demo accounts

| Role | Email | Password |
|---|---|---|
| Admin | `admin@shop.com` | `Admin@123` |
| Customer | `john@shop.com` | `John@1234` (has 2 past orders) |
| Customer | `sara@shop.com` | `Sara@1234` (no orders) |

**Products:** 24 products in 6 categories (Electronics, Footwear, Accessories, Fashion, Beauty, Home & Living), EGP 699 – 62,999, with real Unsplash photos. Edge cases built in:
- id **8** *Instant Retro Camera*: stock **0** (out of stock)
- id **11** *Classic Air Sneakers*: stock **3** (low stock)
- id **21** *Botanical Wellness Set*: stock **2**

**Coupons** (dates are relative to the day the data is loaded):

| Code | Type | Value | Min order | Cap | State |
|---|---|---|---|---|---|
| `WELCOME10` | PERCENTAGE | 10% | 0 | – | active |
| `SAVE20` | PERCENTAGE | 20% | EGP 2,000 | EGP 1,000 | active |
| `FLAT250` | FIXED | EGP 250 | EGP 1,500 | – | active |
| `EXPIRED5` | PERCENTAGE | 5% | 0 | – | expired yesterday |
| `FUTURE25` | PERCENTAGE | 25% | 0 | – | starts in 30 days |
| `LIMITED500` | FIXED | EGP 500 | 0 | – | usage limit 1, already used |

## 8. Business rules

| Area | Rule | Status on violation |
|---|---|---|
| Register | Full name 2–60 chars; valid email ≤ 120 chars; password 8–64 chars with an uppercase letter, a lowercase letter and a digit | 400 |
| Register | Email must be unique (case-insensitive) | 409 |
| Login | Wrong email or password | 401 |
| Products | Price > 0 and ≤ 1,000,000 with max 2 decimals; stock 0–100,000; name 2–120 chars; category required; rating 0–5 | 400 |
| Products | Create / update / delete need ADMIN | 401 / 403 |
| Products | Deleted (soft-deleted) or unknown product | 404 |
| Product search | `page ≥ 0`, `size` 1–100, prices ≥ 0, `minPrice ≤ maxPrice`, `sort` ∈ price_asc, price_desc, name, rating, newest | 400 |
| Cart | Quantity per line 1–10 | 400 |
| Cart | Quantity (including what is already in the cart) > stock, or product out of stock | 409 |
| Cart | Unknown / deleted product, or cart item that is not yours | 404 |
| Orders | Empty cart | 400 |
| Orders | Stock is re-checked at checkout | 409 |
| Orders | Shipping address 10–255 chars; payment method `CARD` or `CASH_ON_DELIVERY` | 400 |
| Orders | **total = subtotal − discount + shipping**. Shipping is **EGP 0** when (subtotal − discount) ≥ **EGP 2,500**, else **EGP 85** | – |
| Orders | Placing an order decreases stock, increases coupon usage and empties the cart | – |
| Orders | Another customer's order | 403 |
| Order status | PENDING → CONFIRMED → SHIPPED → DELIVERED; PENDING/CONFIRMED → CANCELLED. Any other transition | 409 |
| Order status | Cancelling restores stock | – |
| Coupons | Unknown code | 404 |
| Coupons | Not started yet, expired, inactive, or order amount below minimum (minimum is **inclusive**) | 400 |
| Coupons | Usage limit reached | 409 |
| Coupons | PERCENTAGE: amount × value / 100, capped by max discount. FIXED: value. Never more than the order amount. Rounded HALF_UP to 2 decimals | – |
| Coupons (admin) | Expiry in the past, expiry before start, percentage > 100, duplicate code | 400 / 409 |

## 9. Error format & status codes

Every error has the same JSON shape:

```json
{
  "timestamp": "2026-12-10T21:07:10.837",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/auth/register",
  "fieldErrors": {
    "email": "Email format is invalid",
    "password": "Password must contain at least one uppercase letter, one lowercase letter and one digit"
  }
}
```

`fieldErrors` appears only for validation errors.

| Code | Meaning in this API |
|---|---|
| 200 | OK |
| 201 | Created (register, product, cart item, order, coupon) |
| 400 | Invalid input / business rule violated |
| 401 | Missing, invalid or expired token, or wrong login |
| 403 | Logged in but not allowed (customer calling admin endpoint, someone else's order) |
| 404 | Resource or endpoint not found |
| 405 | HTTP method not supported |
| 409 | Conflict (duplicate email/code, not enough stock, invalid status transition, coupon used up) |
| 415 | Content-Type is not `application/json` |
| 500 | Unexpected server error |

## 10. API reference with sample JSON

Base URL: `http://localhost:8080`. Protected endpoints need `Authorization: Bearer <token>`.

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| GET | `/api/store` | public | Currency and shipping rule |
| POST | `/api/auth/register` | public | Create customer account |
| POST | `/api/auth/login` | public | Log in, get JWT |
| GET | `/api/auth/me` | user | Current user |
| GET | `/api/products` | public | Search / filter / sort / page |
| GET | `/api/products/categories` | public | Category list |
| GET | `/api/products/{id}` | public | One product |
| POST | `/api/products` | admin | Create product |
| PUT | `/api/products/{id}` | admin | Update product |
| DELETE | `/api/products/{id}` | admin | Delete (soft) product |
| GET | `/api/cart` | user | My cart |
| POST | `/api/cart` | user | Add item |
| PUT | `/api/cart/{itemId}` | user | Change quantity |
| DELETE | `/api/cart/{itemId}` | user | Remove item |
| DELETE | `/api/cart` | user | Empty cart |
| POST | `/api/orders` | user | Checkout |
| GET | `/api/orders` | user | My orders (`?all=true` for admin) |
| GET | `/api/orders/{id}` | user | One order |
| POST | `/api/orders/{id}/cancel` | user | Cancel my order |
| PATCH | `/api/orders/{id}/status` | admin | Change status |
| POST | `/api/coupons/validate` | public | Check coupon + discount |
| GET | `/api/coupons` | admin | List coupons |
| POST | `/api/coupons` | admin | Create coupon |
| GET | `/api/admin/stats` | admin | Dashboard numbers |
| GET | `/api/health` | public | Health check |
| POST | `/api/test/reset` | public* | Reset data (*only when enabled) |

### Store

**GET /api/store** → `200`
```json
{ "currency": "EGP", "freeShippingThreshold": 2500.00, "shippingFee": 85.00, "maxQuantityPerItem": 10 }
```

### Authentication

**POST /api/auth/register** → `201`
```json
{ "fullName": "Mona Ali", "email": "mona@example.com", "password": "Mona@1234" }
```
```json
{
  "message": "Registration successful",
  "token": "eyJhbGciOiJIUzM4NCJ9...",
  "tokenType": "Bearer",
  "expiresInSeconds": 86400,
  "user": { "id": 4, "fullName": "Mona Ali", "email": "mona@example.com", "role": "CUSTOMER" }
}
```
Errors: `400` validation (see section 9), `409` `{"message": "Email is already registered", ...}`

**POST /api/auth/login** → `200`
```json
{ "email": "john@shop.com", "password": "John@1234" }
```
```json
{
  "message": "Login successful",
  "token": "eyJhbGciOiJIUzM4NCJ9...",
  "tokenType": "Bearer",
  "expiresInSeconds": 86400,
  "user": { "id": 2, "fullName": "John Carter", "email": "john@shop.com", "role": "CUSTOMER" }
}
```
Errors: `401` `{"message": "Invalid email or password", ...}`

**GET /api/auth/me** → `200`
```json
{ "id": 2, "fullName": "John Carter", "email": "john@shop.com", "role": "CUSTOMER" }
```

### Products

**GET /api/products?search=shoes&category=Footwear&minPrice=4000&maxPrice=6000&inStock=true&sort=price_asc&page=0&size=12** → `200`
```json
{
  "content": [
    {
      "id": 12,
      "name": "Teal Suede Loafers",
      "description": "Soft suede loafers with a flexible rubber sole.",
      "price": 4199.00,
      "stock": 10,
      "inStock": true,
      "category": "Footwear",
      "imageUrl": "https://images.unsplash.com/photo-1560343090-f0409e92791a?w=800&q=80&auto=format&fit=crop",
      "rating": 4.2,
      "createdAt": "2026-12-10T21:06:51.9"
    }
  ],
  "page": 0, "size": 12, "totalElements": 3, "totalPages": 1, "last": true
}
```
All query parameters are optional. Errors: `400` e.g. `{"message": "minPrice cannot be greater than maxPrice"}`

**GET /api/products/categories** → `200`
```json
["Accessories", "Beauty", "Electronics", "Fashion", "Footwear", "Home & Living"]
```

**GET /api/products/1** → `200` (same object as in the list). Errors: `404` `{"message": "Product not found with id 999"}`

**POST /api/products** (admin) → `201`
```json
{
  "name": "Noise Cancelling Earbuds",
  "description": "True wireless earbuds with ANC.",
  "price": 3299.00,
  "stock": 40,
  "category": "Electronics",
  "imageUrl": "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=800",
  "rating": 4.5
}
```
Response: the created product with its new `id`.
Errors: `400` `{"fieldErrors": {"price": "Price must be greater than zero", "stock": "Stock quantity cannot be negative"}}`, `401`, `403`.

**PUT /api/products/{id}** (admin) → `200`: same body as POST, returns the updated product.

**DELETE /api/products/{id}** (admin) → `200`
```json
{ "message": "Product 25 deleted successfully" }
```

### Shopping cart

**GET /api/cart** → `200`
```json
{
  "cartId": 2,
  "items": [
    {
      "id": 1,
      "productId": 1,
      "productName": "Aurora Wireless Headphones",
      "imageUrl": "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=800&q=80&auto=format&fit=crop",
      "unitPrice": 6499.00,
      "quantity": 2,
      "lineTotal": 12998.00,
      "availableStock": 25
    }
  ],
  "totalItems": 2,
  "subtotal": 12998.00
}
```

**POST /api/cart** → `201` (returns the whole cart, as above)
```json
{ "productId": 1, "quantity": 2 }
```
Errors: `400` quantity outside 1–10, `404` product not found, `409` `{"message": "Insufficient stock for 'Classic Air Sneakers'. Available: 3"}` or `{"message": "Product 'Instant Retro Camera' is out of stock"}`

**PUT /api/cart/{itemId}** → `200` (returns the cart)
```json
{ "quantity": 3 }
```

**DELETE /api/cart/{itemId}** → `200` (returns the cart). Errors: `404` `{"message": "Cart item not found with id 99"}`

**DELETE /api/cart** → `200` (returns the empty cart)

### Orders

**POST /api/orders** → `201`
```json
{ "shippingAddress": "12 Tahrir Street, Cairo, Egypt", "paymentMethod": "CARD", "couponCode": "SAVE20" }
```
```json
{
  "id": 3,
  "orderNumber": "ORD-20261210-22570",
  "status": "PENDING",
  "paymentMethod": "CARD",
  "shippingAddress": "12 Tahrir Street, Cairo, Egypt",
  "items": [
    { "productId": 1, "productName": "Aurora Wireless Headphones", "imageUrl": "https://...", "unitPrice": 6499.00, "quantity": 2, "lineTotal": 12998.00 }
  ],
  "subtotal": 12998.00,
  "discount": 1000.00,
  "shippingFee": 0.00,
  "total": 11998.00,
  "couponCode": "SAVE20",
  "customerEmail": "john@shop.com",
  "customerName": "John Carter",
  "allowedNextStatuses": ["CANCELLED", "CONFIRMED"],
  "createdAt": "2026-12-10T21:07:11.605"
}
```
(20% of 12,998 = 2,599.60, capped at EGP 1,000.) `couponCode` is optional.
Errors: `400` `{"message": "Cannot place an order with an empty cart"}`, `400` coupon errors, `404` unknown coupon, `409` stock.

**GET /api/orders** → `200`: array of orders (newest first). Admin: `GET /api/orders?all=true` returns every order; a customer gets `403`.

**GET /api/orders/{id}** → `200`: one order. Errors: `403` `{"message": "You do not have access to this order"}`, `404`.

**POST /api/orders/{id}/cancel** → `200`: the order with `"status": "CANCELLED"`. Errors: `409` `{"message": "Cannot change order status from SHIPPED to CANCELLED"}`

**PATCH /api/orders/{id}/status** (admin) → `200`
```json
{ "status": "CONFIRMED" }
```
Errors: `409` `{"message": "Cannot change order status from DELIVERED to SHIPPED"}`, `400` unknown status value.

### Coupons

**POST /api/coupons/validate** → `200`
```json
{ "code": "SAVE20", "orderAmount": 3000.00 }
```
```json
{
  "valid": true,
  "message": "Coupon applied successfully",
  "code": "SAVE20",
  "discountType": "PERCENTAGE",
  "discountValue": 20.00,
  "orderAmount": 3000.00,
  "discount": 600.00,
  "finalAmount": 2400.00
}
```
Errors:
- `404` `{"message": "Coupon 'NOPE' does not exist"}`
- `400` `{"message": "Coupon 'EXPIRED5' expired on 2026-12-09"}`
- `400` `{"message": "Coupon 'FUTURE25' is not valid until 2027-01-09"}`
- `400` `{"message": "Order amount must be at least 2000.00 to use coupon 'SAVE20'"}`
- `409` `{"message": "Coupon 'LIMITED500' has reached its usage limit"}`

**GET /api/coupons** (admin) → `200`
```json
[
  {
    "id": 2, "code": "SAVE20", "description": "20% off orders of EGP 2,000 or more (max EGP 1,000)",
    "discountType": "PERCENTAGE", "discountValue": 20.00, "minOrderAmount": 2000.00, "maxDiscount": 1000.00,
    "validFrom": "2026-11-10", "expiresAt": "2027-12-10", "usageLimit": null, "usedCount": 0,
    "active": true, "state": "ACTIVE"
  }
]
```
`state` is one of `ACTIVE`, `EXPIRED`, `SCHEDULED`, `USED_UP`, `INACTIVE`.

**POST /api/coupons** (admin) → `201`
```json
{
  "code": "RAMADAN15",
  "description": "15% off everything",
  "discountType": "PERCENTAGE",
  "discountValue": 15,
  "minOrderAmount": 1000,
  "maxDiscount": 750,
  "validFrom": "2026-12-10",
  "expiresAt": "2027-03-31",
  "usageLimit": 100
}
```
Errors: `400` `{"message": "Expiration date cannot be in the past"}`, `409` duplicate code.

### Admin

**GET /api/admin/stats** → `200`
```json
{
  "totalProducts": 24,
  "lowStockProducts": 3,
  "totalUsers": 3,
  "totalOrders": 2,
  "totalRevenue": 15409.00,
  "ordersByStatus": { "PENDING": 1, "CONFIRMED": 0, "SHIPPED": 0, "DELIVERED": 1, "CANCELLED": 0 }
}
```

### Health & test support

**GET /api/health** → `200` `{"status": "UP", "boundaryDefectInjected": false}`

**POST /api/test/reset** → `200` `{"message": "Test data has been reset"}`

## 11. Testing support

- **Reset data:** `POST /api/test/reset` deletes everything and reloads the sample data with ids starting at 1. Call it in a `@BeforeEach` / `@BeforeAll` so every test starts from the same state. Turn it off with `app.testing.reset-enabled=false` (then it returns `403`).
- **Isolated database:** the `test` profile uses an in-memory H2 database, so tests never touch your MySQL data.
- **Predictable responses:** fixed seed data, fixed sort orders, money always rounded to 2 decimals, the same error JSON everywhere.
- **Injected defect for the live demo** (off by default): start the backend with
  ```bash
  mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=test -Dspring-boot.run.arguments=--app.demo.inject-boundary-defect=true
  ```
  The coupon minimum-order check then wrongly uses `>` instead of `>=`. A boundary-value test such as *"SAVE20 with orderAmount = 2000.00 returns 200"* fails with `400`, which shows the tool catching a real off-by-one bug. `GET /api/health` shows `"boundaryDefectInjected": true` while it is on. Restart without the flag to show the fix.

Minimal REST Assured example:

```java
@BeforeEach
void reset() {
    RestAssured.baseURI = "http://localhost:8080";
    given().post("/api/test/reset").then().statusCode(200);
}

@Test
void save20_atExactMinimum_isAccepted() {   // BVA: min = 2000.00
    given().contentType(ContentType.JSON)
           .body("{\"code\":\"SAVE20\",\"orderAmount\":2000.00}")
    .when().post("/api/coupons/validate")
    .then().statusCode(200)
           .body("discount", equalTo(400.0f))
           .body("finalAmount", equalTo(1600.0f));
}
```

## 12. Ideas for REST Assured tests

| Technique | Where to apply it |
|---|---|
| **Equivalence partitioning** | Register password: valid / too short / no uppercase / no digit. Payment method: `CARD`, `CASH_ON_DELIVERY`, invalid. |
| **Boundary value analysis** | Cart quantity 0, 1, 10, 11. Password length 7, 8, 64, 65. SAVE20 order amount 1999.99, 2000.00, 2000.01. Free shipping at 2499.99 / 2500.00. Product price 0, 0.01. Stock −1, 0. |
| **Decision table** | Coupon validity: exists × active × started × not expired × under usage limit × meets minimum. |
| **State transition** | Order status: valid and invalid transitions with `PATCH /api/orders/{id}/status` and `/cancel`. |
| **Security / roles** | Same endpoint with no token (401), customer token (403), admin token (200). |
| **Data-driven** | `@ParameterizedTest` + `@CsvSource` over coupon codes and expected status codes. |

## 13. Troubleshooting

| Problem | Fix |
|---|---|
| `Communications link failure` on start | MySQL isn't running, or use the `test` profile. |
| `Access denied for user 'root'` | Set `DB_USERNAME` / `DB_PASSWORD`. |
| Port 8080 or 5173 already in use | Stop the other program, or change `server.port` / `vite.config.js`. |
| Website shows "Cannot reach the server" | Start the backend first; the frontend calls it through `/api`. |
| `401` on every protected call | Add `Authorization: Bearer <token>`; tokens expire after 24 hours. |
| `JAVA_HOME not found` | Install JDK 17+ and set `JAVA_HOME`. |
| Product images missing | The photos load from images.unsplash.com, so an internet connection is needed. |

---

**Credits:** product photography from [Unsplash](https://unsplash.com). Built for the Software Testing course (Project 12: Learn & Demo a Testing Tool).
