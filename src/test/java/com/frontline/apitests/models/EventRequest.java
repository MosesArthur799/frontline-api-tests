package com.frontline.apitests.models;

/** The body of a request that creates or changes an event. */
public record EventRequest(String name, String venue, String startsAt) {
}
