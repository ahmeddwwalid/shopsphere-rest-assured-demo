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

@DisplayName("Cart API – /api/cart (logged in as john)")
class CartTests extends BaseTest {

    @Test
    @Tag(TestTags.SMOKE)
    @DisplayName("CART-01 A new session starts with an empty cart")
    void emptyCart() {
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
        .when()
                .get("/api/cart")
        .then()
                .spec(jsonResponseSpec)
                .statusCode(200)
                .body("items", empty())
                .body("totalItems", equalTo(0))
                .body("subtotal", money("0"));
    }

    @Test
    @Tag(TestTags.SMOKE)
    @DisplayName("CART-02 Add 2 × headphones → 201, line total and subtotal 12,998.00")
    void addItem() {
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(TestData.cartItem(AURORA_HEADPHONES, 2))
        .when()
                .post("/api/cart")
        .then()
                .statusCode(201)
                .body("items", hasSize(1))
                .body("items[0].productId", equalTo(1))
                .body("items[0].unitPrice", money("6499.00"))
                .body("items[0].quantity", equalTo(2))
                .body("items[0].lineTotal", money("12998.00"))
                .body("totalItems", equalTo(2))
                .body("subtotal", money("12998.00"));
    }

    /** BVA on "quantity per line 1–10": just outside, on and just inside each boundary. */
    @ParameterizedTest(name = "quantity {0} → {1}")
    @Tag(TestTags.BVA)
    @DisplayName("CART-03 Quantity boundaries 0 / 1 / 10 / 11 (product with stock 25)")
    @CsvSource({"-1, 400", "0, 400", "1, 201", "2, 201", "9, 201", "10, 201", "11, 400"})
    void quantityBoundaries(int quantity, int status) {
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(TestData.cartItem(AURORA_HEADPHONES, quantity))
        .when()
                .post("/api/cart")
        .then()
                .statusCode(status);
    }

    @Test
    @DisplayName("CART-04 Adding the same product twice adds up the quantity (2 + 3 = 5)")
    void addSameProductTwice() {
        addToCart(johnToken(), AURORA_HEADPHONES, 2);
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(TestData.cartItem(AURORA_HEADPHONES, 3))
        .when()
                .post("/api/cart")
        .then()
                .statusCode(201)
                .body("items", hasSize(1))
                .body("items[0].quantity", equalTo(5));
    }

    @Test
    @Tag(TestTags.BVA)
    @DisplayName("CART-05 Running total above 10 is rejected (6 + 5 = 11 → 400)")
    void cumulativeQuantityAboveMax() {
        addToCart(johnToken(), AURORA_HEADPHONES, 6);
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(TestData.cartItem(AURORA_HEADPHONES, 5))
        .when()
                .post("/api/cart")
        .then()
                .statusCode(400)
                .body("message", equalTo("Quantity must not exceed 10 per item"));
    }

    @Test
    @Tag(TestTags.EP)
    @DisplayName("CART-06 Out-of-stock product (id 8, stock 0) → 409")
    void outOfStock() {
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(TestData.cartItem(RETRO_CAMERA, 1))
        .when()
                .post("/api/cart")
        .then()
                .statusCode(409)
                .body("message", equalTo("Product 'Instant Retro Camera' is out of stock"));
    }

    @ParameterizedTest(name = "quantity {0} of a product with stock 3 → {1}")
    @Tag(TestTags.BVA)
    @DisplayName("CART-07 Stock boundary on product 11 (stock 3)")
    @CsvSource({"3, 201", "4, 409"})
    void stockBoundary(int quantity, int status) {
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(TestData.cartItem(CLASSIC_SNEAKERS, quantity))
        .when()
                .post("/api/cart")
        .then()
                .statusCode(status);
    }

    @Test
    @DisplayName("CART-08 Insufficient stock counts what is already in the cart (2 + 2 > 3 → 409)")
    void insufficientStockCumulative() {
        addToCart(johnToken(), CLASSIC_SNEAKERS, 2);
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(TestData.cartItem(CLASSIC_SNEAKERS, 2))
        .when()
                .post("/api/cart")
        .then()
                .statusCode(409)
                .body("message", equalTo("Insufficient stock for 'Classic Air Sneakers'. Available: 3"));
    }

    @Test
    @Tag(TestTags.EP)
    @DisplayName("CART-09 Unknown product → 404")
    void unknownProduct() {
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(TestData.cartItem(999, 1))
        .when()
                .post("/api/cart")
        .then()
                .statusCode(404)
                .body("message", equalTo("Product not found with id 999"));
    }

    @Test
    @DisplayName("CART-10 Update quantity of a cart item → 200 and totals recalculated")
    void updateQuantity() {
        long itemId = addToCart(johnToken(), CERAMIC_MUG, 1);
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(Map.of("quantity", 3))
        .when()
                .put("/api/cart/{itemId}", itemId)
        .then()
                .statusCode(200)
                .body("items[0].quantity", equalTo(3))
                .body("items[0].lineTotal", money("2097.00"))
                .body("subtotal", money("2097.00"));
    }

    @ParameterizedTest(name = "update to quantity {0} → {1}")
    @Tag(TestTags.BVA)
    @DisplayName("CART-11 Update quantity boundaries 0 / 10 / 11")
    @CsvSource({"0, 400", "10, 200", "11, 400"})
    void updateQuantityBoundaries(int quantity, int status) {
        long itemId = addToCart(johnToken(), CERAMIC_MUG, 1);
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
                .body(Map.of("quantity", quantity))
        .when()
                .put("/api/cart/{itemId}", itemId)
        .then()
                .statusCode(status);
    }

    @Test
    @DisplayName("CART-12 Remove an item → 200 and the cart is empty")
    void removeItem() {
        long itemId = addToCart(johnToken(), CERAMIC_MUG, 2);
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
        .when()
                .delete("/api/cart/{itemId}", itemId)
        .then()
                .statusCode(200)
                .body("items", empty())
                .body("subtotal", money("0"));
    }

    @Test
    @Tag(TestTags.EP)
    @DisplayName("CART-13 Remove an item that does not exist → 404")
    void removeUnknownItem() {
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
        .when()
                .delete("/api/cart/{itemId}", 99)
        .then()
                .statusCode(404)
                .body("message", equalTo("Cart item not found with id 99"));
    }

    @Test
    @Tag(TestTags.SECURITY)
    @DisplayName("CART-14 A user cannot change another user's cart item → 404")
    void cannotTouchOtherUsersItem() {
        long johnsItem = addToCart(johnToken(), CERAMIC_MUG, 1);
        given().spec(requestSpec).header("Authorization", "Bearer " + saraToken()).body(Map.of("quantity", 2)).when().put("/api/cart/{id}", johnsItem).then().statusCode(404);
        given().spec(requestSpec).header("Authorization", "Bearer " + saraToken()).when().delete("/api/cart/{id}", johnsItem).then().statusCode(404);
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken()).when().get("/api/cart").then().body("items[0].quantity", equalTo(1));
    }

    @Test
    @DisplayName("CART-15 Empty the cart with DELETE /api/cart")
    void clearCart() {
        addToCart(johnToken(), CERAMIC_MUG, 1);
        addToCart(johnToken(), AURORA_HEADPHONES, 1);
        given().spec(requestSpec).header("Authorization", "Bearer " + johnToken())
        .when()
                .delete("/api/cart")
        .then()
                .statusCode(200)
                .body("items", empty())
                .body("totalItems", equalTo(0));
    }
}
