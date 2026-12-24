package com.frontline.apitests.tests.cancel;

import com.frontline.apitests.base.BaseTest;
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
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

@Feature("Cancel a claim")
@DisplayName("POST cancellation (staff only)")
class CancelClaimTest extends BaseTest {

    @Test
    @TmsLink("TC-CLM-019")
    @Story("Cancel a claim")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("positive")
    @Tag("staff")
    @DisplayName("TC-CLM-019 Staff cancel a claim: 200, CANCELLED, cancelledAt set")
    void staffCancelClaim() {
        ClaimResponse claim = TestSetup.claim(TestSetup.newTicketType(), TestData.uniqueBuyer());

        cancelAsStaff(claim.getId())
                .then()
                .spec(ResponseSpecs.claim(200))
                .body("id", equalTo(claim.getId().intValue()))
                .body("status", equalTo("CANCELLED"))
                .body("cancelledAt", notNullValue());

        given()
                .spec(staff)
                .pathParam("claimId", claim.getId())
                .when()
                .get(Endpoints.CLAIM_BY_ID)
                .then()
                .spec(ResponseSpecs.claim(200))
                .body("status", equalTo("CANCELLED"));
    }

    @Test
    @TmsLink("TC-CLM-020")
    @Story("Cancel a claim")
    @Severity(SeverityLevel.NORMAL)
    @Tag("edge")
    @Tag("staff")
    @DisplayName("TC-CLM-020 Cancelling twice changes nothing: still CANCELLED, same cancelledAt")
    void cancellingTwiceChangesNothing() {
        ClaimResponse claim = TestSetup.claim(TestSetup.newTicketType(), TestData.uniqueBuyer());
        String firstCancelledAt = cancelAsStaff(claim.getId())
                .then()
                .spec(ResponseSpecs.claim(200))
                .extract().path("cancelledAt");

        cancelAsStaff(claim.getId())
                .then()
                .spec(ResponseSpecs.claim(200))
                .body("status", equalTo("CANCELLED"))
                .body("cancelledAt", equalTo(firstCancelledAt));
    }

    @Test
    @TmsLink("TC-CLM-021")
    @Story("Staff only")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("negative")
    @DisplayName("TC-CLM-021 Cancelling without a staff token gets 401 and the claim stays ACTIVE")
    void cancelWithoutTokenGets401() {
        TicketTarget target = TestSetup.newTicketType();
        ClaimResponse claim = TestSetup.claim(target, TestData.uniqueBuyer());

        cancelWithoutToken(claim.getId())
                .then()
                .spec(ResponseSpecs.error(401));

        given()
                .spec(staff)
                .pathParam("claimId", claim.getId())
                .when()
                .get(Endpoints.CLAIM_BY_ID)
                .then()
                .spec(ResponseSpecs.claim(200))
                .body("status", equalTo("ACTIVE"));
    }

    @Test
    @TmsLink("TC-CLM-022")
    @Story("Cancel a claim")
    @Severity(SeverityLevel.NORMAL)
    @Tag("negative")
    @Tag("staff")
    @DisplayName("TC-CLM-022 Cancelling a claim that does not exist gets 404")
    void cancelUnknownClaimGets404() {
        cancelAsStaff(Long.MAX_VALUE)
                .then()
                .spec(ResponseSpecs.error(404));
    }

    private Response cancelAsStaff(long claimId) {
        return given()
                .spec(staff)
                .pathParam("claimId", claimId)
                .when()
                .post(Endpoints.CLAIM_CANCELLATION);
    }

    private Response cancelWithoutToken(long claimId) {
        return given()
                .spec(publicCaller)
                .pathParam("claimId", claimId)
                .when()
                .post(Endpoints.CLAIM_CANCELLATION);
    }
}
