package com.frontline.apitests.utils;

import com.frontline.apitests.config.Config;
import com.frontline.apitests.config.Endpoints;
import com.frontline.apitests.models.ClaimRequest;
import com.frontline.apitests.models.ClaimResponse;
import com.frontline.apitests.models.EventRequest;
import com.frontline.apitests.models.TicketTarget;
import com.frontline.apitests.models.TicketTypeRequest;
import com.frontline.apitests.specs.RequestSpecs;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static io.restassured.RestAssured.given;

/**
 * Creates the data a test needs, through the API itself. The event and ticket-type endpoints are
 * inherited code and are NOT tested here: they are only used so each test has its own fresh
 * event and ticket type, never seeded data, never another test's data.
 */
public final class TestSetup {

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
        return create(-1, Config.ticketTypeCapacity());
    }

    /** Claims one ticket and returns it; fails the test right here if the claim is not created. */
    public static ClaimResponse claim(TicketTarget target, ClaimRequest buyer) {
        return claim(target, buyer, TestData.newIdempotencyKey());
    }

    public static ClaimResponse claim(TicketTarget target, ClaimRequest buyer, String idempotencyKey) {
        return given()
                .spec(RequestSpecs.staff())
                .header(Endpoints.IDEMPOTENCY_KEY, idempotencyKey)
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
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String startsAt = LocalDateTime.now(ZoneOffset.UTC).plusDays(daysAhead)
                .truncatedTo(ChronoUnit.SECONDS).toString();
        EventRequest event = new EventRequest("API test event " + suffix, "API test venue", startsAt);

        long eventId = given()
                .spec(RequestSpecs.staff())
                .body(event)
                .when()
                .post(Endpoints.EVENTS)
                .then()
                .statusCode(201)
                .extract().jsonPath().getLong("id");

        BigDecimal price = new BigDecimal(Config.ticketTypePrice());
        TicketTypeRequest ticketType = new TicketTypeRequest("API test pass " + suffix, price, capacity);

        long ticketTypeId = given()
                .spec(RequestSpecs.staff())
                .pathParam("eventId", eventId)
                .body(ticketType)
                .when()
                .post(Endpoints.TICKET_TYPES)
                .then()
                .statusCode(201)
                .extract().jsonPath().getLong("id");

        return new TicketTarget(eventId, event.name(), ticketTypeId, ticketType.name(), price, capacity);
    }
}
