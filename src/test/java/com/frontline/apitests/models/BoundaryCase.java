package com.frontline.apitests.models;

/**
 * One row of testdata/claim-boundaries.json: a value right on (or just past) a limit and the status
 * the API must answer. nameLength makes a name of exactly that many letters, so no long string is typed.
 */
public record BoundaryCase(String description, Integer nameLength, String buyerPhone, int expectedStatus) {

    @Override
    public String toString() {
        return description;
    }
}
