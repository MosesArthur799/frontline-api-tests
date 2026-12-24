package com.frontline.apitests.tests.tickettypes;

import com.frontline.apitests.base.BaseTest;
import com.frontline.apitests.config.Endpoints;
import com.frontline.apitests.models.ClaimResponse;
import com.frontline.apitests.models.InvalidTicketTypeCase;
import com.frontline.apitests.models.TicketTarget;
import com.frontline.apitests.models.TicketTypeRequest;
import com.frontline.apitests.models.TicketTypeResponse;
import com.frontline.apitests.specs.ResponseSpecs;
import com.frontline.apitests.utils.TestData;
import com.frontline.apitests.utils.TestSetup;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.qameta.allure.TmsLink;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Feature("Ticket types")
@Tag("ticket-types")
@DisplayName("Ticket types: create, read, update and delete")
class TicketTypeTest extends BaseTest {

    private static final int SEATS = 10;
    private static final TicketTypeRequest NEW_DETAILS =
            new TicketTypeRequest("Early bird", new BigDecimal("99.50"), 20);

    @Test
    @TmsLink("TC-TKT-001")
    @Story("Create a ticket type")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("positive")
    @DisplayName("TC-TKT-001 A valid ticket type is created: 201, Location, and it can be "
            + "read back")
    void validTicketTypeIsCreated() {
        // Given an event and a valid ticket type
        long eventId = TestSetup.createEvent(TestData.futureEvent());
        TicketTypeRequest ticketType = TestData.ticketTypeWithSeats(SEATS);

        // When it is sent to the API
        Response response = postTicketType(eventId, ticketType);

        // Then it is created, and Location points at a ticket type that really exists
        TicketTypeResponse created = response.then()
                .spec(ResponseSpecs.ticketType(201))
                .extract().as(TicketTypeResponse.class);
        response.then().header("Location",
                endsWith("/api/events/" + eventId + "/ticket-types/" + created.id()));
        assertStoredTicketTypeMatches(ticketType, eventId, created.id());
    }

    static List<InvalidTicketTypeCase> invalidTicketTypes() {
        return TestData.invalidTicketTypes();
    }

    @ParameterizedTest(name = "TC-TKT-002 {0} -> 400")
    @MethodSource("invalidTicketTypes")
    @TmsLink("TC-TKT-002")
    @Story("Create a ticket type")
    @Severity(SeverityLevel.NORMAL)
    @Tag("negative")
    @DisplayName("TC-TKT-002 A bad ticket type is refused with 400 and the bad field is named")
    void badTicketTypeIsRefused(InvalidTicketTypeCase badCase) {
        long eventId = TestSetup.createEvent(TestData.futureEvent());

        postTicketType(eventId, badCase.toRequest())
                .then()
                .spec(ResponseSpecs.error(400))
                .body("fields", hasKey(badCase.invalidField()));
    }

    @Test
    @TmsLink("TC-TKT-003")
    @Story("Create a ticket type")
    @Severity(SeverityLevel.NORMAL)
    @Tag("negative")
    @DisplayName("TC-TKT-003 A ticket type for an event that does not exist gets 404")
    void ticketTypeForUnknownEventGets404() {
        postTicketType(Long.MAX_VALUE, TestData.ticketTypeWithSeats(SEATS))
                .then()
                .spec(ResponseSpecs.error(404));
    }

    @Test
    @TmsLink("TC-TKT-004")
    @Story("Read ticket types")
    @Severity(SeverityLevel.NORMAL)
    @Tag("positive")
    @DisplayName("TC-TKT-004 The list holds only the ticket types of that event")
    void listHoldsOnlyTheEventsTicketTypes() {
        TicketTarget target = TestSetup.newTicketType();
        TestSetup.newTicketType();

        given()
                .spec(publicCaller)
                .pathParam("eventId", target.eventId())
                .when()
                .get(Endpoints.TICKET_TYPES)
                .then()
                .spec(ResponseSpecs.ticketTypeList())
                .body("id", contains((int) target.ticketTypeId()));
    }

