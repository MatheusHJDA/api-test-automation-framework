package com.qa.specs

import com.qa.config.ConfigManager
import com.qa.models.Post
import io.restassured.http.ContentType
import io.restassured.response.Response
import spock.lang.Specification
import spock.lang.Unroll
import spock.lang.Shared

import static io.restassured.RestAssured.*
import static org.hamcrest.Matchers.*

/**
 * Post API test specification using Spock Framework
 * Tests blog post CRUD operations and advanced scenarios
 */
class PostAPISpec extends Specification {

    @Shared
    ConfigManager config = ConfigManager.getInstance()
    
    def baseUrl

    def setup() {
        baseUrl = config.getBaseUrl()
        baseURI = baseUrl
    }

    def "should retrieve all posts successfully"() {
        when: "I request all posts"
        Response response = given()
            .contentType(ContentType.JSON)
        .when()
            .get("/posts")

        then: "I should receive 100 posts"
        response.statusCode() == 200
        response.jsonPath().getList("").size() == 100
        response.time() < config.getResponseTimeThreshold()
    }

    @Unroll
    def "should retrieve post with ID #postId"() {
        when: "I request a specific post"
        Response response = given()
            .pathParam("id", postId)
        .when()
            .get("/posts/{id}")

        then: "I should receive the correct post"
        response.statusCode() == 200
        response.jsonPath().getInt("id") == postId
        response.jsonPath().getString("title") != null
        response.jsonPath().getString("body") != null
        response.jsonPath().getInt("userId") > 0

        where:
        postId << [1, 10, 25, 50, 100]
    }

    def "should create a new post successfully"() {
        given: "a new post payload"
        def newPost = [
            userId: 1,
            title: "Test Automation with Groovy and Spock",
            body: "This is a comprehensive guide to API testing using modern frameworks."
        ]

        when: "I create a new post"
        Response response = given()
            .contentType(ContentType.JSON)
            .body(newPost)
        .when()
            .post("/posts")

        then: "the post should be created successfully"
        response.statusCode() == 201
        response.jsonPath().getInt("id") == 101
        response.jsonPath().getString("title") == newPost.title
        response.jsonPath().getString("body") == newPost.body
        response.jsonPath().getInt("userId") == newPost.userId
    }

    @Unroll
    def "should create posts with different data: #testCase"() {
        expect: "successful post creation"
        def response = given()
            .contentType(ContentType.JSON)
            .body([userId: userId, title: title, body: body])
        .when()
            .post("/posts")

        response.statusCode() == 201
        response.jsonPath().getInt("userId") == userId

        where:
        testCase                | userId | title                          | body
        "short title"           | 1      | "Test"                         | "Short content"
        "long title"            | 2      | "A" * 100                      | "Extended body content"
        "special characters"    | 3      | "Test@#$%"                     | "Body with special chars!@#"
        "unicode content"       | 4      | "Teste em Português"           | "Conteúdo com acentuação"
        "numeric content"       | 5      | "Post 12345"                   | "Numbers: 67890"
    }

    def "should update existing post"() {
        given: "an existing post and updated data"
        def postId = 1
        def updatedPost = [
            id: postId,
            userId: 1,
            title: "Updated Title via API Testing",
            body: "This post has been updated through automated tests"
        ]

        when: "I update the post"
        Response response = given()
            .contentType(ContentType.JSON)
            .pathParam("id", postId)
            .body(updatedPost)
        .when()
            .put("/posts/{id}")

        then: "the post should be updated"
        response.statusCode() == 200
        response.jsonPath().getString("title") == updatedPost.title
        response.jsonPath().getString("body") == updatedPost.body
    }

    def "should delete post successfully"() {
        given: "an existing post ID"
        def postId = 1

        when: "I delete the post"
        Response response = given()
            .pathParam("id", postId)
        .when()
            .delete("/posts/{id}")

        then: "the post should be deleted"
        response.statusCode() == 200
    }

