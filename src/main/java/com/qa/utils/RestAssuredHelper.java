package com.qa.utils;

import com.qa.config.ConfigManager;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.LogDetail;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

/**
 * Utility class for Rest Assured configuration and common request specifications
 */
public class RestAssuredHelper {
    private static final ConfigManager config = ConfigManager.getInstance();

    /**
     * Get base request specification with common configurations
     */
    public static RequestSpecification getBaseRequestSpec() {
        return new RequestSpecBuilder()
                .setBaseUri(config.getBaseUrl())
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .addFilter(new RequestLoggingFilter(LogDetail.ALL))
                .addFilter(new ResponseLoggingFilter(LogDetail.ALL))
                .build();
    }

    /**
     * Configure Rest Assured default settings
     */
    public static void configureRestAssured() {
        RestAssured.baseURI = config.getBaseUrl();
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    /**
     * Get request specification with authentication token
     */
    public static RequestSpecification getAuthenticatedRequestSpec(String token) {
        return new RequestSpecBuilder()
                .addRequestSpecification(getBaseRequestSpec())
                .addHeader("Authorization", "Bearer " + token)
                .build();
    }

    /**
     * Get request specification with custom headers
     */
    public static RequestSpecification getRequestSpecWithHeaders(String... headerKeyValues) {
        RequestSpecBuilder builder = new RequestSpecBuilder()
                .addRequestSpecification(getBaseRequestSpec());
        
        for (int i = 0; i < headerKeyValues.length; i += 2) {
            builder.addHeader(headerKeyValues[i], headerKeyValues[i + 1]);
        }
        
        return builder.build();
    }
}
