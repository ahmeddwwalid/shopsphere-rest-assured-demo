package com.shop.apitests.tests;

import com.shop.apitests.base.BaseTest;
import com.shop.apitests.base.TestData;
import com.shop.apitests.base.TestTags;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Map;

import static com.shop.apitests.base.TestData.*;
import static org.hamcrest.Matchers.*;
import static io.restassured.RestAssured.given;

/**
 * Coupon rules (POST /api/coupons/validate):
 * exists × active × started × not expired × under usage limit × meets minimum (inclusive) → discount.
 */
@DisplayName("Coupon API – /api/coupons")
class CouponTests extends BaseTest {

    // ------------------------------------------------------------------ decision table

    /**
     * Decision table – rules where every condition is TRUE (coupon usable).
     *
     * | Rule | Coupon    | Type | Amount | Expected discount | Final  |
     * |------|-----------|------|--------|-------------------|--------|
     * | R1   | WELCOME10 | 10 % | 3000   | 300               | 2700   |
     * | R2   | SAVE20    | 20 % | 3000   | 600               | 2400   |
     * | R3   | FLAT250   | 250  | 3000   | 250               | 2750   |
     * | R4   | save20    | code is case-insensitive              |
     */
    @ParameterizedTest(name = "{0}: {1} on {2} → discount {3}, final {4}")
    @Tag(TestTags.DECISION_TABLE)
    @Tag(TestTags.SMOKE)
    @DisplayName("COUP-01 Decision table – usable coupons")
    @CsvSource({
            "R1, WELCOME10, 3000.00, 300.00, 2700.00, PERCENTAGE",
            "R2, SAVE20,    3000.00, 600.00, 2400.00, PERCENTAGE",
            "R3, FLAT250,   3000.00, 250.00, 2750.00, FIXED",
            "R4, save20,    3000.00, 600.00, 2400.00, PERCENTAGE"})
    void usableCoupons(String rule, String code, String amount, String discount, String finalAmount, String type) {
        given().spec(requestSpec)
                .body(TestData.couponCheck(code, amount))
        .when()
                .post("/api/coupons/validate")
        .then()
                .spec(jsonResponseSpec)
                .statusCode(200)
                .body("valid", equalTo(true))
                .body("code", equalTo(code.toUpperCase()))
                .body("discountType", equalTo(type))
                .body("discount", money(discount))
                .body("finalAmount", money(finalAmount));
    }

    /**
     * Decision table – each rule makes exactly one condition FALSE.
     *
     * | Rule | Exists | Started | Not expired | Under limit | Meets min | → Status |
     * |------|--------|---------|-------------|-------------|-----------|----------|
     * | R5   | F      | -       | -           | -           | -         | 404      |
     * | R6   | T      | T       | F           | T           | T         | 400      |
     * | R7   | T      | F       | T           | T           | T         | 400      |
     * | R8   | T      | T       | T           | F           | T         | 409      |
     * | R9   | T      | T       | T           | T           | F (SAVE20)| 400      |
     * | R10  | T      | T       | T           | T           | F (FLAT250)| 400     |
     */
    @ParameterizedTest(name = "{0}: {1} on {2} → {3} ''{4}''")
    @Tag(TestTags.DECISION_TABLE)
    @DisplayName("COUP-02 Decision table – unusable coupons and their status codes")
    @CsvSource(delimiter = '|', textBlock = """
        R5  | NOPE       | 3000.00 | 404 | does not exist
        R6  | EXPIRED5   | 3000.00 | 400 | expired on
        R7  | FUTURE25   | 3000.00 | 400 | is not valid until
        R8  | LIMITED500 | 3000.00 | 409 | has reached its usage limit
        R9  | SAVE20     | 1500.00 | 400 | Order amount must be at least 2000.00
        R10 | FLAT250    | 1000.00 | 400 | Order amount must be at least 1500.00
        """)
    void unusableCoupons(String rule, String code, String amount, int status, String messagePart) {
        given().spec(requestSpec)
                .body(TestData.couponCheck(code, amount))
        .when()
                .post("/api/coupons/validate")
        .then()
                .statusCode(status)
                .body("status", equalTo(status))
                .body("message", containsString(messagePart));
    }

    // ------------------------------------------------------------------ BVA: SAVE20 minimum order 2000.00 (inclusive)

    @ParameterizedTest(name = "SAVE20 with {0} → {1}")
    @Tag(TestTags.BVA)
    @DisplayName("COUP-03 SAVE20 minimum-order boundary: just below / just above 2000.00")
    @CsvSource({"1999.99, 400", "2000.01, 200"})
    void save20AroundMinimum(String amount, int status) {
        given().spec(requestSpec)
                .body(TestData.couponCheck("SAVE20", amount))
        .when()
                .post("/api/coupons/validate")
        .then()
                .statusCode(status);
    }

