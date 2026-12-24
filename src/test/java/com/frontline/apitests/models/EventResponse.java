package com.frontline.apitests.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** An event as the API returns it. Unknown fields are ignored on purpose. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EventResponse(Long id, String name, String venue, String startsAt) {
}
