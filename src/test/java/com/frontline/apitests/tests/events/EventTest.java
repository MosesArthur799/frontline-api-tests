package com.frontline.apitests.tests.events;

import com.frontline.apitests.base.BaseTest;
import com.frontline.apitests.config.Endpoints;
import com.frontline.apitests.models.ClaimResponse;
import com.frontline.apitests.models.EventRequest;
import com.frontline.apitests.models.EventResponse;
import com.frontline.apitests.models.InvalidEventCase;
import com.frontline.apitests.models.TicketTarget;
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

import java.time.LocalDateTime;
import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Feature("Events")
@Tag("events")
@DisplayName("Events: create, read, update and delete")
class EventTest extends BaseTest {

    @Test
    @TmsLink("TC-EVT-001")
    @Story("Create an event")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("positive")
    @DisplayName("TC-EVT-001 A valid event is created: 201, Location, and it can be read back")
    void validEventIsCreated() {
        // Given a valid event
        EventRequest event = TestData.futureEvent();

        // When it is sent to the API
        Response response = given().spec(staff).body(event).when().post(Endpoints.EVENTS);

        // Then it is created, and Location points at an event that really exists
        EventResponse created = response.then()
                .spec(ResponseSpecs.event(201))
                .extract().as(EventResponse.class);
        response.then().header("Location", endsWith("/api/events/" + created.id()));
        assertStoredEventMatches(event, created.id());
    }

    static List<InvalidEventCase> invalidEvents() {
        return TestData.invalidEvents();
    }

    @ParameterizedTest(name = "TC-EVT-002 {0} -> 400")
    @MethodSource("invalidEvents")
    @TmsLink("TC-EVT-002")
    @Story("Create an event")
    @Severity(SeverityLevel.NORMAL)
    @Tag("negative")
    @DisplayName("TC-EVT-002 A bad event is refused with 400 and the bad field is named")
    void badEventIsRefused(InvalidEventCase badCase) {
        given()
                .spec(staff)
                .body(badCase.toRequest())
                .when()
                .post(Endpoints.EVENTS)
                .then()
                .spec(ResponseSpecs.error(400))
                .body("fields", hasKey(badCase.invalidField()));
    }

    @Test
    @TmsLink("TC-EVT-003")
    @Story("Read events")
    @Severity(SeverityLevel.NORMAL)
    @Tag("positive")
    @DisplayName("TC-EVT-003 The event list contains a new event")
    void listContainsNewEvent() {
        long eventId = TestSetup.createEvent(TestData.futureEvent());

        given()
                .spec(publicCaller)
                .when()
                .get(Endpoints.EVENTS)
                .then()
                .spec(ResponseSpecs.eventList())
                .body("id", hasItem((int) eventId));
    }

    @Test
    @TmsLink("TC-EVT-004")
    @Story("Read events")
    @Severity(SeverityLevel.NORMAL)
    @Tag("positive")
    @DisplayName("TC-EVT-004 An event can be read by its id")
    void eventIsReadById() {
        EventRequest event = TestData.futureEvent();
        long eventId = TestSetup.createEvent(event);

        assertStoredEventMatches(event, eventId);
    }

    @Test
    @TmsLink("TC-EVT-005")
    @Story("Read events")
    @Severity(SeverityLevel.NORMAL)
    @Tag("negative")
    @DisplayName("TC-EVT-005 Reading an event that does not exist gets 404")
    void readingUnknownEventGets404() {
        getEvent(Long.MAX_VALUE)
                .then()
                .spec(ResponseSpecs.error(404));
    }

    @Test
    @TmsLink("TC-EVT-006")
    @Story("Update an event")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("positive")
    @DisplayName("TC-EVT-006 Updating an event changes what is stored")
    void updateChangesTheEvent() {
        // Given an event that exists
        long eventId = TestSetup.createEvent(TestData.futureEvent());
        EventRequest newDetails = TestData.futureEvent();

        // When it is updated
        updateEvent(eventId, newDetails)
                .then()
                .spec(ResponseSpecs.event(200))
                .body("id", equalTo((int) eventId));

        // Then the new details are stored
        assertStoredEventMatches(newDetails, eventId);
    }

