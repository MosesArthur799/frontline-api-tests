package com.frontline.apitests.models;

/** Body for creating a test event (setup only; the event endpoints are not under test). */
public record EventRequest(String name, String venue, String startsAt) {
}
