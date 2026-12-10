# Test case table: ShopSphere REST Assured suite

Every row is one test method. **Cases** is how many times it runs: a `@ParameterizedTest` runs once per data row.
The exact inputs and expected values for parameterized tests are the `@CsvSource` / `@MethodSource` rows in the test class.

- **Total:** 91 test methods → **221 executed test cases**
- **Precondition for every test:** `POST /api/test/reset` (seed data: 3 users, 24 products, 6 coupons, 2 orders for john)
- **Technique abbreviations:** EP = equivalence partitioning · BVA = boundary value analysis

| Technique (tag) | Cases |
|---|---|
| Equivalence partitioning (`ep`) | 68 |
| Boundary value analysis (`bva`) | 66 |
| Security (`security`) | 35 |
| State transition (`state-transition`) | 31 |
| Smoke (`smoke`) | 27 |
| JSON schema (`schema`) | 14 |
| Decision table (`decision-table`) | 12 |
| Demo defect (`demo-defect`) | 1 |

A case can carry more than one tag, so this column adds up to more than 221. Cases without a technique tag are plain functional checks (CRUD, totals, persistence).

## AuthTests

| ID | Technique (tags) | Endpoint | Test: input → expected result | Cases |
|---|---|---|---|---|
| AUTH-01 | functional · smoke | `POST /api/auth/register` | Register with valid data → 201, JWT returned, role CUSTOMER | 1 |
| AUTH-02 | BVA, EP | `POST /api/auth/register` | Register input partitions and boundaries | 9 |
| AUTH-03 | BVA | `POST /api/auth/register` | Password max length boundary 64 / 65 | 2 |
| AUTH-04 | EP | `POST /api/auth/register` | Register with an existing e-mail (case-insensitive) → 409 | 2 |
| AUTH-05 | functional · smoke | `POST /api/auth/login` | Login with each seed account → 200 and correct role | 3 |
| AUTH-06 | EP | `POST /api/auth/login` | Login with wrong credentials → 401 | 3 |
| AUTH-07 | functional | `GET /api/auth/me` | Token from login works on GET /api/auth/me | 1 |
| AUTH-08 | functional | `POST /api/auth/register`, `POST /api/auth/login` | A newly registered user can log in immediately | 1 |

## CartTests

| ID | Technique (tags) | Endpoint | Test: input → expected result | Cases |
|---|---|---|---|---|
| CART-01 | functional · smoke | `GET /api/cart` | A new session starts with an empty cart | 1 |
| CART-02 | functional · smoke | `POST /api/cart` | Add 2 × headphones → 201, line total and subtotal 12,998.00 | 1 |
| CART-03 | BVA | `POST /api/cart` | Quantity boundaries 0 / 1 / 10 / 11 (product with stock 25) | 7 |
| CART-04 | functional | `POST /api/cart` | Adding the same product twice adds up the quantity (2 + 3 = 5) | 1 |
| CART-05 | BVA | `POST /api/cart` | Running total above 10 is rejected (6 + 5 = 11 → 400) | 1 |
| CART-06 | EP | `POST /api/cart` | Out-of-stock product (id 8, stock 0) → 409 | 1 |
| CART-07 | BVA | `POST /api/cart` | Stock boundary on product 11 (stock 3) | 2 |
| CART-08 | functional | `POST /api/cart` | Insufficient stock counts what is already in the cart (2 + 2 > 3 → 409) | 1 |
| CART-09 | EP | `POST /api/cart` | Unknown product → 404 | 1 |
| CART-10 | functional | `PUT /api/cart/{itemId}` | Update quantity of a cart item → 200 and totals recalculated | 1 |
| CART-11 | BVA | `PUT /api/cart/{itemId}` | Update quantity boundaries 0 / 10 / 11 | 3 |
| CART-12 | functional | `DELETE /api/cart/{itemId}` | Remove an item → 200 and the cart is empty | 1 |
| CART-13 | EP | `DELETE /api/cart/{itemId}` | Remove an item that does not exist → 404 | 1 |
| CART-14 | security | `GET /api/cart` | A user cannot change another user's cart item → 404 | 1 |
| CART-15 | functional | `DELETE /api/cart` | Empty the cart with DELETE /api/cart | 1 |

## CouponTests

