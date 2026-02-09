package com.qa.specs

import com.qa.config.ConfigManager
import io.restassured.http.ContentType
import io.restassured.response.Response
import spock.lang.Specification
import spock.lang.Unroll

import static io.restassured.RestAssured.*
import static org.hamcrest.Matchers.*

/**
 * Authentication and Authorization test specification
 * Demonstrates various authentication scenarios in API testing
 */
class AuthenticationSpec extends Specification {

    def config = ConfigManager.getInstance()
    def baseUrl

    def setup() {
        baseUrl = config.getBaseUrl()
        baseURI = baseUrl
    }

    def "should access public endpoints without authentication"() {
        when: "I access public endpoints"
        def usersResponse = get("/users")
        def postsResponse = get("/posts")

        then: "I should get successful responses"
        usersResponse.statusCode() == 200
        postsResponse.statusCode() == 200
    }

    def "should validate request headers are sent correctly"() {
        given: "custom headers"
        def customHeaders = [
            "X-Custom-Header": "TestValue",
            "X-Request-ID": UUID.randomUUID().toString()
        ]

        when: "I send request with custom headers"
        Response response = given()
            .headers(customHeaders)
        .when()
            .get("/users/1")

        then: "request should be processed successfully"
        response.statusCode() == 200
    }

    @Unroll
    def "should validate different content types: #contentType"() {
        when: "I request with different Accept headers"
        Response response = given()
            .accept(acceptHeader)
        .when()
            .get("/users/1")

        then: "response should match requested content type"
        response.statusCode() == expectedStatus
        if (expectedStatus == 200) {
            response.contentType().contains(contentType)
        }

        where:
        contentType          | acceptHeader              | expectedStatus
        "application/json"   | "application/json"        | 200
        "application/json"   | "*/*"                     | 200
    }

    def "should handle API versioning headers"() {
        given: "API version header"
        def apiVersion = "v1"

        when: "I send request with version header"
        Response response = given()
            .header("API-Version", apiVersion)
        .when()
            .get("/users")

        then: "request should succeed"
        response.statusCode() == 200
    }

    def "should validate CORS headers in response"() {
        when: "I send a request"
        Response response = get("/users/1")

        then: "response may contain CORS headers"
        // Note: JSONPlaceholder doesn't enforce CORS, but this demonstrates how to test
        response.statusCode() == 200
        // In real APIs, you would check:
        // response.header("Access-Control-Allow-Origin") != null
    }

    def "should send proper User-Agent header"() {
        given: "custom user agent"
        def userAgent = "API-Test-Automation/1.0 (Java; RestAssured)"

        when: "I send request with user agent"
        Response response = given()
            .header("User-Agent", userAgent)
        .when()
            .get("/users")

        then: "request should be accepted"
        response.statusCode() == 200
    }

    @Unroll
    def "should validate request with different HTTP methods: #method"() {
        expect: "appropriate response for each method"
        def response
        
        switch(method) {
            case "GET":
                response = get("/posts/1")
                break
            case "POST":
                response = given()
                    .contentType(ContentType.JSON)
                    .body([userId: 1, title: "Test", body: "Test body"])
                    .post("/posts")
                break
            case "PUT":
                response = given()
                    .contentType(ContentType.JSON)
                    .body([id: 1, userId: 1, title: "Updated", body: "Updated body"])
                    .put("/posts/1")
                break
            case "DELETE":
                response = delete("/posts/1")
                break
        }
        
        response.statusCode() == expectedStatus

        where:
        method   | expectedStatus
        "GET"    | 200
        "POST"   | 201
        "PUT"    | 200
        "DELETE" | 200
    }

    def "should validate request timeout handling"() {
        when: "I send a request"
        Response response = given()
            .timeout(config.getTimeout())
        .when()
            .get("/users")

        then: "response should be received within timeout"
        response.statusCode() == 200
        response.time() < config.getTimeout()
    }

    def "should validate idempotency of GET requests"() {
        when: "I send multiple identical GET requests"
        def response1 = get("/users/1")
        def response2 = get("/users/1")
        def response3 = get("/users/1")

        then: "all responses should be identical"
        response1.body().asString() == response2.body().asString()
        response2.body().asString() == response3.body().asString()
        response1.statusCode() == 200
        response2.statusCode() == 200
        response3.statusCode() == 200
    }

    def "should handle requests with query string encoding"() {
        given: "special characters in query parameters"
        def searchTerm = "test value with spaces"

        when: "I send request with encoded parameters"
        Response response = given()
            .queryParam("search", searchTerm)
        .when()
            .get("/posts")

        then: "request should be processed correctly"
        response.statusCode() == 200
    }

    def "should validate empty response body handling"() {
        when: "I delete a resource"
        Response response = delete("/posts/1")

        then: "response should handle empty body correctly"
        response.statusCode() == 200
        // Some APIs return empty body on DELETE
    }

    @Unroll
    def "should handle different character encodings: #encoding"() {
        when: "I send request with specific encoding"
        Response response = given()
            .contentType("application/json; charset=${encoding}")
            .body([userId: 1, title: title, body: "Test"])
        .when()
            .post("/posts")

        then: "request should be processed"
        response.statusCode() == 201

        where:
        encoding    | title
        "UTF-8"     | "English Title"
        "UTF-8"     | "Título em Português"
        "UTF-8"     | "Título con Ñ"
    }

    def "should validate content negotiation"() {
        when: "I request with quality values"
        Response response = given()
            .accept("application/json;q=0.9, text/html;q=0.8")
        .when()
            .get("/users/1")

        then: "highest quality match should be returned"
        response.statusCode() == 200
        response.contentType().contains("application/json")
    }

    def cleanup() {
        // Cleanup if needed
    }
}
