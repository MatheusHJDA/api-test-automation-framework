package com.qa.specs

import com.qa.config.ConfigManager
import com.qa.helpers.DatabaseHelper
import io.restassured.http.ContentType
import io.restassured.response.Response
import spock.lang.Ignore
import spock.lang.Shared
import spock.lang.Specification
import spock.lang.Unroll

import static io.restassured.RestAssured.*

/**
 * Database validation test specification
 * Demonstrates integration between API testing and database validation
 * 
 * Note: These tests are marked as @Ignore by default as they require
 * a configured MySQL database. Remove @Ignore and configure database
 * in config.properties to run these tests.
 */
@Ignore("Database tests require MySQL configuration")
class DatabaseValidationSpec extends Specification {

    @Shared
    ConfigManager config = ConfigManager.getInstance()
    
    @Shared
    DatabaseHelper dbHelper
    
    def baseUrl

    def setupSpec() {
        // This runs once before all tests
        dbHelper = new DatabaseHelper()
        try {
            dbHelper.connect()
        } catch (Exception e) {
            println "Database connection failed: ${e.message}"
            println "Skipping database validation tests"
        }
    }

    def setup() {
        baseUrl = config.getBaseUrl()
        baseURI = baseUrl
    }

    def "should verify user exists in database after API creation"() {
        given: "a new user payload"
        def newUser = [
            name: "Database Test User",
            username: "dbtestuser",
            email: "dbtest@example.com"
        ]

        when: "I create user via API"
        Response response = given()
            .contentType(ContentType.JSON)
            .body(newUser)
        .when()
            .post("/users")

        and: "I check database for the user"
        def userId = response.jsonPath().getInt("id")
        def dbRecord = dbHelper.getRecord("users", "id = ${userId}")

        then: "user should exist in database with matching data"
        response.statusCode() == 201
        dbRecord != null
        dbRecord.name == newUser.name
        dbRecord.email == newUser.email
    }

    def "should verify data consistency between API and database"() {
        given: "a user ID"
        def userId = 1

        when: "I retrieve user from API"
        Response apiResponse = get("/users/${userId}")

        and: "I retrieve same user from database"
        def dbUser = dbHelper.getRecord("users", "id = ${userId}")

        then: "data should match"
        apiResponse.statusCode() == 200
        apiResponse.jsonPath().getString("name") == dbUser.name
        apiResponse.jsonPath().getString("email") == dbUser.email
        apiResponse.jsonPath().getInt("id") == dbUser.id
    }

    def "should validate user deletion from database"() {
        given: "an existing user in database"
        def userId = 1
        def userExistsBefore = dbHelper.recordExists("users", "id = ${userId}")

        when: "I delete user via API"
        Response response = given()
            .pathParam("id", userId)
        .when()
            .delete("/users/{id}")

        and: "I check if user still exists in database"
        def userExistsAfter = dbHelper.recordExists("users", "id = ${userId}")

        then: "user should be removed from database"
        response.statusCode() == 200
        userExistsBefore == true
        userExistsAfter == false
    }

    @Unroll
    def "should validate database record count matches API response for #endpoint"() {
        when: "I get count from API"
        Response response = get(endpoint)
        def apiCount = response.jsonPath().getList("").size()

        and: "I get count from database"
        def dbCount = dbHelper.executeQuery("SELECT COUNT(*) as count FROM ${table}")[0].count

        then: "counts should match"
        response.statusCode() == 200
        apiCount == dbCount

        where:
        endpoint  | table
        "/users"  | "users"
        "/posts"  | "posts"
    }

    def "should verify database constraints on invalid data"() {
        given: "invalid user data that violates database constraints"
        def invalidUser = [
            name: null,  // assuming name is NOT NULL in database
            email: "invalid"
        ]

        when: "I try to create user"
        Response response = given()
            .contentType(ContentType.JSON)
            .body(invalidUser)
        .when()
            .post("/users")

        and: "I verify no orphan records in database"
        def orphanRecords = dbHelper.executeQuery(
            "SELECT * FROM users WHERE name IS NULL"
        )

        then: "request should fail and no invalid data in database"
        response.statusCode() in [400, 422]
        orphanRecords.size() == 0
    }

    def "should validate referential integrity between users and posts"() {
        given: "a user with posts"
        def userId = 1

        when: "I get user's posts from API"
        Response response = given()
            .queryParam("userId", userId)
        .when()
            .get("/posts")

        and: "I query database for same user's posts"
        def dbPosts = dbHelper.executeQuery(
            "SELECT * FROM posts WHERE userId = ${userId}"
        )

        then: "post counts should match"
        response.statusCode() == 200
        response.jsonPath().getList("").size() == dbPosts.size()
    }

    def "should verify database transaction rollback on error"() {
        given: "initial record count"
        def initialCount = dbHelper.executeQuery(
            "SELECT COUNT(*) as count FROM users"
        )[0].count

        when: "I attempt to create user with invalid data"
        Response response = given()
            .contentType(ContentType.JSON)
            .body([name: "A" * 1000])  // exceeds column limit
        .when()
            .post("/users")

        and: "I check record count after failed attempt"
        def finalCount = dbHelper.executeQuery(
            "SELECT COUNT(*) as count FROM users"
        )[0].count

        then: "count should remain unchanged (transaction rolled back)"
        response.statusCode() in [400, 422, 500]
        initialCount == finalCount
    }

    def "should validate database indexes improve query performance"() {
        when: "I execute query that should use index"
        def startTime = System.currentTimeMillis()
        def results = dbHelper.executeQuery(
            "SELECT * FROM users WHERE email = 'test@example.com'"
        )
        def executionTime = System.currentTimeMillis() - startTime

        then: "query should execute quickly"
        executionTime < 100  // should be very fast with index
    }

    @Unroll
    def "should verify data types in database match API response for field: #field"() {
        when: "I get user from API"
        Response response = get("/users/1")
        def apiValue = response.jsonPath().get(field)

        and: "I get same user from database"
        def dbUser = dbHelper.getRecord("users", "id = 1")
        def dbValue = dbUser[field]

        then: "types and values should match"
        response.statusCode() == 200
        apiValue.class == dbValue.class
        apiValue == dbValue

        where:
        field << ["id", "name", "email"]
    }

    def "should cleanup test data from database"() {
        given: "test data in database"
        dbHelper.executeUpdate(
            "INSERT INTO users (name, email) VALUES ('Cleanup Test', 'cleanup@test.com')"
        )
        def recordExists = dbHelper.recordExists("users", "email = 'cleanup@test.com'")

        when: "I cleanup test data"
        dbHelper.cleanupTestData("users", "email = 'cleanup@test.com'")

        and: "I verify deletion"
        def stillExists = dbHelper.recordExists("users", "email = 'cleanup@test.com'")

        then: "test data should be removed"
        recordExists == true
        stillExists == false
    }

    def cleanupSpec() {
        // This runs once after all tests
        if (dbHelper != null) {
            dbHelper.disconnect()
        }
    }

    def cleanup() {
        // Cleanup after each test if needed
    }
}