| ID | Technique (tags) | Endpoint | Test: input → expected result | Cases |
|---|---|---|---|---|
| COUP-01 | decision table · smoke | `POST /api/coupons/validate` | Decision table – usable coupons | 4 |
| COUP-02 | decision table | `POST /api/coupons/validate` | Decision table – unusable coupons and their status codes | 6 |
| COUP-03 | BVA | `POST /api/coupons/validate` | SAVE20 minimum-order boundary: just below / just above 2000.00 | 2 |
| COUP-04 | BVA, demo-defect | `POST /api/coupons/validate` | [DEMO] SAVE20 with order amount exactly 2000.00 → 200, discount 400.00 | 1 |
| COUP-05 | BVA | `POST /api/coupons/validate` | SAVE20 discount cap of EGP 1,000 (cap reached at 5,000.00) | 4 |
| COUP-06 | functional | `POST /api/coupons/validate` | Percentage discount is rounded HALF_UP to 2 decimals (10% of 0.05 = 0.01) | 1 |
| COUP-07 | functional | `POST /api/coupons`, `POST /api/coupons/validate` | A fixed discount never exceeds the order amount (500 off a 100.00 order → 100.00) | 1 |
| COUP-08 | BVA | `POST /api/coupons/validate` | Order amount must be greater than zero | 2 |
| COUP-09 | functional | `GET /api/coupons` | Using a coupon in an order increases its usage count | 1 |
| COUP-10 | EP | `POST /api/coupons` | Admin coupon creation rules | 4 |
| COUP-11 | functional | `POST /api/coupons` | Admin cannot create a coupon that already expired → 400 | 1 |

## OrderStatusTests

| ID | Technique (tags) | Endpoint | Test: input → expected result | Cases |
|---|---|---|---|---|
| STATE-01 | state transition | `PATCH /api/orders/{id}/status` | Full transition table (admin PATCH /api/orders/{id}/status) | 25 |
| STATE-02 | state transition · smoke | `PATCH /api/orders/{id}/status`, `GET /api/orders/{id}` | Happy path PENDING → CONFIRMED → SHIPPED → DELIVERED | 1 |
| STATE-03 | state transition | `POST /api/orders/{id}/cancel` | Customer cancellation (POST /api/orders/{id}/cancel) depends on the current state | 5 |
| STATE-04 | security | `PATCH /api/orders/{id}/status` | A customer cannot change status with PATCH → 403 | 1 |
| STATE-05 | EP | `PATCH /api/orders/{id}/status` | Unknown or missing status value → 400 | 3 |
| STATE-06 | functional | `PATCH /api/orders/{id}/status` | Status change on an unknown order → 404 | 1 |

## OrderTests

| ID | Technique (tags) | Endpoint | Test: input → expected result | Cases |
|---|---|---|---|---|
| ORD-01 | functional · smoke | `POST /api/orders`, `GET /api/cart` | Place an order → 201 PENDING, stock decreases, cart is emptied | 1 |
| ORD-02 | EP | `POST /api/orders` | Checkout with an empty cart → 400 | 1 |
| ORD-03 | functional | `POST /api/orders` | Small order pays EGP 85 shipping: 699 + 85 = 784 | 1 |
| ORD-04 | BVA | `POST /api/orders` | Free-shipping boundary at EGP 2,500.00 | 3 |
| ORD-05 | BVA, decision table | `POST /api/orders` | Free shipping uses the discounted amount (coupon pushes it below / onto 2,500) | 2 |
| ORD-06 | functional | `POST /api/orders` | Order with SAVE20 on 12,998: discount capped at 1,000 → total 11,998 | 1 |
| ORD-07 | BVA, EP | `POST /api/orders` | Checkout input validation | 4 |
| ORD-08 | BVA | `POST /api/orders` | Shipping address of exactly 10 characters is accepted (BVA) | 1 |
| ORD-09 | functional · smoke | `POST /api/orders/{id}/cancel` | Cancelling an order restores the stock (3 → 0 → 3) | 1 |
| ORD-10 | functional | `PUT /api/products/{id}`, `POST /api/orders` | Stock is checked again at checkout → 409 if it dropped meanwhile | 1 |
| ORD-11 | security | `GET /api/orders/{id}`, `POST /api/orders/{id}/cancel` | A customer cannot read or cancel another customer's order → 403 | 1 |
| ORD-12 | functional | `GET /api/orders/{id}` | The owner and the admin can both read order 1 | 1 |
| ORD-13 | EP | `GET /api/orders/{id}` | Unknown order id → 404 | 1 |
| ORD-14 | functional | `GET /api/orders` | 'My orders' lists only my orders, newest first | 1 |
| ORD-15 | security | `GET /api/orders` | Listing ALL orders: admin 200, customer 403 | 1 |

## ProductTests

