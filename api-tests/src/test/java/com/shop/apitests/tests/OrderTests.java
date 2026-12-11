package com.shop.apitests.tests;

import com.shop.apitests.base.BaseTest;
import com.shop.apitests.base.TestData;
import com.shop.apitests.base.TestTags;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.HashMap;
import java.util.Map;

import static com.shop.apitests.base.TestData.*;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static io.restassured.RestAssured.given;

@DisplayName("Order API – /api/orders")
class OrderTests extends BaseTest {

    @Test
    @Tag(TestTags.SMOKE)
    @DisplayName("ORD-01 Place an order → 201 PENDING, stock decreases, cart is emptied")
    void placeOrder() {
        addToCart(johnToken(), AURORA_HEADPHONES, 1);

        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(TestData.order())
        .when()
                .post("/api/orders")
        .then()
                .spec(jsonResponseSpec)
                .statusCode(201)
                .body("id", equalTo(3))
                .body("orderNumber", matchesPattern("^ORD-\\d{8}-\\d{5}$"))
                .body("status", equalTo("PENDING"))
                .body("paymentMethod", equalTo("CARD"))
                .body("customerEmail", equalTo(JOHN_EMAIL))
                .body("items", hasSize(1))
                .body("subtotal", money("6499.00"))
                .body("discount", money("0"))
                .body("shippingFee", money("0"))
                .body("total", money("6499.00"))
                .body("allowedNextStatuses", contains("CANCELLED", "CONFIRMED"));

        assertEquals(24, stockOf(AURORA_HEADPHONES), "stock should drop from 25 to 24");
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken()).when().get("/api/cart").then().body("items", empty());
    }

    @Test
    @Tag(TestTags.EP)
    @DisplayName("ORD-02 Checkout with an empty cart → 400")
    void emptyCart() {
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(TestData.order())
        .when()
                .post("/api/orders")
        .then()
                .statusCode(400)
                .body("message", equalTo("Cannot place an order with an empty cart"));
    }

    @Test
    @DisplayName("ORD-03 Small order pays EGP 85 shipping: 699 + 85 = 784")
    void smallOrderPaysShipping() {
        addToCart(johnToken(), CERAMIC_MUG, 1);
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(TestData.order("CASH_ON_DELIVERY", null))
        .when()
                .post("/api/orders")
        .then()
                .statusCode(201)
                .body("paymentMethod", equalTo("CASH_ON_DELIVERY"))
                .body("subtotal", money("699.00"))
                .body("shippingFee", money("85.00"))
                .body("total", money("784.00"));
    }

    /**
     * BVA on the free-shipping rule: shipping is 0 when (subtotal − discount) ≥ 2500.00, otherwise 85.
     * The admin API creates a product with the exact boundary price, then john buys one.
     */
    @ParameterizedTest(name = "subtotal {0} → shipping {1}, total {2}")
    @Tag(TestTags.BVA)
    @DisplayName("ORD-04 Free-shipping boundary at EGP 2,500.00")
    @CsvSource({
            "2499.99, 85.00, 2584.99",
            "2500.00,  0.00, 2500.00",
            "2500.01,  0.00, 2500.01"})
    void freeShippingBoundary(String price, String shipping, String total) {
        long productId = createProduct(price, 5);
        addToCart(johnToken(), productId, 1);

        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(TestData.order())
        .when()
                .post("/api/orders")
        .then()
                .statusCode(201)
                .body("subtotal", money(price))
                .body("shippingFee", money(shipping))
                .body("total", money(total));
    }

    /** The threshold is checked on the amount AFTER the discount. */
    @ParameterizedTest(name = "price {0} with FLAT250 → after discount {1}, shipping {2}")
    @Tag(TestTags.BVA)
    @Tag(TestTags.DECISION_TABLE)
    @DisplayName("ORD-05 Free shipping uses the discounted amount (coupon pushes it below / onto 2,500)")
    @CsvSource({
            "2749.99, 2499.99, 85.00, 2584.99",
            "2750.00, 2500.00,  0.00, 2500.00"})
    void freeShippingAfterDiscount(String price, String afterDiscount, String shipping, String total) {
        long productId = createProduct(price, 5);
        addToCart(johnToken(), productId, 1);

        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(TestData.order("CARD", "FLAT250"))
        .when()
                .post("/api/orders")
        .then()
                .statusCode(201)
                .body("discount", money("250.00"))
                .body("couponCode", equalTo("FLAT250"))
                .body("shippingFee", money(shipping))
                .body("total", money(total));
    }

    @Test
    @DisplayName("ORD-06 Order with SAVE20 on 12,998: discount capped at 1,000 → total 11,998")
    void orderWithCappedCoupon() {
        addToCart(johnToken(), AURORA_HEADPHONES, 2);
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(TestData.order("CARD", "SAVE20"))
        .when()
                .post("/api/orders")
        .then()
                .statusCode(201)
                .body("subtotal", money("12998.00"))
                .body("discount", money("1000.00"))
                .body("shippingFee", money("0"))
                .body("total", money("11998.00"));
    }

    @ParameterizedTest(name = "[{index}] {0} → 400")
    @Tag(TestTags.EP)
    @Tag(TestTags.BVA)
    @DisplayName("ORD-07 Checkout input validation")
    @CsvSource(delimiter = '|', textBlock = """
        address 9 chars (BVA)     | 123456789      | CARD
        address empty             | ''             | CARD
        payment method invalid    | 12 Nile Street | BITCOIN
        payment method missing    | 12 Nile Street |
        """)
    void checkoutValidation(String partition, String address, String payment) {
        addToCart(johnToken(), CERAMIC_MUG, 1);
        Map<String, Object> body = new HashMap<>();
        body.put("shippingAddress", address);
        if (payment != null) body.put("paymentMethod", payment);

        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken()).body(body).when().post("/api/orders").then().statusCode(400);
    }

    @Test
    @Tag(TestTags.BVA)
    @DisplayName("ORD-08 Shipping address of exactly 10 characters is accepted (BVA)")
    void addressMinLengthAccepted() {
        addToCart(johnToken(), CERAMIC_MUG, 1);
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(Map.of("shippingAddress", "1234567890", "paymentMethod", "CARD"))
        .when()
                .post("/api/orders")
        .then()
                .statusCode(201);
    }

    @Test
    @Tag(TestTags.SMOKE)
    @DisplayName("ORD-09 Cancelling an order restores the stock (3 → 0 → 3)")
    void cancelRestoresStock() {
        addToCart(johnToken(), CLASSIC_SNEAKERS, 3);
        long orderId = placeOrder(johnToken(), TestData.order());
        assertEquals(0, stockOf(CLASSIC_SNEAKERS), "all 3 sneakers are sold");

        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
        .when()
                .post("/api/orders/{id}/cancel", orderId)
        .then()
                .statusCode(200)
                .body("status", equalTo("CANCELLED"))
                .body("allowedNextStatuses", empty());

        assertEquals(3, stockOf(CLASSIC_SNEAKERS), "stock is back to 3 after cancelling");
    }

    @Test
    @DisplayName("ORD-10 Stock is checked again at checkout → 409 if it dropped meanwhile")
    void stockRecheckedAtCheckout() {
        addToCart(johnToken(), BOTANICAL_SET, 2);       // stock 2: OK when added

        Map<String, Object> update = TestData.validProduct();
        update.put("name", "Botanical Wellness Set");
        update.put("category", "Beauty");
        update.put("stock", 1);                         // admin lowers stock to 1
        given().spec(requestSpec).header("Authorization", "Bearer " + adminToken()).body(update).put("/api/products/{id}", BOTANICAL_SET).then().statusCode(200);

        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(TestData.order())
        .when()
                .post("/api/orders")
        .then()
                .statusCode(409)
                .body("message", containsString("Insufficient stock"));
    }

    // ------------------------------------------------------------------ access to orders

    @Test
    @Tag(TestTags.SECURITY)
    @DisplayName("ORD-11 A customer cannot read or cancel another customer's order → 403")
    void otherUsersOrderForbidden() {
        given().spec(requestSpec).header("Authorization", "Bearer " + saraToken())
        .when()
                .get("/api/orders/{id}", JOHN_DELIVERED_ORDER)
        .then()
                .statusCode(403)
                .body("message", equalTo("You do not have access to this order"));

        given().spec(requestSpec).header("Authorization", "Bearer " + saraToken()).when().post("/api/orders/{id}/cancel", JOHN_PENDING_ORDER).then().statusCode(403);
    }

    @Test
    @DisplayName("ORD-12 The owner and the admin can both read order 1")
    void ownerAndAdminCanRead() {
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken()).when().get("/api/orders/{id}", JOHN_DELIVERED_ORDER)
                .then().statusCode(200).body("status", equalTo("DELIVERED"));
        given().spec(requestSpec).header("Authorization", "Bearer " + adminToken()).when().get("/api/orders/{id}", JOHN_DELIVERED_ORDER)
                .then().statusCode(200).body("customerEmail", equalTo(JOHN_EMAIL));
    }

    @Test
    @Tag(TestTags.EP)
    @DisplayName("ORD-13 Unknown order id → 404")
    void unknownOrder() {
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken()).when().get("/api/orders/{id}", 999)
                .then().statusCode(404).body("message", equalTo("Order not found with id 999"));
    }

    @Test
    @DisplayName("ORD-14 'My orders' lists only my orders, newest first")
    void listMyOrders() {
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken()).when().get("/api/orders")
                .then().statusCode(200)
                .body("$", hasSize(2))
                .body("id", contains(2, 1))
                .body("customerEmail", everyItem(equalTo(JOHN_EMAIL)));
        given().spec(requestSpec).header("Authorization", "Bearer " + saraToken()).when().get("/api/orders")
                .then().statusCode(200).body("$", empty());
    }

    @Test
    @Tag(TestTags.SECURITY)
    @DisplayName("ORD-15 Listing ALL orders: admin 200, customer 403")
    void listAllOrders() {
        given().spec(requestSpec).header("Authorization", "Bearer " + adminToken()).queryParam("all", true).when().get("/api/orders")
                .then().statusCode(200).body("$", hasSize(2));
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken()).queryParam("all", true).when().get("/api/orders")
                .then().statusCode(403);
    }
}
