package com.shop.apitests.tests;

import com.shop.apitests.base.BaseTest;
import com.shop.apitests.base.TestData;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static io.restassured.RestAssured.given;

@DisplayName("Live demo - written during the presentation")
class LiveDemoTests extends BaseTest {

    // BVA on FLAT250: minimum order is 1500.00 (inclusive)
    @ParameterizedTest(name = "FLAT250 with {0} -> {1}")
    @DisplayName("LIVE-01 FLAT250 minimum-order boundary")
    @CsvSource({
            "1499.99, 400",   // just below   -> rejected
            "1500.00, 200",   // on boundary  -> accepted
            "1500.01, 200"    // just above   -> accepted
    })
    void flat250Boundary(String amount, int expectedStatus) {
        given()
                .contentType(ContentType.JSON)
                .body(TestData.couponCheck("FLAT250", amount))
        .when()
                .post("/api/coupons/validate")
        .then()
                .statusCode(expectedStatus);
    }
}
