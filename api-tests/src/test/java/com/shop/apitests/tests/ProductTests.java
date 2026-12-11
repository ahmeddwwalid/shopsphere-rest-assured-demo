package com.shop.apitests.tests;

import com.shop.apitests.base.BaseTest;
import com.shop.apitests.base.TestData;
import com.shop.apitests.base.TestTags;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static com.shop.apitests.base.TestData.*;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static io.restassured.RestAssured.given;

@DisplayName("Product API – /api/products")
class ProductTests extends BaseTest {

    // ------------------------------------------------------------------ list / search / filter / sort

    @Test
    @Tag(TestTags.SMOKE)
    @DisplayName("PROD-01 List products: first page of 12 out of 24")
    void listDefaultPage() {
        given().spec(requestSpec)
        .when()
                .get("/api/products")
        .then()
                .spec(jsonResponseSpec)
                .statusCode(200)
                .body("content", hasSize(12))
                .body("page", equalTo(0))
                .body("size", equalTo(12))
                .body("totalElements", equalTo(SEED_PRODUCT_COUNT))
                .body("totalPages", equalTo(2))
                .body("last", equalTo(false))
                .body("content[0].name", equalTo("Aurora Wireless Headphones"));
    }

    @Test
    @Tag(TestTags.EP)
    @DisplayName("PROD-02 Search 'headphones' matches name/description, case-insensitive")
    void searchByKeyword() {
        given().spec(requestSpec)
                .queryParam("search", "HeadPhones")
        .when()
                .get("/api/products")
        .then()
                .statusCode(200)
                .body("totalElements", equalTo(3))
                .body("content.id", contains(1, 2, 3));
    }

    @Test
    @Tag(TestTags.EP)
    @DisplayName("PROD-03 Search with no match returns an empty page (not 404)")
    void searchNoMatch() {
        given().spec(requestSpec)
                .queryParam("search", "unicorn-xyz")
        .when()
                .get("/api/products")
        .then()
                .statusCode(200)
                .body("content", empty())
                .body("totalElements", equalTo(0));
    }

    @ParameterizedTest(name = "category=''{0}'' → {1} products")
    @Tag(TestTags.EP)
    @DisplayName("PROD-04 Filter by category (case-insensitive)")
    @CsvSource({"Footwear, 4", "footwear, 4", "Electronics, 8", "Home & Living, 3", "Toys, 0"})
    void filterByCategory(String category, int expected) {
        given().spec(requestSpec)
                .queryParam("category", category)
                .queryParam("size", 100)
        .when()
                .get("/api/products")
        .then()
                .statusCode(200)
                .body("totalElements", equalTo(expected))
                .body("content.category", everyItem(equalToIgnoringCase(category)));
    }

    @Test
    @Tag(TestTags.BVA)
    @DisplayName("PROD-05 Price range is inclusive at both ends (min = max = 4199 → 1 product)")
    void priceRangeInclusive() {
        given().spec(requestSpec)
                .queryParam("minPrice", "4199.00")
                .queryParam("maxPrice", "4199.00")
        .when()
                .get("/api/products")
        .then()
                .statusCode(200)
                .body("totalElements", equalTo(1))
                .body("content[0].name", equalTo("Teal Suede Loafers"));
    }

    @Test
    @Tag(TestTags.EP)
    @DisplayName("PROD-06 Combined filters: Footwear, 4000–6000, in stock, cheapest first")
    void combinedFilters() {
        List<BigDecimal> prices = given().spec(requestSpec)
                .queryParam("category", "Footwear")
                .queryParam("minPrice", 4000)
                .queryParam("maxPrice", 6000)
                .queryParam("inStock", true)
                .queryParam("sort", "price_asc")
        .when()
                .get("/api/products")
        .then()
                .statusCode(200)
                .body("totalElements", equalTo(4))
                .body("content.inStock", everyItem(is(true)))
                .extract().jsonPath().getList("content.price", BigDecimal.class);
        assertSorted(prices, Comparator.naturalOrder());
    }

    @Test
    @Tag(TestTags.EP)
    @DisplayName("PROD-07 inStock=true hides the out-of-stock camera (23 of 24)")
    void inStockFilter() {
        given().spec(requestSpec)
                .queryParam("inStock", true)
                .queryParam("size", 100)
        .when()
                .get("/api/products")
        .then()
                .statusCode(200)
                .body("totalElements", equalTo(23))
                .body("content.id", not(hasItem((int) RETRO_CAMERA)))
                .body("content.stock", everyItem(greaterThan(0)));
    }

