package com.shop.apitests.tests;

import com.shop.apitests.base.BaseTest;
import com.shop.apitests.base.TestData;
import com.shop.apitests.base.TestTags;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static com.shop.apitests.base.TestData.*;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static io.restassured.RestAssured.given;

/**
 * Contract tests: each response must match its JSON schema in src/test/resources/schemas.
 * The schemas use "additionalProperties": false, so an unexpected new or renamed field is caught too.
 */
@DisplayName("JSON schema (contract) validation")
@Tag(TestTags.SCHEMA)
class SchemaTests extends BaseTest {

    @Test
    @Tag(TestTags.SMOKE)
    @DisplayName("SCHEMA-01 GET /api/products/1 matches product.json")
    void productSchema() {
        given().spec(requestSpec).when().get("/api/products/{id}", AURORA_HEADPHONES)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/product.json"));
    }

    @Test
    @DisplayName("SCHEMA-02 GET /api/products (page) matches product-page.json")
    void productPageSchema() {
        given().spec(requestSpec).queryParam("size", 100).when().get("/api/products")
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/product-page.json"));
    }

    @Test
    @DisplayName("SCHEMA-03 GET /api/cart with items matches cart.json")
    void cartSchema() {
        addToCart(johnToken(), AURORA_HEADPHONES, 2);
        addToCart(johnToken(), CERAMIC_MUG, 1);
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken()).when().get("/api/cart")
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/cart.json"));
    }

    @Test
    @DisplayName("SCHEMA-04 New order (POST /api/orders, with coupon) matches order.json")
    void newOrderSchema() {
        addToCart(johnToken(), AURORA_HEADPHONES, 1);
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken()).body(TestData.order("CARD", "WELCOME10")).when().post("/api/orders")
                .then().statusCode(201)
                .body(matchesJsonSchemaInClasspath("schemas/order.json"));
    }

    @Test
    @DisplayName("SCHEMA-05 Seed orders without a coupon (couponCode null) match order.json")
    void orderListSchema() {
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken()).when().get("/api/orders/{id}", JOHN_DELIVERED_ORDER)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/order.json"));
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken()).when().get("/api/orders/{id}", JOHN_PENDING_ORDER)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/order.json"));
    }

    @Test
    @DisplayName("SCHEMA-06 Login response matches auth-response.json")
    void authSchema() {
        given().spec(requestSpec).body(Map.of("email", JOHN_EMAIL, "password", JOHN_PASSWORD)).when().post("/api/auth/login")
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/auth-response.json"));
    }

    @Test
    @DisplayName("SCHEMA-07 Coupon validation response matches coupon-validation.json")
    void couponSchema() {
        given().spec(requestSpec).body(TestData.couponCheck("SAVE20", "3000.00")).when().post("/api/coupons/validate")
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/coupon-validation.json"));
    }

    /** Every error type must have the same JSON shape. */
    static Stream<Arguments> errorResponses() {
        return Stream.of(
                Arguments.of("400 validation (with fieldErrors)", 400,
                        call(() -> given().spec(requestSpec).body(TestData.register("A", "bad", "x")).post("/api/auth/register"))),
                Arguments.of("400 business rule", 400,
                        call(() -> given().spec(requestSpec).header("Authorization", "Bearer " + johnToken()).body(TestData.order()).post("/api/orders"))),
                Arguments.of("401 wrong login", 401,
                        call(() -> given().spec(requestSpec).body(Map.of("email", JOHN_EMAIL, "password", "Wrong@123")).post("/api/auth/login"))),
                Arguments.of("401 missing token", 401,
                        call(() -> given().spec(requestSpec).get("/api/cart"))),
                Arguments.of("403 wrong role", 403,
                        call(() -> given().spec(requestSpec).header("Authorization", "Bearer " + johnToken()).get("/api/admin/stats"))),
                Arguments.of("404 not found", 404,
                        call(() -> given().spec(requestSpec).get("/api/products/999"))),
                Arguments.of("409 conflict", 409,
                        call(() -> given().spec(requestSpec).header("Authorization", "Bearer " + johnToken()).body(TestData.cartItem(RETRO_CAMERA, 1)).post("/api/cart"))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("errorResponses")
    @DisplayName("SCHEMA-08 Error responses (400/401/403/404/409) all match error.json")
    void errorSchema(String description, int status, Supplier<Response> request) {
        request.get().then()
                .statusCode(status)
                .body(matchesJsonSchemaInClasspath("schemas/error.json"));
    }

    /** Wraps a request so it runs inside the test (after the data reset), not while JUnit builds the arguments. */
    private static Supplier<Response> call(Supplier<Response> request) { return request; }
}
