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

import static org.hamcrest.Matchers.*;
import static io.restassured.RestAssured.given;

@DisplayName("Auth API – /api/auth")
class AuthTests extends BaseTest {

    @Test
    @Tag(TestTags.SMOKE)
    @DisplayName("AUTH-01 Register with valid data → 201, JWT returned, role CUSTOMER")
    void registerValidUser() {
        given().spec(requestSpec)
                .body(TestData.register("Mona Ali", "Mona@Example.com", "Mona@1234"))
        .when()
                .post("/api/auth/register")
        .then()
                .spec(jsonResponseSpec)
                .statusCode(201)
                .body("message", equalTo("Registration successful"))
                .body("token", not(emptyOrNullString()))
                .body("tokenType", equalTo("Bearer"))
                .body("expiresInSeconds", equalTo(86400))
                .body("user.id", equalTo(4))
                .body("user.email", equalTo("mona@example.com"))   // stored lower-case
                .body("user.role", equalTo("CUSTOMER"));
    }

    /**
     * EP + BVA on the register rules: name 2–60, valid e-mail, password 8–64 with upper, lower and digit.
     * Each row changes exactly one field from a valid baseline.
     */
    @ParameterizedTest(name = "[{index}] {0}: name=''{1}'' email=''{2}'' pwd=''{3}'' → {4}")
    @Tag(TestTags.EP)
    @Tag(TestTags.BVA)
    @DisplayName("AUTH-02 Register input partitions and boundaries")
    @CsvSource(delimiter = '|', textBlock = """
        valid baseline            | Mona Ali | mona@example.com | Mona@1234  | 201 |
        password 7 chars (BVA)    | Mona Ali | mona@example.com | Abcdef1    | 400 | password
        password 8 chars (BVA)    | Mona Ali | mona@example.com | Abcdefg1   | 201 |
        password no uppercase     | Mona Ali | mona@example.com | mona@1234  | 400 | password
        password no lowercase     | Mona Ali | mona@example.com | MONA@1234  | 400 | password
        password no digit         | Mona Ali | mona@example.com | Mona@abcd  | 400 | password
        name 1 char (BVA)         | M        | mona@example.com | Mona@1234  | 400 | fullName
        name 2 chars (BVA)        | Mo       | mona@example.com | Mona@1234  | 201 |
        email without @           | Mona Ali | mona.example.com | Mona@1234  | 400 | email
        """)
    void registerPartitions(String partition, String name, String email, String password, int status, String errorField) {
        var response = given().spec(requestSpec)
                .body(TestData.register(name, email, password))
                .when().post("/api/auth/register")
                .then().statusCode(status);
        if (errorField != null) {
            response.body("message", equalTo("Validation failed"))
                    .body("fieldErrors", hasKey(errorField));
        }
    }

    @ParameterizedTest(name = "password length {0} → {1}")
    @Tag(TestTags.BVA)
    @DisplayName("AUTH-03 Password max length boundary 64 / 65")
    @CsvSource({"64, 201", "65, 400"})
    void passwordMaxLength(int length, int status) {
        String password = "Aa1" + "x".repeat(length - 3);
        given().spec(requestSpec)
                .body(TestData.register("Long Password", "long@example.com", password))
        .when()
                .post("/api/auth/register")
        .then()
                .statusCode(status);
    }

    @ParameterizedTest(name = "duplicate e-mail ''{0}'' → 409")
    @Tag(TestTags.EP)
    @DisplayName("AUTH-04 Register with an existing e-mail (case-insensitive) → 409")
    @CsvSource({"john@shop.com", "JOHN@Shop.com"})
    void registerDuplicateEmail(String email) {
        given().spec(requestSpec)
                .body(TestData.register("John Again", email, "John@1234"))
        .when()
                .post("/api/auth/register")
        .then()
                .statusCode(409)
                .body("message", equalTo("Email is already registered"));
    }

    @ParameterizedTest(name = "{0} logs in as {2}")
    @Tag(TestTags.SMOKE)
    @DisplayName("AUTH-05 Login with each seed account → 200 and correct role")
    @CsvSource({
            "admin@shop.com, Admin@123, ADMIN",
            "john@shop.com,  John@1234, CUSTOMER",
            "sara@shop.com,  Sara@1234, CUSTOMER"})
    void loginOk(String email, String password, String role) {
        given().spec(requestSpec)
                .body(Map.of("email", email, "password", password))
        .when()
                .post("/api/auth/login")
        .then()
                .spec(jsonResponseSpec)
                .statusCode(200)
                .body("message", equalTo("Login successful"))
                .body("token", matchesPattern("^[\\w-]+\\.[\\w-]+\\.[\\w-]+$"))   // header.payload.signature
                .body("user.email", equalTo(email))
                .body("user.role", equalTo(role));
    }

    @ParameterizedTest(name = "{2}")
    @Tag(TestTags.EP)
    @DisplayName("AUTH-06 Login with wrong credentials → 401")
    @CsvSource({
            "john@shop.com,    Wrong@1234, wrong password",
            "nobody@shop.com,  John@1234,  unknown e-mail",
            "john@shop.com,    john@1234,  password is case-sensitive"})
    void loginWrongCredentials(String email, String password, String why) {
        given().spec(requestSpec)
                .body(Map.of("email", email, "password", password))
        .when()
                .post("/api/auth/login")
        .then()
                .statusCode(401)
                .body("message", equalTo("Invalid email or password"))
                .body("token", nullValue());
    }

    @Test
    @DisplayName("AUTH-07 Token from login works on GET /api/auth/me")
    void meWithToken() {
        String token = login(JOHN_EMAIL, JOHN_PASSWORD);
        given().spec(requestSpec).header("Authorization", "Bearer " + token)
        .when()
                .get("/api/auth/me")
        .then()
                .statusCode(200)
                .body("id", equalTo(2))
                .body("fullName", equalTo("John Carter"))
                .body("email", equalTo(JOHN_EMAIL))
                .body("role", equalTo("CUSTOMER"));
    }

    @Test
    @DisplayName("AUTH-08 A newly registered user can log in immediately")
    void registerThenLogin() {
        given().spec(requestSpec).body(TestData.register("Omar Khaled", "omar@example.com", "Omar@2024"))
                .post("/api/auth/register").then().statusCode(201);

        given().spec(requestSpec)
                .body(Map.of("email", "omar@example.com", "password", "Omar@2024"))
        .when()
                .post("/api/auth/login")
        .then()
                .statusCode(200)
                .body("user.fullName", equalTo("Omar Khaled"));
    }
}
