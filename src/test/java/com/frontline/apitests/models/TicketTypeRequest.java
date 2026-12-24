package com.frontline.apitests.models;

import java.math.BigDecimal;

/** The body of a request that creates or changes a ticket type. */
public record TicketTypeRequest(String name, BigDecimal price, int capacity) {
}
