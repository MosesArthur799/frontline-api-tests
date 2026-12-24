package com.frontline.apitests.models;

import java.math.BigDecimal;

/** One row of testdata/invalid-ticket-types.json: bad details and the field the API must name. */
public record InvalidTicketTypeCase(
        String description,
        String name,
        BigDecimal price,
        int capacity,
        String invalidField) {

    public TicketTypeRequest toRequest() {
        return new TicketTypeRequest(name, price, capacity);
    }

    @Override
    public String toString() {
        return description;
    }
}
