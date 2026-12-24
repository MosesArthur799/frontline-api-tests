package com.frontline.apitests.base;

import com.frontline.apitests.config.Endpoints;
import com.frontline.apitests.models.ClaimRequest;
import com.frontline.apitests.models.TicketTarget;
import com.frontline.apitests.specs.ResponseSpecs;
import io.restassured.response.Response;
import org.junit.jupiter.api.Tag;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

/** What the claim tests share: the claim requests and the check on how many claims are stored. */
@Tag("claims")
public abstract class BaseClaimTest extends BaseTest {

    /** The website claims a ticket, without a staff token. */
    protected static Response sendClaim(TicketTarget target, ClaimRequest buyer, String key) {
        return given()
                .spec(publicCaller)
                .header(Endpoints.IDEMPOTENCY_KEY, key)
                .pathParam("eventId", target.eventId())
                .pathParam("ticketTypeId", target.ticketTypeId())
                .body(buyer)
                .when()
                .post(Endpoints.CLAIMS_FOR_TICKET_TYPE);
    }

    protected static Response getClaimAsStaff(long claimId) {
        return given()
                .spec(staff)
                .pathParam("claimId", claimId)
                .when()
                .get(Endpoints.CLAIM_BY_ID);
    }

    protected static Response cancelAsStaff(long claimId) {
        return given()
                .spec(staff)
                .pathParam("claimId", claimId)
                .when()
                .post(Endpoints.CLAIM_CANCELLATION);
    }

    /**
     * Checks how many claims (active or cancelled) the ticket type has, through the staff history.
     * A status code alone cannot prove that no extra ticket was issued.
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