    /**
     * THE LIVE-DEMO TEST. The minimum is inclusive, so exactly 2000.00 must be accepted.
     * Start the backend with --app.demo.inject-boundary-defect=true and this test fails with 400,
     * because the defect changes ">=" into ">".
     */
    @Test
    @Tag(TestTags.BVA)
    @Tag(TestTags.DEMO_DEFECT)
    @DisplayName("COUP-04 [DEMO] SAVE20 with order amount exactly 2000.00 → 200, discount 400.00")
    void save20AtExactMinimum() {
        given().spec(requestSpec)
                .body(TestData.couponCheck("SAVE20", "2000.00"))
        .when()
                .post("/api/coupons/validate")
        .then()
                .statusCode(200)
                .body("valid", equalTo(true))
                .body("discount", money("400.00"))
                .body("finalAmount", money("1600.00"));
    }

    // ------------------------------------------------------------------ BVA: SAVE20 maximum discount 1000.00

    @ParameterizedTest(name = "SAVE20 on {0} → discount {1}")
    @Tag(TestTags.BVA)
    @DisplayName("COUP-05 SAVE20 discount cap of EGP 1,000 (cap reached at 5,000.00)")
    @CsvSource({
            "4999.95,  999.99",
            "5000.00, 1000.00",
            "5000.05, 1000.00",
            "12998.00, 1000.00"})
    void save20DiscountCap(String amount, String discount) {
        given().spec(requestSpec)
                .body(TestData.couponCheck("SAVE20", amount))
        .when()
                .post("/api/coupons/validate")
        .then()
                .statusCode(200)
                .body("discount", money(discount));
    }

    @Test
    @DisplayName("COUP-06 Percentage discount is rounded HALF_UP to 2 decimals (10% of 0.05 = 0.01)")
    void roundingHalfUp() {
        given().spec(requestSpec)
                .body(TestData.couponCheck("WELCOME10", "0.05"))
        .when()
                .post("/api/coupons/validate")
        .then()
                .statusCode(200)
                .body("discount", money("0.01"))
                .body("finalAmount", money("0.04"));
    }

    @Test
    @DisplayName("COUP-07 A fixed discount never exceeds the order amount (500 off a 100.00 order → 100.00)")
    void fixedDiscountCappedByAmount() {
        given().spec(requestSpec).header("Authorization", "Bearer " + adminToken())
                .body(TestData.newCoupon("BIG500", "FIXED", 500, 0))
        .when()
                .post("/api/coupons")
        .then()
                .statusCode(201)
                .body("state", equalTo("ACTIVE"));

        given().spec(requestSpec)
                .body(TestData.couponCheck("BIG500", "100.00"))
        .when()
                .post("/api/coupons/validate")
        .then()
                .statusCode(200)
                .body("discount", money("100.00"))
                .body("finalAmount", money("0.00"));
    }

    @ParameterizedTest(name = "orderAmount {0} → 400")
    @Tag(TestTags.BVA)
    @DisplayName("COUP-08 Order amount must be greater than zero")
    @CsvSource({"0", "-10"})
    void orderAmountMustBePositive(String amount) {
        given().spec(requestSpec)
                .body(TestData.couponCheck("WELCOME10", amount))
        .when()
                .post("/api/coupons/validate")
        .then()
                .statusCode(400)
                .body("fieldErrors.orderAmount", equalTo("Order amount must be greater than zero"));
    }

    @Test
    @DisplayName("COUP-09 Using a coupon in an order increases its usage count")
    void usageCountIncreases() {
        addToCart(johnToken(), CERAMIC_MUG, 1);
        placeOrder(johnToken(), TestData.order("CARD", "WELCOME10"));

        given().spec(requestSpec).header("Authorization", "Bearer " + adminToken())
        .when()
                .get("/api/coupons")
        .then()
                .statusCode(200)
                .body("find { it.code == 'WELCOME10' }.usedCount", equalTo(1))
                .body("find { it.code == 'LIMITED500' }.state", equalTo("USED_UP"))
                .body("find { it.code == 'EXPIRED5' }.state", equalTo("EXPIRED"))
                .body("find { it.code == 'FUTURE25' }.state", equalTo("SCHEDULED"));
    }

    @ParameterizedTest(name = "{0} → {2}")
    @Tag(TestTags.EP)
    @DisplayName("COUP-10 Admin coupon creation rules")
    @CsvSource(delimiter = '|', textBlock = """
        valid percentage coupon    | PERCENTAGE | 15  | 201
        percentage over 100        | PERCENTAGE | 101 | 400
        percentage exactly 100     | PERCENTAGE | 100 | 201
        duplicate code (SAVE20)    | PERCENTAGE | 20  | 409
        """)
    void adminCreateCoupon(String partition, String type, int value, int status) {
        String code = partition.startsWith("duplicate") ? "SAVE20" : "TEST" + value;
        given().spec(requestSpec).header("Authorization", "Bearer " + adminToken())
                .body(TestData.newCoupon(code, type, value, 0))
        .when()
                .post("/api/coupons")
        .then()
                .statusCode(status);
    }

    @Test
    @DisplayName("COUP-11 Admin cannot create a coupon that already expired → 400")
    void couponExpiryInPast() {
        Map<String, Object> body = TestData.newCoupon("OLD10", "PERCENTAGE", 10, 0);
        body.put("validFrom", "2020-01-01");
        body.put("expiresAt", "2020-12-31");
        given().spec(requestSpec).header("Authorization", "Bearer " + adminToken()).body(body).when().post("/api/coupons")
                .then().statusCode(400).body("message", equalTo("Expiration date cannot be in the past"));
    }
}
