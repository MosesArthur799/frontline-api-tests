package com.frontline.apitests.tests.lookup;

import com.frontline.apitests.base.BaseClaimTest;
import com.frontline.apitests.config.Endpoints;
import com.frontline.apitests.models.ClaimResponse;
import com.frontline.apitests.models.TicketTarget;
import com.frontline.apitests.specs.ResponseSpecs;
import com.frontline.apitests.utils.TestData;
import com.frontline.apitests.utils.TestSetup;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.qameta.allure.TmsLink;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;

@Feature("Claim lookup")
@DisplayName("GET claim history for a ticket type (staff only)")
class ClaimHistoryTest extends BaseClaimTest {

    private static final String INVALID_STAFF_TOKEN = "invalid-staff-token";

    @Test
    @TmsLink("TC-CLM-012")
    @Story("Claim history")
    @Severity(SeverityLevel.NORMAL)
    @Tag("positive")
    @Tag("staff")
    @DisplayName("TC-CLM-012 Staff get every claim for the ticket type, oldest first")
    void staffGetHistoryOldestFirst() {
        TicketTarget target = TestSetup.newTicketType();
        ClaimResponse first = TestSetup.claim(target, TestData.uniqueBuyer());
        ClaimResponse second = TestSetup.claim(target, TestData.uniqueSecondBuyer());

        given()
                .spec(staff)
                .pathParam("eventId", target.eventId())
                .pathParam("ticketTypeId", target.ticketTypeId())
                .when()
                .get(Endpoints.CLAIMS_FOR_TICKET_TYPE)
                .then()
                .spec(ResponseSpecs.claimList())
                .body("size()", equalTo(2))
                .body("id", contains(first.id().intValue(), second.id().intValue()));
    }

    @Test
    @TmsLink("TC-CLM-013")
    @Story("Staff only")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("negative")
    @DisplayName("TC-CLM-013 History without a staff token gets 401")
    void historyWithoutTokenGets401() {
        TicketTarget target = TestSetup.newTicketType();

        given()
                .spec(publicCaller)
                .pathParam("eventId", target.eventId())
                .pathParam("ticketTypeId", target.ticketTypeId())
                .when()
                .get(Endpoints.CLAIMS_FOR_TICKET_TYPE)
                .then()
                .spec(ResponseSpecs.error(401));
    }

    @Test
    @TmsLink("TC-CLM-026")
    @Story("Staff only")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("negative")
    @DisplayName("TC-CLM-026 History with a wrong staff token gets 401")
    void historyWithWrongTokenGets401() {
        TicketTarget target = TestSetup.newTicketType();

        given()
                .spec(publicCaller)
                .header(Endpoints.STAFF_TOKEN, INVALID_STAFF_TOKEN)
                .pathParam("eventId", target.eventId())
                .pathParam("ticketTypeId", target.ticketTypeId())
                .when()
                .get(Endpoints.CLAIMS_FOR_TICKET_TYPE)
                .then()
                .spec(ResponseSpecs.error(401));
    }

    @Test
    @TmsLink("TC-CLM-014")
    @Story("Claim history")
    @Severity(SeverityLevel.NORMAL)
    @Tag("negative")
    @Tag("staff")
    @DisplayName("TC-CLM-014 History for a ticket type that does not exist gets 404")
    void historyForUnknownTicketTypeGets404() {
        TicketTarget target = TestSetup.newTicketType();

        given()
                .spec(staff)
                .pathParam("eventId", target.eventId())
                .pathParam("ticketTypeId", Long.MAX_VALUE)
                .when()
                .get(Endpoints.CLAIMS_FOR_TICKET_TYPE)
                .then()
                .spec(ResponseSpecs.error(404));
    }
}
