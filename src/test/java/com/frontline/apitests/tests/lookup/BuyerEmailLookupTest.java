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
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;

@Feature("Claim lookup")
@DisplayName("GET claims by buyer email (staff only)")
class BuyerEmailLookupTest extends BaseTest {

    private static final String BUYER_EMAIL = "buyerEmail";

    @Test
    @TmsLink("TC-CLM-015")
    @Story("Find a buyer's claims")
    @Severity(SeverityLevel.NORMAL)
    @Tag("positive")
    @Tag("staff")
    @DisplayName("TC-CLM-015 Staff find all claims for a buyer email")
    void staffFindClaimsByEmail() {
        TicketTarget target = TestSetup.newTicketType();
        ClaimRequest buyer = TestData.uniqueBuyer();
        ClaimResponse claim = TestSetup.claim(target, buyer);

        given()
                .spec(staff)
                .queryParam(BUYER_EMAIL, buyer.getBuyerEmail())
                .when()
                .get(Endpoints.CLAIMS)
                .then()
                .spec(ResponseSpecs.claimList())
                .body("size()", equalTo(1))
                .body("id", contains(claim.getId().intValue()))
                .body("[0].buyerEmail", equalTo(buyer.getBuyerEmail().toLowerCase()));
    }

    @Test
    @TmsLink("TC-CLM-016")
    @Story("Find a buyer's claims")
    @Severity(SeverityLevel.MINOR)
    @Tag("positive")
    @Tag("staff")
    @DisplayName("TC-CLM-016 An email with no claims gives 200 and an empty list")
    void unknownEmailGivesEmptyList() {
        given()
                .spec(staff)
                .queryParam(BUYER_EMAIL, TestData.unusedEmail())
                .when()
                .get(Endpoints.CLAIMS)
                .then()
                .spec(ResponseSpecs.claimList())
                .body("$", empty());
    }

    @Test
    @TmsLink("TC-CLM-017")
    @Story("Find a buyer's claims")
    @Severity(SeverityLevel.NORMAL)
    @Tag("negative")
    @Tag("staff")
    @DisplayName("TC-CLM-017 A lookup without the buyerEmail parameter gets 400 naming the parameter")
    void lookupWithoutEmailGets400() {
        given()
                .spec(staff)
                .when()
                .get(Endpoints.CLAIMS)
                .then()
                .spec(ResponseSpecs.error(400))
                .body("fields", hasKey(BUYER_EMAIL));
    }

    @Test
    @TmsLink("TC-CLM-018")
    @Story("Staff only")
    @Severity(SeverityLevel.CRITICAL)
    @Tag("negative")
    @DisplayName("TC-CLM-018 A lookup without a staff token gets 401 and shows no buyer data")
    void lookupWithoutTokenGets401() {
        TicketTarget target = TestSetup.newTicketType();
        ClaimRequest buyer = TestData.uniqueBuyer();
        TestSetup.claim(target, buyer);

        given()
                .spec(publicCaller)
                .queryParam(BUYER_EMAIL, buyer.getBuyerEmail())
                .when()
                .get(Endpoints.CLAIMS)
                .then()
                .spec(ResponseSpecs.error(401));
    }
}