    @Test
    @TmsLink("TC-TKT-005")
    @Story("Read ticket types")
    @Severity(SeverityLevel.NORMAL)
    @Tag("positive")
    @DisplayName("TC-TKT-005 A ticket type can be read by its id")
    void ticketTypeIsReadById() {
        TicketTarget target = TestSetup.newTicketType(SEATS);
        TicketTypeRequest expected =
                new TicketTypeRequest(target.ticketTypeName(), target.price(), SEATS);

        assertStoredTicketTypeMatches(expected, target.eventId(), target.ticketTypeId());
    }

    @Test
    @TmsLink("TC-TKT-006")
    @Story("Read ticket types")
    @Severity(SeverityLevel.NORMAL)
    @Tag("negative")
    @DisplayName("TC-TKT-006 Reading a ticket type that does not exist gets 404")
    void readingUnknownTicketTypeGets404() {
        TicketTarget target = TestSetup.newTicketType();

        getTicketType(target.eventId(), Long.MAX_VALUE)
                .then()
                .spec(ResponseSpecs.error(404));
    }

    @Test
    @TmsLink("TC-TKT-007")
    @Story("Read ticket types")
    @Severity(SeverityLevel.NORMAL)
    @Tag("negative")
    @DisplayName("TC-TKT-007 Reading a ticket type through a different event gets 404")
    void ticketTypeOfAnotherEventGets404() {
        TicketTarget first = TestSetup.newTicketType();
        TicketTarget second = TestSetup.newTicketType();

        getTicketType(first.eventId(), second.ticketTypeId())
                .then()
                .spec(ResponseSpecs.error(404));
    }

    @Test
    @TmsLink("TC-TKT-008")
    @Story("Update a ticket type")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("positive")
    @DisplayName("TC-TKT-008 Updating a ticket type changes what is stored")
    void updateChangesTheTicketType() {
        // Given a ticket type that exists
        TicketTarget target = TestSetup.newTicketType();

        // When it is updated
        updateTicketType(target.eventId(), target.ticketTypeId(), NEW_DETAILS)
                .then()
                .spec(ResponseSpecs.ticketType(200));

        // Then the new details are stored
        assertStoredTicketTypeMatches(NEW_DETAILS, target.eventId(), target.ticketTypeId());
    }

    @Test
    @TmsLink("TC-TKT-009")
    @Story("Update a ticket type")
    @Severity(SeverityLevel.NORMAL)
    @Tag("negative")
    @DisplayName("TC-TKT-009 A bad update gets 400 and the ticket type stays as it was")
    void badUpdateChangesNothing() {
        TicketTarget target = TestSetup.newTicketType(SEATS);
        TicketTypeRequest original =
                new TicketTypeRequest(target.ticketTypeName(), target.price(), SEATS);
        TicketTypeRequest withoutSeats = new TicketTypeRequest("Early bird", target.price(), 0);

        updateTicketType(target.eventId(), target.ticketTypeId(), withoutSeats)
                .then()
                .spec(ResponseSpecs.error(400))
                .body("fields", hasKey("capacity"));

        assertStoredTicketTypeMatches(original, target.eventId(), target.ticketTypeId());
    }

    @Test
    @TmsLink("TC-TKT-010")
    @Story("Update a ticket type")
    @Severity(SeverityLevel.NORMAL)
    @Tag("negative")
    @DisplayName("TC-TKT-010 Updating a ticket type that does not exist gets 404")
    void updatingUnknownTicketTypeGets404() {
        TicketTarget target = TestSetup.newTicketType();

        updateTicketType(target.eventId(), Long.MAX_VALUE, NEW_DETAILS)
                .then()
                .spec(ResponseSpecs.error(404));
    }