    @ParameterizedTest(name = "sort={0} → first item ''{1}''")
    @Tag(TestTags.EP)
    @DisplayName("PROD-08 Each sort option orders the catalogue correctly")
    @CsvSource({
            "price_asc,  Ceramic Morning Mug",
            "price_desc, UltraBook Pro 14\" Laptop",
            "rating,     Studio Pro Over-Ear Headphones",
            "name,       Aurora Wireless Headphones"})
    void sortOptions(String sort, String firstName) {
        var json = given().spec(requestSpec)
                .queryParam("sort", sort)
                .queryParam("size", 100)
        .when()
                .get("/api/products")
        .then()
                .statusCode(200)
                .body("content[0].name", equalTo(firstName))
                .extract().jsonPath();

        switch (sort) {
            case "price_asc" -> assertSorted(json.getList("content.price", BigDecimal.class), Comparator.naturalOrder());
            case "price_desc" -> assertSorted(json.getList("content.price", BigDecimal.class), Comparator.reverseOrder());
            case "rating" -> assertSorted(json.getList("content.rating", BigDecimal.class), Comparator.reverseOrder());
            default -> { /* name order is checked by the first item */ }
        }
    }

    /** BVA on paging (size 1–100, page ≥ 0) + EP on invalid filter/sort values. */
    @ParameterizedTest(name = "[{index}] {0}={1} → {2}")
    @Tag(TestTags.BVA)
    @Tag(TestTags.EP)
    @DisplayName("PROD-09 Query parameter validation")
    @CsvSource({
            "size,     0,      400",
            "size,     1,      200",
            "size,     100,    200",
            "size,     101,    400",
            "page,     -1,     400",
            "page,     0,      200",
            "minPrice, -1,     400",
            "maxPrice, -0.01,  400",
            "sort,     cheap,  400",
            "page,     abc,    400"})
    void queryParamValidation(String param, String value, int status) {
        given().spec(requestSpec)
                .queryParam(param, value)
        .when()
                .get("/api/products")
        .then()
                .statusCode(status);
    }

    @Test
    @Tag(TestTags.EP)
    @DisplayName("PROD-10 minPrice greater than maxPrice → 400 with message")
    void minGreaterThanMax() {
        given().spec(requestSpec)
                .queryParam("minPrice", 5000)
                .queryParam("maxPrice", 1000)
        .when()
                .get("/api/products")
        .then()
                .statusCode(400)
                .body("message", equalTo("minPrice cannot be greater than maxPrice"));
    }

    // ------------------------------------------------------------------ get by id

    @Test
    @Tag(TestTags.SMOKE)
    @DisplayName("PROD-11 Get product 1 by id → 200 with full details")
    void getById() {
        given().spec(requestSpec)
        .when()
                .get("/api/products/{id}", AURORA_HEADPHONES)
        .then()
                .spec(jsonResponseSpec)
                .statusCode(200)
                .body("id", equalTo(1))
                .body("name", equalTo("Aurora Wireless Headphones"))
                .body("price", money("6499.00"))
                .body("stock", equalTo(25))
                .body("inStock", equalTo(true))
                .body("category", equalTo("Electronics"));
    }

    @Test
    @Tag(TestTags.EP)
    @DisplayName("PROD-12 Unknown product id → 404 with message")
    void getUnknownId() {
        given().spec(requestSpec)
        .when()
                .get("/api/products/{id}", 999)
        .then()
                .statusCode(404)
                .body("status", equalTo(404))
                .body("message", equalTo("Product not found with id 999"))
                .body("path", equalTo("/api/products/999"));
    }

    @Test
    @Tag(TestTags.EP)
    @DisplayName("PROD-13 Non-numeric product id → 400")
    void getNonNumericId() {
        given().spec(requestSpec).when().get("/api/products/abc").then().statusCode(400);
    }

    @Test
    @DisplayName("PROD-14 Categories endpoint lists the 6 categories alphabetically")
    void categories() {
        given().spec(requestSpec)
        .when()
                .get("/api/products/categories")
        .then()
                .statusCode(200)
                .body("$", contains("Accessories", "Beauty", "Electronics", "Fashion", "Footwear", "Home & Living"));
    }

    // ------------------------------------------------------------------ admin create / update / delete

    @Test
    @Tag(TestTags.SMOKE)
    @DisplayName("PROD-15 Admin creates a product → 201, then it can be fetched")
    void adminCreatesProduct() {
        int id = given().spec(requestSpec).header("Authorization", "Bearer " + adminToken())
                .body(TestData.validProduct())
        .when()
                .post("/api/products")
        .then()
                .statusCode(201)
                .body("id", equalTo(25))
                .body("name", equalTo("Noise Cancelling Earbuds"))
                .body("price", money("3299.00"))
                .body("inStock", equalTo(true))
                .extract().path("id");

        given().spec(requestSpec).when().get("/api/products/{id}", id)
                .then().statusCode(200).body("name", equalTo("Noise Cancelling Earbuds"));
    }

