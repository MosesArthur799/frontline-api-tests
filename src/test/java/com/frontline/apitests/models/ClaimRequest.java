package com.frontline.apitests.models;

/** The body of a claim request. REST Assured turns it into JSON. */
public record ClaimRequest(String buyerName, String buyerPhone, String buyerEmail) {

    public ClaimRequest withBuyerName(String newName) {
        return new ClaimRequest(newName, buyerPhone, buyerEmail);
    }

    public ClaimRequest withBuyerPhone(String newPhone) {
        return new ClaimRequest(buyerName, newPhone, buyerEmail);
    }

    public ClaimRequest withBuyerEmail(String newEmail) {
        return new ClaimRequest(buyerName, buyerPhone, newEmail);
    }
}
