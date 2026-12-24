package com.frontline.apitests.tests.lookup;

import com.frontline.apitests.base.BaseTest;
import com.frontline.apitests.config.Endpoints;
import com.frontline.apitests.models.ClaimRequest;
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
import static org.hamcrest.Matchers.equalTo;

@Feature("Claim lookup")
@DisplayName("GET claim by id")
class GetClaimTest extends BaseTest {

    @Test
    @TmsLink("TC-CLM-010")
    @Story("Buyer details are private")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("positive")
    @DisplayName("TC-CLM-010 Without a staff token the name, phone and email are masked")
    void publicViewIsMasked() {
        TicketTarget target = TestSetup.newTicketType();
        ClaimRequest buyer = TestData.uniqueBuyer();
        ClaimResponse claim = TestSetup.claim(target, buyer);

        given()
                .spec(publicCaller)
                .pathParam("claimId", claim.getId())
                .when()
                .get(Endpoints.CLAIM_BY_ID)
                .then()
                .spec(ResponseSpecs.claim(200))
                .body("id", equalTo(claim.getId().intValue()))
                .body("buyerName", equalTo(TestData.maskedName(buyer.getBuyerName())))
                .body("buyerPhone", equalTo(TestData.maskedPhone(buyer.getBuyerPhone())))
                .body("buyerEmail", equalTo(TestData.maskedEmail(buyer.getBuyerEmail())));
    }

    @Test
    @TmsLink("TC-CLM-025")
    @Story("Buyer details are private")
    @Severity(SeverityLevel.NORMAL)
    @Tag("positive")
    @Tag("staff")
    @DisplayName("TC-CLM-025 With the staff token the full name, phone and email are shown")
    void staffViewIsFull() {
        TicketTarget target = TestSetup.newTicketType();
        ClaimRequest buyer = TestData.uniqueBuyer();
        ClaimResponse claim = TestSetup.claim(target, buyer);

        given()
                .spec(staff)
                .pathParam("claimId", claim.getId())
                .when()
                .get(Endpoints.CLAIM_BY_ID)
                .then()
                .spec(ResponseSpecs.claim(200))
                .body("buyerName", equalTo(buyer.getBuyerName()))
                .body("buyerPhone", equalTo(TestData.digitsOnly(buyer.getBuyerPhone())))
                .body("buyerEmail", equalTo(buyer.getBuyerEmail().toLowerCase()));
    }

    @Test
    @TmsLink("TC-CLM-011")
    @Story("Claim lookup")
    @Severity(SeverityLevel.NORMAL)
    @Tag("negative")
    @DisplayName("TC-CLM-011 A claim id that does not exist gets 404 in the error shape")
    void unknownClaimGets404() {
        given()
                .spec(publicCaller)
                .pathParam("claimId", Long.MAX_VALUE)
                .when()
                .get(Endpoints.CLAIM_BY_ID)
                .then()
                .spec(ResponseSpecs.error(404));
    }
}
