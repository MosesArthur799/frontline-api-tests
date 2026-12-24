package com.frontline.apitests.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/**
 * A claim as the API returns it. Unknown fields are ignored on purpose, so a new field added to
 * the API later does not break the tests.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ClaimResponse(
        Long id,
        Long eventId,
        Long ticketTypeId,
        String eventName,
        String ticketTypeName,
        BigDecimal price,
        String buyerName,
        String buyerPhone,
        String buyerEmail,
        String status,
        String claimedAt,
        String cancelledAt) {
}
