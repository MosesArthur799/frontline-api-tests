package com.frontline.apitests.models;

/** One row of testdata/invalid-claims.json: a bad body and the field the API must name in the 400. */
public record InvalidClaimCase(String description, String buyerName, String buyerPhone, String buyerEmail,
                               String invalidField) {

    public ClaimRequest toRequest() {
        return new ClaimRequest(buyerName, buyerPhone, buyerEmail);
    }

    @Override
    public String toString() {
        return description;
    }
}
