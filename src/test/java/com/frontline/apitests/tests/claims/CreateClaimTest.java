package com.frontline.apitests.tests.claims;

import com.frontline.apitests.base.BaseClaimTest;
import com.frontline.apitests.config.Endpoints;
import com.frontline.apitests.models.BoundaryCase;
import com.frontline.apitests.models.ClaimRequest;
import com.frontline.apitests.models.ClaimResponse;
import com.frontline.apitests.models.InvalidClaimCase;
import com.frontline.apitests.models.TicketTarget;
import com.frontline.apitests.specs.ResponseSpecs;
import com.frontline.apitests.utils.TestData;
import com.frontline.apitests.utils.TestSetup;
import io.qameta.allure.Description;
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
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Feature("Claims")
@DisplayName("POST claim: create a claim")
class CreateClaimTest extends BaseClaimTest {

    @Test
    @TmsLink("TC-CLM-001")
    @Story("Claim a ticket")
    @Severity(SeverityLevel.BLOCKER)
    @Tag("positive")
    @DisplayName("TC-CLM-001 A valid claim is created: 201, Location, ACTIVE, names and "
            + "price copied")
    @Description("A buyer claims one ticket with a new Idempotency-Key. The API must create "
            + "it and say where it lives.")
    void validClaimIsCreated() {
        // Given a fresh ticket type and a buyer
        TicketTarget target = TestSetup.newTicketType();
        ClaimRequest buyer = TestData.uniqueBuyer();

        // When the website claims a ticket
        Response response = sendClaim(target, buyer, TestData.newIdempotencyKey());

        // Then it is created and matches the contract
        ClaimResponse claim = response.then()
                .spec(ResponseSpecs.claim(201))
                .body("status", equalTo("ACTIVE"))
                .body("cancelledAt", nullValue())
                .extract().as(ClaimResponse.class);
        assertTicketDetailsCopied(target, claim);

        // And Location points at a claim that really exists
        response.then().header("Location", endsWith("/api/claims/" + claim.id()));
        getClaimAsStaff(claim.id())
                .then()
                .spec(ResponseSpecs.claim(200))
                .body("buyerEmail", equalTo(buyer.buyerEmail().toLowerCase()));
    }

    @Test
    @TmsLink("TC-CLM-006")
    @Story("Idempotency-Key is required")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("negative")
    @DisplayName("TC-CLM-006 A claim without an Idempotency-Key is refused with 400 and "
            + "nothing is created")
    void claimWithoutKeyIsRefused() {
        TicketTarget target = TestSetup.newTicketType();

        given()
                .spec(publicCaller)
                .pathParam("eventId", target.eventId())
                .pathParam("ticketTypeId", target.ticketTypeId())
                .body(TestData.uniqueBuyer())
                .when()
                .post(Endpoints.CLAIMS_FOR_TICKET_TYPE)
                .then()
                .spec(ResponseSpecs.error(400));

        assertClaimCount(target, 0);
    }

    @ParameterizedTest(name = "TC-CLM-027 key \"{0}\" is refused with 400")
    @ValueSource(strings = {"abc", "12345", "not-a-uuid-at-all"})
    @TmsLink("TC-CLM-027")
    @Story("Idempotency-Key is required")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("negative")
    @DisplayName("TC-CLM-027 A claim whose Idempotency-Key is not a UUID is refused with 400")
    void claimWithNonUuidKeyIsRefused(String badKey) {
        TicketTarget target = TestSetup.newTicketType();

        sendClaim(target, TestData.uniqueBuyer(), badKey)
                .then()
                .spec(ResponseSpecs.error(400));

        assertClaimCount(target, 0);
    }

    static List<InvalidClaimCase> invalidClaims() {
        return TestData.invalidClaims();
    }

