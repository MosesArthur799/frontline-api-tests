package com.frontline.apitests.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/** A ticket type as the API returns it. Unknown fields are ignored on purpose. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TicketTypeResponse(
        Long id,
        Long eventId,
        String name,
        BigDecimal price,
        int capacity) {
}
