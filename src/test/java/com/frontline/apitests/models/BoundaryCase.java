package com.frontline.apitests.models;

/**
 * One row of testdata/claim-boundaries.json: a value on a limit, or just past it, with the status
 * the API must answer and how many claims must exist afterwards.
 */
public record BoundaryCase(
        String description,
        int nameLength,
        String buyerPhone,
        int expectedStatus,
        int expectedClaimCount) {

    @Override
    public String toString() {
        return description;
    }
}