    @Test
    @DisplayName("PROD-16 Admin updates a product → 200 and the change is persisted")
    void adminUpdatesProduct() {
        Map<String, Object> body = TestData.validProduct();
        body.put("name", "Aurora Wireless Headphones v2");
        body.put("price", new BigDecimal("5999.50"));
        body.put("stock", 7);

        given().spec(requestSpec).header("Authorization", "Bearer " + adminToken())
                .body(body)
        .when()
                .put("/api/products/{id}", AURORA_HEADPHONES)
        .then()
                .statusCode(200)
                .body("id", equalTo(1))
                .body("name", equalTo("Aurora Wireless Headphones v2"))
                .body("price", money("5999.50"));

        given().spec(requestSpec).when().get("/api/products/{id}", AURORA_HEADPHONES)
                .then().body("stock", equalTo(7));
    }

    @Test
    @DisplayName("PROD-17 Admin deletes a product → 200, afterwards it is 404 and hidden from the list")
    void adminDeletesProduct() {
        given().spec(requestSpec).header("Authorization", "Bearer " + adminToken())
        .when()
                .delete("/api/products/{id}", AURORA_HEADPHONES)
        .then()
                .statusCode(200)
                .body("message", equalTo("Product 1 deleted successfully"));

        given().spec(requestSpec).when().get("/api/products/{id}", AURORA_HEADPHONES).then().statusCode(404);
        given().spec(requestSpec).when().get("/api/products")
                .then().body("totalElements", equalTo(SEED_PRODUCT_COUNT - 1));
    }

    @Test
    @DisplayName("PROD-18 Updating or deleting an unknown product → 404")
    void updateDeleteUnknown() {
        given().spec(requestSpec).header("Authorization", "Bearer " + adminToken()).body(TestData.validProduct()).when().put("/api/products/999").then().statusCode(404);
        given().spec(requestSpec).header("Authorization", "Bearer " + adminToken()).when().delete("/api/products/999").then().statusCode(404);
    }

    static Stream<Arguments> productValidationCases() {
        List<Arguments> cases = new ArrayList<>();
        //            description                    body                                                 status field
        cases.add(Arguments.of("price 0 (BVA)",        productWith("price", new BigDecimal("0")),          400, "price"));
        cases.add(Arguments.of("price 0.01 (BVA)",     productWith("price", new BigDecimal("0.01")),       201, null));
        cases.add(Arguments.of("price 3 decimals",     productWith("price", new BigDecimal("10.999")),     400, "price"));
        cases.add(Arguments.of("price 1000000 (BVA)",  productWith("price", new BigDecimal("1000000.00")), 201, null));
        cases.add(Arguments.of("price 1000000.01",     productWith("price", new BigDecimal("1000000.01")), 400, "price"));
        cases.add(Arguments.of("stock -1 (BVA)",       productWith("stock", -1),                           400, "stock"));
        cases.add(Arguments.of("stock 0 (BVA)",        productWith("stock", 0),                            201, null));
        cases.add(Arguments.of("name 1 char (BVA)",    productWith("name", "A"),                           400, "name"));
        cases.add(Arguments.of("name 2 chars (BVA)",   productWith("name", "AB"),                          201, null));
        cases.add(Arguments.of("category missing",     productWith("category", null),                      400, "category"));
        cases.add(Arguments.of("rating 5.1 (BVA)",     productWith("rating", 5.1),                         400, "rating"));
        cases.add(Arguments.of("price missing",        productWith("price", null),                         400, "price"));
        return cases.stream();
    }

    @ParameterizedTest(name = "[{index}] {0} → {2}")
    @MethodSource("productValidationCases")
    @Tag(TestTags.BVA)
    @Tag(TestTags.EP)
    @DisplayName("PROD-19 Product validation rules (admin create)")
    void productValidation(String description, Map<String, Object> body, int status, String errorField) {
        var response = given().spec(requestSpec).header("Authorization", "Bearer " + adminToken()).body(body)
                .when().post("/api/products")
                .then().statusCode(status);
        if (errorField != null) {
            response.body("message", equalTo("Validation failed"))
                    .body("fieldErrors." + errorField, not(emptyOrNullString()));
        }
    }

    // ------------------------------------------------------------------ helpers

    private static <T> void assertSorted(List<T> values, Comparator<T> order) {
        List<T> sorted = new ArrayList<>(values);
        sorted.sort(order);
        assertEquals(sorted, values, "List is not sorted as expected");
    }
}