| ID | Technique (tags) | Endpoint | Test: input → expected result | Cases |
|---|---|---|---|---|
| PROD-01 | functional · smoke | `GET /api/products` | List products: first page of 12 out of 24 | 1 |
| PROD-02 | EP | `GET /api/products` | Search 'headphones' matches name/description, case-insensitive | 1 |
| PROD-03 | EP | `GET /api/products` | Search with no match returns an empty page (not 404) | 1 |
| PROD-04 | EP | `GET /api/products` | Filter by category (case-insensitive) | 5 |
| PROD-05 | BVA | `GET /api/products` | Price range is inclusive at both ends (min = max = 4199 → 1 product) | 1 |
| PROD-06 | EP | `GET /api/products` | Combined filters: Footwear, 4000–6000, in stock, cheapest first | 1 |
| PROD-07 | EP | `GET /api/products` | inStock=true hides the out-of-stock camera (23 of 24) | 1 |
| PROD-08 | EP | `GET /api/products` | Each sort option orders the catalogue correctly | 4 |
| PROD-09 | BVA, EP | `GET /api/products` | Query parameter validation | 10 |
| PROD-10 | EP | `GET /api/products` | minPrice greater than maxPrice → 400 with message | 1 |
| PROD-11 | functional · smoke | `GET /api/products/{id}` | Get product 1 by id → 200 with full details | 1 |
| PROD-12 | EP | `GET /api/products/{id}` | Unknown product id → 404 with message | 1 |
| PROD-13 | EP | `GET /api/products/abc` | Non-numeric product id → 400 | 1 |
| PROD-14 | functional | `GET /api/products/categories` | Categories endpoint lists the 6 categories alphabetically | 1 |
| PROD-15 | functional · smoke | `POST /api/products`, `GET /api/products/{id}` | Admin creates a product → 201, then it can be fetched | 1 |
| PROD-16 | functional | `PUT /api/products/{id}`, `GET /api/products/{id}` | Admin updates a product → 200 and the change is persisted | 1 |
| PROD-17 | functional | `GET /api/products` | Admin deletes a product → 200, afterwards it is 404 and hidden from the list | 1 |
| PROD-18 | functional | `PUT /api/products/999`, `DELETE /api/products/999` | Updating or deleting an unknown product → 404 | 1 |
| PROD-19 | BVA, EP | `POST /api/products` | Product validation rules (admin create) | 12 |

## SchemaTests

| ID | Technique (tags) | Endpoint | Test: input → expected result | Cases |
|---|---|---|---|---|
| SCHEMA-01 | schema · smoke | `GET /api/products/{id}` | GET /api/products/1 matches product.json | 1 |
| SCHEMA-02 | schema | `GET /api/products` | GET /api/products (page) matches product-page.json | 1 |
| SCHEMA-03 | schema | `GET /api/cart` | GET /api/cart with items matches cart.json | 1 |
| SCHEMA-04 | schema | `POST /api/orders` | New order (POST /api/orders, with coupon) matches order.json | 1 |
| SCHEMA-05 | schema | `GET /api/orders/{id}` | Order list (GET /api/orders, no coupon → couponCode null) matches order.json per item | 1 |
| SCHEMA-06 | schema | `POST /api/auth/login` | Login response matches auth-response.json | 1 |
| SCHEMA-07 | schema | `POST /api/coupons/validate` | Coupon validation response matches coupon-validation.json | 1 |
| SCHEMA-08 | schema | register, orders, login, cart, admin/stats, products/999, cart (409) | Error responses (400/401/403/404/409) all match error.json | 7 |

## SecurityTests

| ID | Technique (tags) | Endpoint | Test: input → expected result | Cases |
|---|---|---|---|---|
| SEC-01 | security | admin endpoints: `GET /api/admin/stats`, `GET /api/coupons`, `POST /api/products`, `PUT /api/products/1`, `DELETE /api/products/2` | Admin endpoints without a token → 401 | 5 |
| SEC-02 | security | same 5 admin endpoints | Admin endpoints with a CUSTOMER token → 403 | 5 |
| SEC-03 | security · smoke | same 5 admin endpoints | Admin endpoints with an ADMIN token → 2xx | 5 |
| SEC-04 | security | `GET /api/cart`, `/api/orders`, `/api/orders/1`, `/api/auth/me` | Customer endpoints need a token | 4 |
| SEC-05 | security | `GET /api/auth/me` | Invalid, tampered or malformed tokens are rejected | 4 |
| SEC-06 | security | `GET /api/auth/me` | A tampered signature on a REAL token is rejected → 401 | 1 |
| SEC-07 | security · smoke | `/api/health`, `/api/store`, `/api/products`, `/api/products/1`, `/api/products/categories` | Public endpoints work without a token | 5 |
| SEC-08 | security | `GET /api/admin/stats` | Admin stats return the seed numbers | 1 |
| SEC-09 | security | `GET /api/auth/me` | Password hashes are never returned by the API | 1 |