    @ParameterizedTest(name = "TC-CLM-007 {0} -> 400")
    @MethodSource("invalidClaims")
    @TmsLink("TC-CLM-007")
    @Story("Buyer details are checked")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("negative")
    @DisplayName("TC-CLM-007 Bad buyer details are refused with 400, the bad field is named, "
            + "nothing is created")
    void badBuyerDetailsAreRefused(InvalidClaimCase badCase) {
        TicketTarget target = TestSetup.newTicketType();

        sendClaim(target, badCase.toRequest(), TestData.newIdempotencyKey())
                .then()
                .spec(ResponseSpecs.error(400))
                .body("fields", hasKey(badCase.invalidField()));

        assertClaimCount(target, 0);
    }

    static List<BoundaryCase> boundaries() {
        return TestData.boundaries();
    }

    @ParameterizedTest(name = "TC-CLM-008 {0}")
    @MethodSource("boundaries")
    @TmsLink("TC-CLM-008")
    @Story("Buyer details are checked")
    @Severity(SeverityLevel.NORMAL)
    @Tag("edge")
    @DisplayName("TC-CLM-008 Values right on the limits are accepted, one past the limit is "
            + "refused")
    void limitsAreRespected(BoundaryCase boundary) {
        TicketTarget target = TestSetup.newTicketType();
        ClaimRequest buyer = TestData.uniqueBuyer()
                .withBuyerName(TestData.nameOfLength(boundary.nameLength()))
                .withBuyerPhone(boundary.buyerPhone());

        sendClaim(target, buyer, TestData.newIdempotencyKey())
                .then()
                .statusCode(boundary.expectedStatus());

        assertClaimCount(target, boundary.expectedClaimCount());
    }

    @Test
    @TmsLink("TC-CLM-009")
    @Story("Claim a ticket")
    @Severity(SeverityLevel.NORMAL)
    @Tag("negative")
    @DisplayName("TC-CLM-009 A claim for an event that does not exist gets 404")
    void unknownEventGets404() {
        TicketTarget target = TestSetup.newTicketType();

        postClaim(Long.MAX_VALUE, target.ticketTypeId())
                .then()
                .spec(ResponseSpecs.error(404));
    }

    @Test
    @TmsLink("TC-CLM-028")
    @Story("Claim a ticket")
    @Severity(SeverityLevel.NORMAL)
    @Tag("negative")
    @DisplayName("TC-CLM-028 A claim for a ticket type that does not exist gets 404")
    void unknownTicketTypeGets404() {
        TicketTarget target = TestSetup.newTicketType();

        postClaim(target.eventId(), Long.MAX_VALUE)
                .then()
                .spec(ResponseSpecs.error(404));
    }

    @Test
    @TmsLink("TC-CLM-029")
    @Story("Claim a ticket")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("negative")
    @DisplayName("TC-CLM-029 A ticket type from a different event gets 404 and no ticket is issued")
    void ticketTypeOfAnotherEventGets404() {
        TicketTarget first = TestSetup.newTicketType();
        TicketTarget second = TestSetup.newTicketType();

        postClaim(first.eventId(), second.ticketTypeId())
                .then()
                .spec(ResponseSpecs.error(404));

        assertClaimCount(second, 0);
    }

    private static void assertTicketDetailsCopied(TicketTarget target, ClaimResponse claim) {
        assertAll("the claim copies the event, the ticket type and the price",
                () -> assertEquals(target.eventId(), claim.eventId()),
                () -> assertEquals(target.eventName(), claim.eventName()),
                () -> assertEquals(target.ticketTypeId(), claim.ticketTypeId()),
                () -> assertEquals(target.ticketTypeName(), claim.ticketTypeName()),
                () -> assertEquals(0, target.price().compareTo(claim.price()), "price"));
    }

    private Response postClaim(long eventId, long ticketTypeId) {
        return given()
                .spec(publicCaller)
                .header(Endpoints.IDEMPOTENCY_KEY, TestData.newIdempotencyKey())
                .pathParam("eventId", eventId)
                .pathParam("ticketTypeId", ticketTypeId)
                .body(TestData.uniqueBuyer())
                .when()
                .post(Endpoints.CLAIMS_FOR_TICKET_TYPE);
    }
}
