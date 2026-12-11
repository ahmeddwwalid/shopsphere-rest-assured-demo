package com.shop.apitests.tests;

import com.shop.apitests.base.BaseTest;
import com.shop.apitests.base.TestData;
import com.shop.apitests.base.TestTags;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.hamcrest.Matchers.*;
import static io.restassured.RestAssured.given;

/**
 * Same endpoint, three callers: no token → 401, customer → 403, admin → 2xx.
 */
@DisplayName("Security – authentication and roles")
@Tag(TestTags.SECURITY)
class SecurityTests extends BaseTest {

    /** Admin-only endpoints: method, path, needs a body, expected admin status. */
    static Stream<Arguments> adminEndpoints() {
        return Stream.of(
                Arguments.of("GET", "/api/admin/stats", false, 200),
                Arguments.of("GET", "/api/coupons", false, 200),
                Arguments.of("POST", "/api/products", true, 201),
                Arguments.of("PUT", "/api/products/1", true, 200),
                Arguments.of("DELETE", "/api/products/2", false, 200));
    }

    @ParameterizedTest(name = "{0} {1} without token → 401")
    @MethodSource("adminEndpoints")
    @DisplayName("SEC-01 Admin endpoints without a token → 401")
    void adminEndpointNoToken(String method, String path, boolean body, int adminStatus) {
        call(given().spec(requestSpec), method, path, body)
                .then()
                .statusCode(401)
                .body("message", equalTo("Authentication required: missing, invalid or expired token"));
    }

    @ParameterizedTest(name = "{0} {1} as customer → 403")
    @MethodSource("adminEndpoints")
    @DisplayName("SEC-02 Admin endpoints with a CUSTOMER token → 403")
    void adminEndpointAsCustomer(String method, String path, boolean body, int adminStatus) {
        call(given().spec(requestSpec).header("Authorization", "Bearer " + johnToken()), method, path, body)
                .then()
                .statusCode(403)
                .body("message", equalTo("You do not have permission to perform this action"));
    }

    @ParameterizedTest(name = "{0} {1} as admin → {3}")
    @MethodSource("adminEndpoints")
    @Tag(TestTags.SMOKE)
    @DisplayName("SEC-03 Admin endpoints with an ADMIN token → 2xx")
    void adminEndpointAsAdmin(String method, String path, boolean body, int adminStatus) {
        call(given().spec(requestSpec).header("Authorization", "Bearer " + adminToken()), method, path, body)
                .then()
                .statusCode(adminStatus);
    }

    @ParameterizedTest(name = "GET {0} without token → 401")
    @DisplayName("SEC-04 Customer endpoints need a token")
    @CsvSource({"/api/cart", "/api/orders", "/api/orders/1", "/api/auth/me"})
    void userEndpointsNeedToken(String path) {
        given().spec(requestSpec).when().get(path).then().statusCode(401);
    }

    @ParameterizedTest(name = "Authorization: ''{0}'' → 401")
    @DisplayName("SEC-05 Invalid, tampered or malformed tokens are rejected")
    @CsvSource({
            "Bearer not-a-jwt",
            "Bearer eyJhbGciOiJIUzM4NCJ9.eyJzdWIiOiJhZG1pbkBzaG9wLmNvbSJ9.invalidsignature",
            "Basic YWRtaW5Ac2hvcC5jb206QWRtaW5AMTIz",
            "Bearer"})
    void invalidTokens(String header) {
        given().spec(requestSpec)
                .header("Authorization", header)
        .when()
                .get("/api/auth/me")
        .then()
                .statusCode(401);
    }

    @Test
    @DisplayName("SEC-06 A tampered signature on a REAL token is rejected → 401")
    void tamperedRealToken() {
        String token = johnToken();
        String tampered = token.substring(0, token.length() - 3) + (token.endsWith("AAA") ? "BBB" : "AAA");
        given().spec(requestSpec).header("Authorization", "Bearer " + tampered).when().get("/api/auth/me").then().statusCode(401);
    }

    @ParameterizedTest(name = "GET {0} is public → 200")
    @Tag(TestTags.SMOKE)
    @DisplayName("SEC-07 Public endpoints work without a token")
    @CsvSource({"/api/health", "/api/store", "/api/products", "/api/products/1", "/api/products/categories"})
    void publicEndpoints(String path) {
        given().spec(requestSpec).when().get(path).then().statusCode(200);
    }

    @Test
    @DisplayName("SEC-08 Admin stats return the seed numbers")
    void adminStats() {
        given().spec(requestSpec).header("Authorization", "Bearer " + adminToken())
        .when()
                .get("/api/admin/stats")
        .then()
                .statusCode(200)
                .body("totalProducts", equalTo(24))
                .body("totalUsers", equalTo(3))
                .body("totalOrders", equalTo(2))
                .body("ordersByStatus.PENDING", equalTo(1))
                .body("ordersByStatus.DELIVERED", equalTo(1));
    }

    @Test
    @DisplayName("SEC-09 Password hashes are never returned by the API")
    void noPasswordInResponses() {
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken()).when().get("/api/auth/me")
                .then().statusCode(200)
                .body("$", not(hasKey("password")))
                .body(not(containsString("$2a$")));   // BCrypt prefix
    }

    // ------------------------------------------------------------------ helper

    private static io.restassured.response.Response call(RequestSpecification req, String method, String path, boolean withBody) {
        if (withBody) req = req.body(TestData.validProduct());
        return req.when().request(method, path);
    }
}
