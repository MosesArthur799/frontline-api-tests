package com.frontline.apitests.config;

/** Every path the tests call, written once. Values in {braces} are filled in with pathParam(). */
public final class Endpoints {

    // ---- The claim feature: the endpoints under test ----
    public static final String CLAIMS_FOR_TICKET_TYPE = "/api/events/{eventId}/ticket-types/{ticketTypeId}/claims";
    public static final String CLAIM_BY_ID = "/api/claims/{claimId}";
    public static final String CLAIMS = "/api/claims";
    public static final String CLAIM_CANCELLATION = "/api/claims/{claimId}/cancellation";

    // ---- Inherited endpoints: used ONLY to create test data, never tested ----
    public static final String EVENTS = "/api/events";
    public static final String TICKET_TYPES = "/api/events/{eventId}/ticket-types";

    // ---- Header names from the API contract ----
    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    public static final String IDEMPOTENT_REPLAYED = "Idempotent-Replayed";
    public static final String STAFF_TOKEN = "X-Staff-Token";

    // ---- Query parameter names from the API contract ----
    public static final String BUYER_EMAIL = "buyerEmail";

    private Endpoints() {
    }
}
