package com.frontline.apitests.models;

/** One row of testdata/invalid-events.json: a bad event and the field the API must name. */
public record InvalidEventCase(
        String description,
        String name,
        String venue,
        String startsAt,
        String invalidField) {

    public EventRequest toRequest() {
        return new EventRequest(name, venue, startsAt);
    }

    @Override
    public String toString() {
        return description;
    }
}
