package com.frontline.apitests.utils;

import com.frontline.apitests.config.Config;
import com.frontline.apitests.config.Endpoints;
import com.frontline.apitests.models.ClaimRequest;
import com.frontline.apitests.models.ClaimResponse;
import com.frontline.apitests.models.EventRequest;
import com.frontline.apitests.models.TicketTarget;
import com.frontline.apitests.models.TicketTypeRequest;
import com.frontline.apitests.specs.RequestSpecs;

import static io.restassured.RestAssured.given;

/**
 * Creates the data a test needs, through the API itself, so each test has its own fresh event and
 * ticket type: never seeded data, never another test's data.
 */
public final class TestSetup {

    private static final int YESTERDAY = -1;

    private TestSetup() {
    }

    /** A future event with one ticket type of the configured size. */
    public static TicketTarget newTicketType() {
        return newTicketType(Config.ticketTypeCapacity());
    }

    /** A future event with one ticket type of the given number of seats. */
    public static TicketTarget newTicketType(int capacity) {
        return create(Config.eventDaysAhead(), capacity);
    }

    /** An event that started yesterday, with a ticket type that still has seats. */
    public static TicketTarget startedEvent() {
        return create(YESTERDAY, Config.ticketTypeCapacity());
    }

    /** Creates the event and returns its id. */
    public static long createEvent(EventRequest event) {
        return given()
                .spec(RequestSpecs.staff())
                .body(event)
                .when()
                .post(Endpoints.EVENTS)
                .then()
                .statusCode(201)
                .extract().jsonPath().getLong("id");
    }

    /** Claims one ticket and returns it; fails the test right here if the claim is not created. */
    public static ClaimResponse claim(TicketTarget target, ClaimRequest buyer) {
        return claim(target, buyer, TestData.newIdempotencyKey());
    }

    public static ClaimResponse claim(TicketTarget target, ClaimRequest buyer, String key) {
        return given()
                .spec(RequestSpecs.staff())
                .header(Endpoints.IDEMPOTENCY_KEY, key)
                .pathParam("eventId", target.eventId())
                .pathParam("ticketTypeId", target.ticketTypeId())
                .body(buyer)
                .when()
                .post(Endpoints.CLAIMS_FOR_TICKET_TYPE)
                .then()
                .statusCode(201)
                .extract().as(ClaimResponse.class);
    }

    private static TicketTarget create(int daysAhead, int capacity) {
        EventRequest event = TestData.eventStartingIn(daysAhead);
        long eventId = createEvent(event);
        TicketTypeRequest ticketType = TestData.ticketTypeWithSeats(capacity);
        long ticketTypeId = createTicketType(eventId, ticketType);
        return new TicketTarget(eventId, event.name(), ticketTypeId, ticketType.name(),
                ticketType.price());
    }

    private static long createTicketType(long eventId, TicketTypeRequest ticketType) {
        return given()
                .spec(RequestSpecs.staff())
                .pathParam("eventId", eventId)
                .body(ticketType)
                .when()
                .post(Endpoints.TICKET_TYPES)
                .then()
                .statusCode(201)
                .extract().jsonPath().getLong("id");
    }
}
