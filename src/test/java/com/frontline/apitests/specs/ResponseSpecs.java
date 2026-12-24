package com.frontline.apitests.specs;

import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.ResponseSpecification;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;

/** The checks that are the same for many responses: status, JSON content type, and the contract's shape. */
public final class ResponseSpecs {

    private ResponseSpecs() {
    }

    /** One claim in the body, with the given status, matching the claim contract. */
    public static ResponseSpecification claim(int status) {
        return new ResponseSpecBuilder()
                .expectStatusCode(status)
                .expectContentType(ContentType.JSON)
                .expectBody(matchesJsonSchemaInClasspath("schemas/claim-response.json"))
                .build();
    }

    /** A list of claims (history or lookup), status 200. */
    public static ResponseSpecification claimList() {
        return new ResponseSpecBuilder()
                .expectStatusCode(200)
                .expectContentType(ContentType.JSON)
                .build();
    }

    /** The API's error shape (timestamp, status, error, message, fields) with the given status. */
    public static ResponseSpecification error(int status) {
        return new ResponseSpecBuilder()
                .expectStatusCode(status)
                .expectContentType(ContentType.JSON)
                .expectBody(matchesJsonSchemaInClasspath("schemas/error-response.json"))
                .expectBody("status", equalTo(status))
                .build();
    }
}
