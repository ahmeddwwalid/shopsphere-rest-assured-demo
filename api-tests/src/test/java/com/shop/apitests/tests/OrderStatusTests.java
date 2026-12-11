package com.shop.apitests.tests;

import com.shop.apitests.base.BaseTest;
import com.shop.apitests.base.TestTags;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static com.shop.apitests.base.TestData.JOHN_PENDING_ORDER;
import static org.hamcrest.Matchers.*;
import static io.restassured.RestAssured.given;

/**
 * State transition testing of the order life cycle.
 *
 * <pre>
 *   PENDING ──► CONFIRMED ──► SHIPPED ──► DELIVERED
 *      │            │
 *      └────────────┴──► CANCELLED
 * </pre>
 * Every other transition (including staying in the same state) must be rejected with 409.
 * The expected model below is written from the specification, NOT copied from the backend code.
 */
@DisplayName("Order status – state transitions")
class OrderStatusTests extends BaseTest {

    private static final List<String> STATES = List.of("PENDING", "CONFIRMED", "SHIPPED", "DELIVERED", "CANCELLED");

    /** Specification of valid transitions (the test oracle). */
    private static final Map<String, Set<String>> VALID = Map.of(
            "PENDING", Set.of("CONFIRMED", "CANCELLED"),
            "CONFIRMED", Set.of("SHIPPED", "CANCELLED"),
            "SHIPPED", Set.of("DELIVERED"),
            "DELIVERED", Set.of(),
            "CANCELLED", Set.of());

    /** Valid path from PENDING to reach each state (setup steps). */
    private static final Map<String, List<String>> PATH_FROM_PENDING = Map.of(
            "PENDING", List.of(),
            "CONFIRMED", List.of("CONFIRMED"),
            "SHIPPED", List.of("CONFIRMED", "SHIPPED"),
            "DELIVERED", List.of("CONFIRMED", "SHIPPED", "DELIVERED"),
            "CANCELLED", List.of("CANCELLED"));

    /** All 5 × 5 = 25 (from, to) pairs: 5 valid transitions and 20 invalid ones. */
    static Stream<Arguments> allTransitions() {
        return STATES.stream().flatMap(from -> STATES.stream().map(to ->
                Arguments.of(from, to, VALID.get(from).contains(to) ? 200 : 409)));
    }

    @ParameterizedTest(name = "{0} → {1} : {2}")
    @MethodSource("allTransitions")
    @Tag(TestTags.STATE_TRANSITION)
    @DisplayName("STATE-01 Full transition table (admin PATCH /api/orders/{id}/status)")
    void transitionTable(String from, String to, int expectedStatus) {
        moveSeedOrderTo(from);

        var response = given().spec(requestSpec).header("Authorization", "Bearer " + adminToken())
                .body(Map.of("status", to))
        .when()
                .patch("/api/orders/{id}/status", JOHN_PENDING_ORDER)
        .then()
                .statusCode(expectedStatus);

        if (expectedStatus == 200) {
            Set<String> next = VALID.get(to);
            response.body("status", equalTo(to))
                    .body("allowedNextStatuses", next.isEmpty()
                            ? (org.hamcrest.Matcher<?>) empty()
                            : (org.hamcrest.Matcher<?>) containsInAnyOrder(next.toArray()));
        } else {
            response.body("message", equalTo("Cannot change order status from " + from + " to " + to));
        }
    }

    @Test
    @Tag(TestTags.STATE_TRANSITION)
    @Tag(TestTags.SMOKE)
    @DisplayName("STATE-02 Happy path PENDING → CONFIRMED → SHIPPED → DELIVERED")
    void happyPath() {
        for (String next : List.of("CONFIRMED", "SHIPPED", "DELIVERED")) {
            given().spec(requestSpec).header("Authorization", "Bearer " + adminToken()).body(Map.of("status", next))
                    .when().patch("/api/orders/{id}/status", JOHN_PENDING_ORDER)
                    .then().statusCode(200).body("status", equalTo(next));
        }
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken()).when().get("/api/orders/{id}", JOHN_PENDING_ORDER)
                .then().body("status", equalTo("DELIVERED")).body("allowedNextStatuses", empty());
    }

    @ParameterizedTest(name = "customer cancels a {0} order → {1}")
    @Tag(TestTags.STATE_TRANSITION)
    @DisplayName("STATE-03 Customer cancellation (POST /api/orders/{id}/cancel) depends on the current state")
    @CsvSource({"PENDING, 200", "CONFIRMED, 200", "SHIPPED, 409", "DELIVERED, 409", "CANCELLED, 409"})
    void customerCancel(String from, int expectedStatus) {
        moveSeedOrderTo(from);
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
        .when()
                .post("/api/orders/{id}/cancel", JOHN_PENDING_ORDER)
        .then()
                .statusCode(expectedStatus);
    }

    @Test
    @Tag(TestTags.SECURITY)
    @DisplayName("STATE-04 A customer cannot change status with PATCH → 403")
    void customerCannotPatchStatus() {
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(Map.of("status", "CONFIRMED"))
        .when()
                .patch("/api/orders/{id}/status", JOHN_PENDING_ORDER)
        .then()
                .statusCode(403);
    }

    @ParameterizedTest(name = "status ''{0}'' → 400")
    @Tag(TestTags.EP)
    @DisplayName("STATE-05 Unknown or missing status value → 400")
    @CsvSource({"LOST", "confirmed", "''"})
    void invalidStatusValue(String status) {
        given().spec(requestSpec).header("Authorization", "Bearer " + adminToken())
                .body(Map.of("status", status))
        .when()
                .patch("/api/orders/{id}/status", JOHN_PENDING_ORDER)
        .then()
                .statusCode(400);
    }

    @Test
    @DisplayName("STATE-06 Status change on an unknown order → 404")
    void unknownOrder() {
        given().spec(requestSpec).header("Authorization", "Bearer " + adminToken()).body(Map.of("status", "CONFIRMED"))
                .when().patch("/api/orders/{id}/status", 999)
                .then().statusCode(404);
    }

    /** Uses valid transitions to bring seed order 2 (PENDING) into the wanted state. */
    private static void moveSeedOrderTo(String state) {
        for (String step : PATH_FROM_PENDING.get(state)) {
            given().spec(requestSpec).header("Authorization", "Bearer " + adminToken()).body(Map.of("status", step))
                    .when().patch("/api/orders/{id}/status", JOHN_PENDING_ORDER)
                    .then().statusCode(200);
        }
    }
}
