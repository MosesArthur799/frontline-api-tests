package com.frontline.apitests.base;

import com.frontline.apitests.config.Endpoints;
import com.frontline.apitests.specs.RequestSpecs;
import io.qameta.allure.Epic;
import io.qameta.allure.Owner;
import io.restassured.RestAssured;
import io.restassured.config.LogConfig;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeAll;

/** What every test class shares: the two callers and logging on failure. */
@Epic("Frontline Tickets API")
@Owner("Moses Arthur")
public abstract class BaseTest {

    protected static RequestSpecification publicCaller;
    protected static RequestSpecification staff;

    @BeforeAll
    static void setUpSpecs() {
        // Prints the full request and response in the console only when a check fails.
        // The staff token is hidden there and in the Allure report, because the report is public.
        RestAssured.config = RestAssured.config().logConfig(LogConfig.logConfig()
                .enableLoggingOfRequestAndResponseIfValidationFails()
                .blacklistHeader(Endpoints.STAFF_TOKEN));
        publicCaller = RequestSpecs.publicCaller();
        staff = RequestSpecs.staff();
    }
}
