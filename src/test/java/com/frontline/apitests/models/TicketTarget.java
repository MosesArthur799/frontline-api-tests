package com.frontline.apitests.models;

import java.math.BigDecimal;

/** A fresh event + ticket type a test created for itself, with the values the claim should copy. */
public record TicketTarget(
        long eventId,
        String eventName,
        long ticketTypeId,
        String ticketTypeName,
        BigDecimal price) {
}