    @Test
    @TmsLink("TC-TKT-011")
    @Story("Delete a ticket type")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("positive")
    @DisplayName("TC-TKT-011 A deleted ticket type is gone: 204, then 404")
    void deletedTicketTypeIsGone() {
        TicketTarget target = TestSetup.newTicketType();

        deleteTicketType(target.eventId(), target.ticketTypeId()).then().statusCode(204);

        getTicketType(target.eventId(), target.ticketTypeId())
                .then()
                .spec(ResponseSpecs.error(404));
    }

    @Test
    @TmsLink("TC-TKT-012")
    @Story("Delete a ticket type")
    @Severity(SeverityLevel.NORMAL)
    @Tag("negative")
    @DisplayName("TC-TKT-012 Deleting a ticket type that does not exist gets 404")
    void deletingUnknownTicketTypeGets404() {
        TicketTarget target = TestSetup.newTicketType();

        deleteTicketType(target.eventId(), Long.MAX_VALUE)
                .then()
                .spec(ResponseSpecs.error(404));
    }

    @Test
    @TmsLink("TC-TKT-013")
    @Story("Update a ticket type")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("edge")
    @DisplayName("TC-TKT-013 A price change does not change a claim already made")
    void priceChangeKeepsTheClaimedPrice() {
        // Given a ticket that was claimed at the old price
        TicketTarget target = TestSetup.newTicketType();
        ClaimResponse claim = TestSetup.claim(target, TestData.uniqueBuyer());

        // When the ticket type gets a new name and price
        updateTicketType(target.eventId(), target.ticketTypeId(), NEW_DETAILS)
                .then()
                .statusCode(200);

        // Then the claim still shows what the buyer paid
        given()
                .spec(staff)
                .pathParam("claimId", claim.id())
                .when()
                .get(Endpoints.CLAIM_BY_ID)
                .then()
                .spec(ResponseSpecs.claim(200))
                .body("ticketTypeName", equalTo(target.ticketTypeName()))
                .body("price", equalTo(target.price().floatValue()));
    }

    private static void assertStoredTicketTypeMatches(
            TicketTypeRequest expected, long eventId, long ticketTypeId) {
        TicketTypeResponse stored = getTicketType(eventId, ticketTypeId)
                .then()
                .spec(ResponseSpecs.ticketType(200))
                .extract().as(TicketTypeResponse.class);
        assertAll("the stored ticket type",
                () -> assertEquals(ticketTypeId, stored.id()),
                () -> assertEquals(eventId, stored.eventId()),
                () -> assertEquals(expected.name(), stored.name()),
                () -> assertEquals(0, expected.price().compareTo(stored.price()), "price"),
                () -> assertEquals(expected.capacity(), stored.capacity()));
    }

    private static Response postTicketType(long eventId, TicketTypeRequest ticketType) {
        return given()
                .spec(staff)
                .pathParam("eventId", eventId)
                .body(ticketType)
                .when()
                .post(Endpoints.TICKET_TYPES);
    }

    private static Response getTicketType(long eventId, long ticketTypeId) {
        return given()
                .spec(publicCaller)
                .pathParam("eventId", eventId)
                .pathParam("ticketTypeId", ticketTypeId)
                .when()
                .get(Endpoints.TICKET_TYPE_BY_ID);
    }

    private static Response updateTicketType(
            long eventId, long ticketTypeId, TicketTypeRequest newDetails) {
        return given()
                .spec(staff)
                .pathParam("eventId", eventId)
                .pathParam("ticketTypeId", ticketTypeId)
                .body(newDetails)
                .when()
                .put(Endpoints.TICKET_TYPE_BY_ID);
    }

    private static Response deleteTicketType(long eventId, long ticketTypeId) {
        return given()
                .spec(staff)
                .pathParam("eventId", eventId)
                .pathParam("ticketTypeId", ticketTypeId)
                .when()
                .delete(Endpoints.TICKET_TYPE_BY_ID);
    }
}
