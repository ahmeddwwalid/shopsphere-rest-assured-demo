package com.shop.apitests.base;

import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.config.JsonConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.filter.log.LogDetail;
import io.restassured.http.ContentType;
import io.restassured.path.json.config.JsonPathConfig;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.hamcrest.Matcher;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Common setup for every test class.
 *
 * <ul>
 *   <li>Base URI comes from {@code -DbaseUrl=...}, else the {@code BASE_URL} environment variable,
 *       else {@code http://localhost:8080}.</li>
 *   <li>Before each test the backend data is reset ({@code POST /api/test/reset}) so ids start at 1
 *       and every test sees the same seed data.</li>
 *   <li>Request and response are logged to the console only when an assertion fails.</li>
 *   <li>Every request/response is attached to the Allure report.</li>
 * </ul>
 */
public abstract class BaseTest {

    public static final String DEFAULT_BASE_URL = "http://localhost:8080";

    // Seed accounts (see docs/SUT-API-REFERENCE.md section 7)
    public static final String ADMIN_EMAIL = "admin@shop.com";
    public static final String ADMIN_PASSWORD = "Admin@123";
    public static final String JOHN_EMAIL = "john@shop.com";
    public static final String JOHN_PASSWORD = "John@1234";
    public static final String SARA_EMAIL = "sara@shop.com";
    public static final String SARA_PASSWORD = "Sara@1234";

    /** JSON request spec: base URI, JSON content type, Allure filter. */
    protected static RequestSpecification requestSpec;
    /** Every API response must be JSON and come back reasonably fast. */
    protected static ResponseSpecification jsonResponseSpec;

    // Tokens stay valid across resets: the JWT holds the e-mail and the seed users are re-created with the same e-mails.
    private static final Map<String, String> TOKEN_CACHE = new ConcurrentHashMap<>();
    private static volatile boolean backendChecked;

    @BeforeAll
    static void configureRestAssured() {
        RestAssured.baseURI = resolveBaseUrl();
        // Money comes back as JSON decimals (e.g. 400.00). Read them as BigDecimal so 400.00 == 400 exactly.
        RestAssured.config = RestAssuredConfig.config()
                .jsonConfig(JsonConfig.jsonConfig().numberReturnType(JsonPathConfig.NumberReturnType.BIG_DECIMAL));
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails(LogDetail.ALL);

        requestSpec = new RequestSpecBuilder()
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .addFilter(new AllureRestAssured())
                .build();

        jsonResponseSpec = new ResponseSpecBuilder()
                .expectContentType(ContentType.JSON)
                .expectResponseTime(lessThan(Duration.ofSeconds(5).toMillis()))
                .build();

        checkBackendIsUp();
    }

    @BeforeEach
    void resetTestData() {
        given().spec(requestSpec)
        .when()
                .post("/api/test/reset")
        .then()
                .statusCode(200)
                .body("message", equalTo("Test data has been reset"));
    }

    // ------------------------------------------------------------------ request helpers

    /** Anonymous JSON request. */
    protected static RequestSpecification anonymous() {
        return given().spec(requestSpec);
    }

    /** JSON request authenticated with a Bearer token. */
    protected static RequestSpecification withToken(String token) {
        return given().spec(requestSpec).header("Authorization", "Bearer " + token);
    }

    protected static RequestSpecification asAdmin() { return withToken(adminToken()); }
    protected static RequestSpecification asJohn()  { return withToken(johnToken()); }
    protected static RequestSpecification asSara()  { return withToken(saraToken()); }

    protected static String adminToken() { return tokenFor(ADMIN_EMAIL, ADMIN_PASSWORD); }
    protected static String johnToken()  { return tokenFor(JOHN_EMAIL, JOHN_PASSWORD); }
    protected static String saraToken()  { return tokenFor(SARA_EMAIL, SARA_PASSWORD); }

    /** Logs in once per user and caches the JWT. */
    protected static String tokenFor(String email, String password) {
        return TOKEN_CACHE.computeIfAbsent(email, e -> login(e, password));
    }

    /** POST /api/auth/login and return the token (no caching). */
    protected static String login(String email, String password) {
        return given().spec(requestSpec)
                .body(Map.of("email", email, "password", password))
        .when()
                .post("/api/auth/login")
        .then()
                .statusCode(200)
                .extract().path("token");
    }

    // ------------------------------------------------------------------ flow helpers (test setup through the API)

    /** Admin creates a product with an exact price and returns its id (used for boundary prices). */
    protected static long createProduct(String price, int stock) {
        Map<String, Object> body = TestData.validProduct();
        body.put("name", "Boundary product " + price);
        body.put("price", new BigDecimal(price));
        body.put("stock", stock);
        return asAdmin().body(body)
                .when().post("/api/products")
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");
    }

    /** Adds a product to the given user's cart and returns the cart-item id. */
    protected static long addToCart(String token, long productId, int quantity) {
        return withToken(token).body(TestData.cartItem(productId, quantity))
                .when().post("/api/cart")
                .then().statusCode(201)
                .extract().jsonPath().getLong("items.find { it.productId == " + productId + " }.id");
    }

    /** Places an order from the user's current cart and returns the new order id. */
    protected static long placeOrder(String token, Map<String, Object> orderBody) {
        return withToken(token).body(orderBody)
                .when().post("/api/orders")
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");
    }

    protected static int stockOf(long productId) {
        return anonymous().when().get("/api/products/{id}", productId)
                .then().statusCode(200)
                .extract().path("stock");
    }

    // ------------------------------------------------------------------ assertion helpers

    /** Compares money by value, ignoring scale: money("400") matches 400.00. */
    protected static Matcher<BigDecimal> money(String expected) {
        return comparesEqualTo(new BigDecimal(expected));
    }

    // ------------------------------------------------------------------ internals

    static String resolveBaseUrl() {
        String fromProperty = System.getProperty("baseUrl");
        if (fromProperty != null && !fromProperty.isBlank()) return fromProperty.trim();
        String fromEnv = System.getenv("BASE_URL");
        if (fromEnv != null && !fromEnv.isBlank()) return fromEnv.trim();
        return DEFAULT_BASE_URL;
    }

    /** Fails fast with a readable message instead of 100 "Connection refused" stack traces. */
    private static synchronized void checkBackendIsUp() {
        if (backendChecked) return;
        try {
            String status = given().when().get("/api/health").then().extract().path("status");
            if (!"UP".equals(status)) fail("Backend at " + RestAssured.baseURI + " is not healthy (status=" + status + ")");
        } catch (Exception e) {
            fail("Cannot reach the backend at " + RestAssured.baseURI + ". Start it first: "
                    + "cd backend && mvnw spring-boot:run \"-Dspring-boot.run.profiles=test\"  (" + e.getMessage() + ")");
        }
        backendChecked = true;
    }
}
