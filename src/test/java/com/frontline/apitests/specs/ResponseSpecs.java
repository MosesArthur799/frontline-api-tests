package com.frontline.apitests.specs;

import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.ResponseSpecification;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;

/** Checks shared by many responses: status, JSON content type and the contract's shape. */
public final class ResponseSpecs {

    private ResponseSpecs() {
    }

    public static ResponseSpecification claim(int status) {
        return matching(status, "claim-response.json").build();
    }

    public static ResponseSpecification claimList() {
        return matching(200, "claim-list-response.json").build();
    }

    public static ResponseSpecification event(int status) {
        return matching(status, "event-response.json").build();
    }

    public static ResponseSpecification eventList() {
        return matching(200, "event-list-response.json").build();
    }

    public static ResponseSpecification ticketType(int status) {
        return matching(status, "ticket-type-response.json").build();
    }

    public static ResponseSpecification ticketTypeList() {
        return matching(200, "ticket-type-list-response.json").build();
    }

    /** The API's error shape, with the same status in the body as in the response. */
    public static ResponseSpecification error(int status) {
        return matching(status, "error-response.json")
                .expectBody("status", equalTo(status))
                .build();
    }

    private static ResponseSpecBuilder matching(int status, String schema) {
        return new ResponseSpecBuilder()
                .expectStatusCode(status)
                .expectContentType(ContentType.JSON)
                .expectBody(matchesJsonSchemaInClasspath("schemas/" + schema));
    }
}
