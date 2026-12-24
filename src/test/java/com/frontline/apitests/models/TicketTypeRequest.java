package com.frontline.apitests.models;

import java.math.BigDecimal;

/** Body for creating a test ticket type (setup only; the ticket-type endpoints are not under test). */
public record TicketTypeRequest(String name, BigDecimal price, int capacity) {
}
