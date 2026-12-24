package com.frontline.apitests.tests.claims;

import com.frontline.apitests.base.BaseClaimTest;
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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;

/** Key guarantee 2: a claim that clashes with what already exists is refused. */
@Feature("Claims")
@DisplayName("Conflicts: sold out and started events refuse new claims")
class ConflictTest extends BaseClaimTest {

    private static final int ONE_SEAT = 1;

    @Test
    @TmsLink("TC-CLM-004")
    @Story("Sold out")
    @Severity(SeverityLevel.BLOCKER)
    @Tag("negative")
    @Tag("key-guarantee")
    @DisplayName("TC-CLM-004 When the last seat is taken, the next buyer gets 409 and no "
            + "extra ticket is issued")
    @Description("Capacity 1: the first buyer gets the seat, a second buyer (new key) must be "
            + "refused with 409. Fails if the API oversells the ticket type.")
    void soldOutTicketTypeRefusesNewClaims() {
        // Given a ticket type with one seat, and that seat already claimed
        TicketTarget target = TestSetup.newTicketType(ONE_SEAT);
        TestSetup.claim(target, TestData.uniqueBuyer());

        // When a different buyer tries to claim with a new key
        sendClaim(target, TestData.uniqueSecondBuyer(), TestData.newIdempotencyKey())
                // Then the claim is refused as a conflict
                .then()
                .spec(ResponseSpecs.error(409))
                .body("message", containsString("sold out"));

        // And still exactly one ticket exists
        assertClaimCount(target, ONE_SEAT);
    }

    @Test
    @TmsLink("TC-CLM-005")
    @Story("Event already started")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("negative")
    @DisplayName("TC-CLM-005 A claim for an event that has already started gets 409 and "
            + "nothing is created")
    void startedEventRefusesClaims() {
        TicketTarget target = TestSetup.startedEvent();

        sendClaim(target, TestData.uniqueBuyer(), TestData.newIdempotencyKey())
                .then()
                .spec(ResponseSpecs.error(409))
                .body("message", containsString("already started"));

        assertClaimCount(target, 0);
    }

    @Test
    @TmsLink("TC-CLM-023")
    @Story("Sold out")
    @Severity(SeverityLevel.NORMAL)
    @Tag("edge")
    @DisplayName("TC-CLM-023 Cancelling a claim frees its seat: the next buyer can claim it")
    void cancellingFreesTheSeat() {
        // Given a one-seat ticket type whose only claim was cancelled
        TicketTarget target = TestSetup.newTicketType(ONE_SEAT);
        ClaimResponse first = TestSetup.claim(target, TestData.uniqueBuyer());
        cancelAsStaff(first.id())
                .then()
                .spec(ResponseSpecs.claim(200));

        // When another buyer claims
        // Then the freed seat is given out
        sendClaim(target, TestData.uniqueSecondBuyer(), TestData.newIdempotencyKey())
                .then()
                .spec(ResponseSpecs.claim(201))
                .body("status", equalTo("ACTIVE"));

        // History keeps both: the cancelled one and the new one
        assertClaimCount(target, 2);
    }
}