    def "should retrieve posts by user ID"() {
        given: "a specific user ID"
        def userId = 1

        when: "I request posts for this user"
        Response response = given()
            .queryParam("userId", userId)
        .when()
            .get("/posts")

        then: "I should receive only posts from this user"
        response.statusCode() == 200
        def posts = response.jsonPath().getList("", Post.class)
        posts.size() == 10
        posts.every { it.userId == userId }
    }

    @Unroll
    def "should filter posts by userId: #userId"() {
        when: "I filter posts by user"
        Response response = given()
            .queryParam("userId", userId)
        .when()
            .get("/posts")

        then: "all returned posts should belong to the user"
        def posts = response.jsonPath().getList("userId", Integer.class)
        posts.every { it == userId }
        posts.size() == expectedCount

        where:
        userId | expectedCount
        1      | 10
        2      | 10
        5      | 10
        10     | 10
    }

    def "should handle invalid post ID gracefully"() {
        given: "an invalid post ID"
        def invalidId = 9999

        when: "I request the post"
        Response response = given()
            .pathParam("id", invalidId)
        .when()
            .get("/posts/{id}")

        then: "I should receive a 404 error"
        response.statusCode() == 404
    }

    def "should validate post structure"() {
        when: "I retrieve a post"
        Response response = get("/posts/1")

        then: "it should have all required fields"
        response.then()
            .body("id", notNullValue())
            .body("userId", notNullValue())
            .body("title", notNullValue())
            .body("body", notNullValue())
            .body("id", instanceOf(Integer.class))
            .body("userId", instanceOf(Integer.class))
            .body("title", instanceOf(String.class))
            .body("body", instanceOf(String.class))
    }

    def "should verify content type headers"() {
        when: "I make a request"
        Response response = get("/posts/1")

        then: "headers should be correct"
        response.contentType().contains("application/json")
        response.header("Content-Type") != null
    }

    def "should handle multiple query parameters"() {
        when: "I filter by multiple parameters"
        Response response = given()
            .queryParam("userId", 1)
            .queryParam("id", 1)
        .when()
            .get("/posts")

        then: "results should match all criteria"
        response.statusCode() == 200
        def posts = response.jsonPath().getList("", Post.class)
        posts.size() == 1
        posts[0].userId == 1
        posts[0].id == 1
    }

    def "should validate response time performance"() {
        when: "I make multiple requests"
        def responses = (1..5).collect {
            get("/posts/${it}")
        }

        then: "all responses should be fast"
        responses.every { it.time() < config.getResponseTimeThreshold() }
        responses.every { it.statusCode() == 200 }
    }

    def "should retrieve nested comments for post"() {
        given: "a post ID"
        def postId = 1

        when: "I retrieve comments for the post"
        Response response = given()
            .pathParam("id", postId)
        .when()
            .get("/posts/{id}/comments")

        then: "I should receive associated comments"
        response.statusCode() == 200
        def comments = response.jsonPath().getList("")
        comments.size() == 5
        comments.every { it.postId == postId }
    }

    def "should verify post data types"() {
        when: "I retrieve a post"
        Response response = get("/posts/1")

        then: "fields should have correct data types"
        def post = response.jsonPath().get()
        post.id instanceof Integer
        post.userId instanceof Integer
        post.title instanceof String
        post.body instanceof String
    }

    @Unroll
    def "should verify posts exist for all users from #startUser to #endUser"() {
        expect: "each user should have posts"
        (startUser..endUser).each { userId ->
            def response = given()
                .queryParam("userId", userId)
            .when()
                .get("/posts")
            
            assert response.statusCode() == 200
            assert response.jsonPath().getList("").size() > 0
        }

        where:
        startUser | endUser
        1         | 3
        4         | 6
        7         | 10
    }

    def cleanup() {
        // Cleanup operations if needed
    }
}
