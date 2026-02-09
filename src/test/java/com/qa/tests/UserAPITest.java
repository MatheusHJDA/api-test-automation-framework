package com.qa.tests;

import com.qa.config.ConfigManager;
import com.qa.models.User;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static io.restassured.RestAssured.*;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * JUnit 5 based API tests demonstrating alternative testing approach
 * Complements Spock tests with JUnit-specific features
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("User API Tests - JUnit 5")
public class UserAPITest {

    private static ConfigManager config;
    private static String baseUrl;

    @BeforeAll
    static void setupAll() {
        config = ConfigManager.getInstance();
        baseUrl = config.getBaseUrl();
        baseURI = baseUrl;
    }

    @Test
    @Order(1)
    @DisplayName("Should retrieve all users successfully")
    @Tag("smoke")
    void testGetAllUsers() {
        Response response = given()
            .when()
                .get("/users")
            .then()
                .statusCode(200)
                .contentType("application/json; charset=utf-8")
                .body("size()", equalTo(10))
            .extract()
                .response();

        assertTrue(response.time() < config.getResponseTimeThreshold(),
                "Response time should be under threshold");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5})
    @DisplayName("Should retrieve user by ID")
    @Tag("smoke")
    void testGetUserById(int userId) {
        given()
            .pathParam("id", userId)
        .when()
            .get("/users/{id}")
        .then()
            .statusCode(200)
            .body("id", equalTo(userId))
            .body("name", notNullValue())
            .body("email", containsString("@"));
    }

    @Test
    @Order(2)
    @DisplayName("Should return 404 for non-existent user")
    @Tag("negative")
    void testGetNonExistentUser() {
        given()
            .pathParam("id", 999)
        .when()
            .get("/users/{id}")
        .then()
            .statusCode(404);
    }

    @Test
    @Order(3)
    @DisplayName("Should create new user successfully")
    @Tag("smoke")
    void testCreateUser() {
        String requestBody = """
            {
                "name": "Matheus Mendes",
                "username": "mmendes",
                "email": "matheus@qatest.com"
            }
            """;

        Response response = given()
            .contentType("application/json")
            .body(requestBody)
        .when()
            .post("/users")
        .then()
            .statusCode(201)
            .body("name", equalTo("Matheus Mendes"))
            .body("email", equalTo("matheus@qatest.com"))
        .extract()
            .response();

        // Additional assertions
        User createdUser = response.as(User.class);
        assertNotNull(createdUser.getId());
        assertEquals("Matheus Mendes", createdUser.getName());
    }

    @ParameterizedTest
    @CsvSource({
        "John Doe, john@example.com, 201",
        "Jane Smith, jane@example.com, 201",
        "Bob Wilson, bob@example.com, 201"
    })
    @DisplayName("Should create users with different data")
    @Tag("data-driven")
    void testCreateUserWithDifferentData(String name, String email, int expectedStatus) {
        String requestBody = String.format("""
            {
                "name": "%s",
                "email": "%s"
            }
            """, name, email);

        given()
            .contentType("application/json")
            .body(requestBody)
        .when()
            .post("/users")
        .then()
            .statusCode(expectedStatus)
            .body("name", equalTo(name))
            .body("email", equalTo(email));
    }

    @Test
    @Order(4)
    @DisplayName("Should update user successfully")
    void testUpdateUser() {
        String updateBody = """
            {
                "id": 1,
                "name": "Updated Name",
                "email": "updated@example.com"
            }
            """;

        given()
            .contentType("application/json")
            .pathParam("id", 1)
            .body(updateBody)
        .when()
            .put("/users/{id}")
        .then()
            .statusCode(200)
            .body("name", equalTo("Updated Name"))
            .body("email", equalTo("updated@example.com"));
    }

    @Test
    @Order(5)
    @DisplayName("Should delete user successfully")
    void testDeleteUser() {
        given()
            .pathParam("id", 1)
        .when()
            .delete("/users/{id}")
        .then()
            .statusCode(200);
    }

    @Test
    @DisplayName("Should validate user response structure")
    @Tag("schema")
    void testUserResponseStructure() {
        given()
            .pathParam("id", 1)
        .when()
            .get("/users/{id}")
        .then()
            .statusCode(200)
            .body("$", hasKey("id"))
            .body("$", hasKey("name"))
            .body("$", hasKey("email"))
            .body("$", hasKey("address"))
            .body("address", hasKey("city"))
            .body("address", hasKey("street"));
    }

    @RepeatedTest(3)
    @DisplayName("Should handle concurrent requests")
    void testConcurrentRequests() {
        Response response = get("/users/1");
        
        assertEquals(200, response.statusCode());
        assertTrue(response.time() < config.getResponseTimeThreshold());
    }

    @Test
    @DisplayName("Should validate response headers")
    void testResponseHeaders() {
        Response response = get("/users/1");
        
        assertTrue(response.header("Content-Type").contains("application/json"));
        assertNotNull(response.header("Cache-Control"));
    }

    @Nested
    @DisplayName("Email Validation Tests")
    class EmailValidationTests {
        
        @Test
        @DisplayName("Should validate email format")
        void testEmailFormat() {
            Response response = get("/users/1");
            String email = response.jsonPath().getString("email");
            
            assertTrue(email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"),
                    "Email should be in valid format");
        }

        @ParameterizedTest
        @ValueSource(ints = {1, 2, 3, 4, 5})
        @DisplayName("Should validate email contains @ symbol")
        void testEmailContainsAtSymbol(int userId) {
            String email = get("/users/" + userId)
                    .jsonPath()
                    .getString("email");
            
            assertTrue(email.contains("@"), "Email should contain @ symbol");
        }
    }

    @AfterAll
    static void tearDownAll() {
        // Cleanup if needed
    }
}
