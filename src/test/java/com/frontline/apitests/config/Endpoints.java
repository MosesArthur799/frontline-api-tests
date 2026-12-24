package com.frontline.apitests.config;

/**
 * Every path, header and query parameter name the tests use, written once.
 * Values in {braces} are filled in with pathParam().
 */
public final class Endpoints {

    public static final String CLAIMS_FOR_TICKET_TYPE =
            "/api/events/{eventId}/ticket-types/{ticketTypeId}/claims";
    public static final String CLAIM_BY_ID = "/api/claims/{claimId}";
    public static final String CLAIMS = "/api/claims";
    public static final String CLAIM_CANCELLATION = "/api/claims/{claimId}/cancellation";

    public static final String EVENTS = "/api/events";
    public static final String EVENT_BY_ID = "/api/events/{eventId}";
    public static final String TICKET_TYPES = "/api/events/{eventId}/ticket-types";
    public static final String TICKET_TYPE_BY_ID =
            "/api/events/{eventId}/ticket-types/{ticketTypeId}";

    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    public static final String IDEMPOTENT_REPLAYED = "Idempotent-Replayed";
    public static final String STAFF_TOKEN = "X-Staff-Token";

    public static final String BUYER_EMAIL = "buyerEmail";

    private Endpoints() {
    }
}
