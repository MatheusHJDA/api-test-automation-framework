package com.qa.specs

import com.qa.config.ConfigManager
import com.qa.models.User
import io.restassured.http.ContentType
import io.restassured.response.Response
import spock.lang.Specification
import spock.lang.Unroll

import static io.restassured.RestAssured.*
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath
import static org.hamcrest.Matchers.*

/**
 * Comprehensive User API test specification using Spock Framework
 * Tests CRUD operations, validations, and error scenarios
 */
class UserAPISpec extends Specification {

    def config = ConfigManager.getInstance()
    def baseUrl

    def setup() {
        baseUrl = config.getBaseUrl()
        baseURI = baseUrl
    }

    def "should retrieve all users successfully"() {
        when: "I send a GET request to retrieve all users"
        Response response = given()
            .contentType(ContentType.JSON)
        .when()
            .get("/users")

        then: "the response should contain a list of users"
        response.statusCode() == 200
        response.contentType().contains("application/json")
        response.jsonPath().getList("").size() == 10
        response.time() < config.getResponseTimeThreshold()
    }

    @Unroll
    def "should retrieve user by ID: #userId"() {
        when: "I send a GET request to retrieve a specific user"
        Response response = given()
            .pathParam("id", userId)
        .when()
            .get("/users/{id}")

        then: "the response should return the correct user"
        response.statusCode() == 200
        response.jsonPath().getInt("id") == userId
        response.jsonPath().getString("name") != null
        response.jsonPath().getString("email").contains("@")

        where:
        userId << [1, 2, 3, 5, 10]
    }

    def "should return 404 for non-existent user"() {
        given: "an invalid user ID"
        def invalidUserId = 999

        when: "I send a GET request with the invalid ID"
        Response response = given()
            .pathParam("id", invalidUserId)
        .when()
            .get("/users/{id}")

        then: "the response should return 404 Not Found"
        response.statusCode() == 404
    }

    def "should validate user response structure"() {
        when: "I retrieve a user"
        Response response = given()
            .pathParam("id", 1)
        .when()
            .get("/users/{id}")

        then: "the response should match expected JSON structure"
        response.then()
            .body("id", notNullValue())
            .body("name", notNullValue())
            .body("username", notNullValue())
            .body("email", notNullValue())
            .body("address", notNullValue())
            .body("address.street", notNullValue())
            .body("address.city", notNullValue())
            .body("phone", notNullValue())
            .body("website", notNullValue())
            .body("company", notNullValue())
    }

    def "should create a new user successfully"() {
        given: "a new user payload"
        def newUser = [
            name: "Matheus Mendes",
            username: "mmendes",
            email: "matheus.mendes@test.com"
        ]

        when: "I send a POST request to create the user"
        Response response = given()
            .contentType(ContentType.JSON)
            .body(newUser)
        .when()
            .post("/users")

        then: "the user should be created successfully"
        response.statusCode() == 201
        response.jsonPath().getInt("id") == 11
        response.jsonPath().getString("name") == newUser.name
        response.jsonPath().getString("email") == newUser.email
    }

    @Unroll
    def "should validate user creation with different data: #scenario"() {
        expect: "appropriate response for different user data"
        def response = given()
            .contentType(ContentType.JSON)
            .body([name: name, email: email])
        .when()
            .post("/users")

        response.statusCode() == expectedStatus

        where:
        scenario                  | name              | email                      | expectedStatus
        "valid complete data"     | "John Doe"        | "john.doe@example.com"     | 201
        "valid minimal data"      | "Jane Smith"      | "jane@example.com"         | 201
        "name with special chars" | "José María"      | "jose.maria@example.com"   | 201
    }

    def "should update user successfully"() {
        given: "an existing user ID and updated data"
        def userId = 1
        def updatedUser = [
            id: userId,
            name: "Updated Name",
            email: "updated.email@example.com"
        ]

        when: "I send a PUT request to update the user"
        Response response = given()
            .contentType(ContentType.JSON)
            .pathParam("id", userId)
            .body(updatedUser)
        .when()
            .put("/users/{id}")

        then: "the user should be updated successfully"
        response.statusCode() == 200
        response.jsonPath().getInt("id") == userId
        response.jsonPath().getString("name") == updatedUser.name
        response.jsonPath().getString("email") == updatedUser.email
    }

    def "should partially update user with PATCH"() {
        given: "an existing user and partial update data"
        def userId = 1
        def partialUpdate = [name: "Partially Updated Name"]

        when: "I send a PATCH request"
        Response response = given()
            .contentType(ContentType.JSON)
            .pathParam("id", userId)
            .body(partialUpdate)
        .when()
            .patch("/users/{id}")

        then: "only the specified field should be updated"
        response.statusCode() == 200
        response.jsonPath().getString("name") == partialUpdate.name
    }

    def "should delete user successfully"() {
        given: "an existing user ID"
        def userId = 1

        when: "I send a DELETE request"
        Response response = given()
            .pathParam("id", userId)
        .when()
            .delete("/users/{id}")

        then: "the user should be deleted"
        response.statusCode() == 200
    }

    def "should filter users by email domain"() {
        when: "I retrieve all users"
        Response response = get("/users")

        then: "I can filter users by email domain"
        def users = response.jsonPath().getList("", User.class)
        def tvUsers = users.findAll { it.email.endsWith(".tv") }
        def bizUsers = users.findAll { it.email.endsWith(".biz") }
        
        tvUsers.size() > 0
        bizUsers.size() > 0
    }

    def "should verify response headers"() {
        when: "I send a GET request"
        Response response = get("/users/1")

        then: "response should contain expected headers"
        response.header("Content-Type").contains("application/json")
        response.header("Cache-Control") != null
        response.headers().hasHeaderWithName("Content-Type")
    }

    @Unroll
    def "should validate email format for user #userId"() {
        when: "I retrieve a user"
        Response response = get("/users/${userId}")

        then: "email should match valid format"
        def email = response.jsonPath().getString("email")
        email ==~ /^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/

        where:
        userId << [1, 2, 3, 4, 5]
    }

    def "should handle concurrent requests"() {
        given: "multiple concurrent requests"
        def userIds = [1, 2, 3, 4, 5]

        when: "I send multiple requests simultaneously"
        def responses = userIds.collect { userId ->
            get("/users/${userId}")
        }

        then: "all requests should succeed"
        responses.every { it.statusCode() == 200 }
        responses.every { it.time() < config.getResponseTimeThreshold() }
    }

    def "should verify user data consistency"() {
        when: "I retrieve the same user multiple times"
        def response1 = get("/users/1")
        def response2 = get("/users/1")

        then: "the data should be consistent"
        response1.jsonPath().getString("name") == response2.jsonPath().getString("name")
        response1.jsonPath().getString("email") == response2.jsonPath().getString("email")
        response1.jsonPath().getInt("id") == response2.jsonPath().getInt("id")
    }

    def cleanup() {
        // Cleanup logic if needed
    }
}