    @Test
    @TmsLink("TC-EVT-007")
    @Story("Update an event")
    @Severity(SeverityLevel.NORMAL)
    @Tag("negative")
    @DisplayName("TC-EVT-007 A bad update gets 400 and the event stays as it was")
    void badUpdateChangesNothing() {
        EventRequest original = TestData.futureEvent();
        long eventId = TestSetup.createEvent(original);
        EventRequest withoutName = new EventRequest("", original.venue(), original.startsAt());

        updateEvent(eventId, withoutName)
                .then()
                .spec(ResponseSpecs.error(400))
                .body("fields", hasKey("name"));

        assertStoredEventMatches(original, eventId);
    }

    @Test
    @TmsLink("TC-EVT-008")
    @Story("Update an event")
    @Severity(SeverityLevel.NORMAL)
    @Tag("negative")
    @DisplayName("TC-EVT-008 Updating an event that does not exist gets 404")
    void updatingUnknownEventGets404() {
        updateEvent(Long.MAX_VALUE, TestData.futureEvent())
                .then()
                .spec(ResponseSpecs.error(404));
    }

    @Test
    @TmsLink("TC-EVT-009")
    @Story("Delete an event")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("positive")
    @DisplayName("TC-EVT-009 A deleted event is gone: 204, then 404")
    void deletedEventIsGone() {
        long eventId = TestSetup.createEvent(TestData.futureEvent());

        deleteEvent(eventId).then().statusCode(204);

        getEvent(eventId)
                .then()
                .spec(ResponseSpecs.error(404));
    }

    @Test
    @TmsLink("TC-EVT-010")
    @Story("Delete an event")
    @Severity(SeverityLevel.NORMAL)
    @Tag("negative")
    @DisplayName("TC-EVT-010 Deleting an event that does not exist gets 404")
    void deletingUnknownEventGets404() {
        deleteEvent(Long.MAX_VALUE)
                .then()
                .spec(ResponseSpecs.error(404));
    }

    @Test
    @TmsLink("TC-EVT-011")
    @Story("Delete an event")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("edge")
    @DisplayName("TC-EVT-011 Deleting an event keeps the claims already made for it")
    void deletingAnEventKeepsItsClaims() {
        TicketTarget target = TestSetup.newTicketType();
        ClaimResponse claim = TestSetup.claim(target, TestData.uniqueBuyer());

        deleteEvent(target.eventId()).then().statusCode(204);

        given()
                .spec(staff)
                .pathParam("claimId", claim.id())
                .when()
                .get(Endpoints.CLAIM_BY_ID)
                .then()
                .spec(ResponseSpecs.claim(200))
                .body("eventName", equalTo(target.eventName()))
                .body("status", equalTo("ACTIVE"));
    }

    private static void assertStoredEventMatches(EventRequest expected, long eventId) {
        EventResponse stored = getEvent(eventId)
                .then()
                .spec(ResponseSpecs.event(200))
                .extract().as(EventResponse.class);
        assertAll("the stored event",
                () -> assertEquals(eventId, stored.id()),
                () -> assertEquals(expected.name(), stored.name()),
                () -> assertEquals(expected.venue(), stored.venue()),
                () -> assertEquals(LocalDateTime.parse(expected.startsAt()),
                        LocalDateTime.parse(stored.startsAt())));
    }

    private static Response getEvent(long eventId) {
        return given()
                .spec(publicCaller)
                .pathParam("eventId", eventId)
                .when()
                .get(Endpoints.EVENT_BY_ID);
    }

    private static Response updateEvent(long eventId, EventRequest newDetails) {
        return given()
                .spec(staff)
                .pathParam("eventId", eventId)
                .body(newDetails)
                .when()
                .put(Endpoints.EVENT_BY_ID);
    }

    private static Response deleteEvent(long eventId) {
        return given()
                .spec(staff)
                .pathParam("eventId", eventId)
                .when()
                .delete(Endpoints.EVENT_BY_ID);
    }
}
