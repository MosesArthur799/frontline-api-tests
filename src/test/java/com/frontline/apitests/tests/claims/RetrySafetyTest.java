package com.frontline.apitests.tests.claims;

import com.frontline.apitests.base.BaseTest;
import com.frontline.apitests.config.Endpoints;
import com.frontline.apitests.models.ClaimRequest;
import com.frontline.apitests.models.ClaimResponse;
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

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** KEY GUARANTEE 1: a repeated claim never issues a second ticket. */
@Feature("Claims")
@DisplayName("Retry safety: a repeated claim never issues a second ticket")
class RetrySafetyTest extends BaseTest {

    @Test
    @TmsLink("TC-CLM-002")
    @Story("Retry safety")
    @Severity(SeverityLevel.BLOCKER)
    @Tag("edge")
    @Tag("key-guarantee")
    @DisplayName("TC-CLM-002 Retrying with the same key and body replays the claim: 200, same id, one ticket only")
    @Description("A retried request (same Idempotency-Key, same body) must return the first claim again and must "
            + "not create a second one. Fails if the API ignores the key and issues a second ticket.")
    void retriedClaimNeverIssuesSecondTicket() {
        // Given a fresh ticket type, a buyer and ONE key, and a first claim that was created
        TicketTarget target = TestSetup.newTicketType();
        ClaimRequest buyer = TestData.uniqueBuyer();
        String key = TestData.newIdempotencyKey();

        Response first = sendClaim(target, buyer, key);
        ClaimResponse original = first.then()
                .spec(ResponseSpecs.claim(201))
                .extract().as(ClaimResponse.class);

        // When the very same request is sent again (a network retry)
        Response retry = sendClaim(target, buyer, key);

        // Then the API replays the first claim instead of creating a new one
        ClaimResponse replayed = retry.then()
                .spec(ResponseSpecs.claim(200))
                .header(Endpoints.IDEMPOTENT_REPLAYED, equalTo("true"))
                .header("Location", equalTo(first.header("Location")))
                .extract().as(ClaimResponse.class);

        assertEquals(original.getId(), replayed.getId(), "the retry must return the same claim id");

        // And only ONE ticket exists for this ticket type
        assertClaimCount(target, 2);
    }

    @Test
    @TmsLink("TC-CLM-003")
    @Story("Retry safety")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("negative")
    @DisplayName("TC-CLM-003 Reusing a key with different details is refused with 422 and the first claim is unchanged")
    void sameKeyWithDifferentDetailsIsRefused() {
        TicketTarget target = TestSetup.newTicketType();
        ClaimRequest buyer = TestData.uniqueBuyer();
        String key = TestData.newIdempotencyKey();
        ClaimResponse original = TestSetup.claim(target, buyer, key);

        sendClaim(target, buyer.withBuyerName(TestData.uniqueSecondBuyer().getBuyerName()), key)
                .then()
                .spec(ResponseSpecs.error(422))
                .body("message", containsString("already used for a different request"));

        assertClaimCount(target, 1);
        given()
                .spec(staff)
                .pathParam("claimId", original.getId())
                .when()
                .get(Endpoints.CLAIM_BY_ID)
                .then()
                .spec(ResponseSpecs.claim(200))
                .body("buyerName", equalTo(buyer.getBuyerName()));
    }

    @Test
    @TmsLink("TC-CLM-024")
    @Story("Retry safety")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("edge")
    @DisplayName("TC-CLM-024 A late retry after the claim was cancelled replays it (still CANCELLED), no new ticket")
    void lateRetryAfterCancelDoesNotIssueNewTicket() {
        // Given a claim that staff has cancelled
        TicketTarget target = TestSetup.newTicketType();
        ClaimRequest buyer = TestData.uniqueBuyer();
        String key = TestData.newIdempotencyKey();
        ClaimResponse original = TestSetup.claim(target, buyer, key);

        given()
                .spec(staff)
                .pathParam("claimId", original.getId())
                .when()
                .post(Endpoints.CLAIM_CANCELLATION)
                .then()
                .spec(ResponseSpecs.claim(200));

        // When the buyer's old request finally arrives again with the same key
        // Then the cancelled claim is replayed: no fresh ticket comes back to life
        sendClaim(target, buyer, key)
                .then()
                .spec(ResponseSpecs.claim(200))
                .header(Endpoints.IDEMPOTENT_REPLAYED, equalTo("true"))
                .body("id", equalTo(original.getId().intValue()))
                .body("status", equalTo("CANCELLED"));

        assertClaimCount(target, 1);
    }

    private Response sendClaim(TicketTarget target, ClaimRequest buyer, String key) {
        return given()
                .spec(publicCaller)
                .header(Endpoints.IDEMPOTENCY_KEY, key)
                .pathParam("eventId", target.eventId())
                .pathParam("ticketTypeId", target.ticketTypeId())
                .body(buyer)
                .when()
                .post(Endpoints.CLAIMS_FOR_TICKET_TYPE);
    }
}
