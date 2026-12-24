package com.frontline.apitests.specs;

import com.frontline.apitests.config.Config;
import com.frontline.apitests.config.Endpoints;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

/** The settings every request shares, written once instead of in every test. */
public final class RequestSpecs {

    private RequestSpecs() {
    }

    /** A normal caller (the website): JSON in and out, every request and response attached to Allure. */
    public static RequestSpecification publicCaller() {
        return new RequestSpecBuilder()
                .setBaseUri(Config.baseUri())
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .addFilter(new AllureRestAssured())
                .build();
    }

    /** A staff member: the same as a normal caller, plus the X-Staff-Token header. */
    public static RequestSpecification staff() {
        return new RequestSpecBuilder()
                .addRequestSpecification(publicCaller())
                .addHeader(Endpoints.STAFF_TOKEN, Config.staffToken())
                .build();
    }
}
