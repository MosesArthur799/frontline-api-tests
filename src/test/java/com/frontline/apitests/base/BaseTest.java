package com.frontline.apitests.base;

import com.frontline.apitests.config.Endpoints;
import com.frontline.apitests.models.TicketTarget;
import com.frontline.apitests.specs.RequestSpecs;
import com.frontline.apitests.specs.ResponseSpecs;
import io.qameta.allure.Epic;
import io.qameta.allure.Owner;
import io.restassured.RestAssured;
import io.restassured.config.LogConfig;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

/** What every test class shares: the request specs, logging on failure, and the "how many claims" check. */
@Epic("Frontline Tickets API")
@Owner("Moses Arthur")
@Tag("claims")
public abstract class BaseTest {

    protected static RequestSpecification publicCaller;
    protected static RequestSpecification staff;

    @BeforeAll
    static void setUpSpecs() {
        // Prints the full request and response in the console only when a check fails.
        // The staff token is hidden there and in the Allure report, because the report is public.
        RestAssured.config = RestAssured.config().logConfig(LogConfig.logConfig()
                .enableLoggingOfRequestAndResponseIfValidationFails()
                .blacklistHeader(Endpoints.STAFF_TOKEN));
        publicCaller = RequestSpecs.publicCaller();
        staff = RequestSpecs.staff();
    }

    /**
     * Checks how many claims (active or cancelled) the ticket type has, through the staff history.
     * This is the "state afterwards" check: a status code alone cannot prove no extra ticket was issued.
     */
    protected static void assertClaimCount(TicketTarget target, int expected) {
        given()
                .spec(staff)
                .pathParam("eventId", target.eventId())
                .pathParam("ticketTypeId", target.ticketTypeId())
                .when()
                .get(Endpoints.CLAIMS_FOR_TICKET_TYPE)
                .then()
                .spec(ResponseSpecs.claimList())
                .body("size()", equalTo(expected));
    }
}
