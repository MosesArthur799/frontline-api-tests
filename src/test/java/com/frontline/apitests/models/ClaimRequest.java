package com.frontline.apitests.models;

/** The body of POST .../claims. A plain old Java object (POJO): REST Assured turns it into JSON. */
public class ClaimRequest {

    private String buyerName;
    private String buyerPhone;
    private String buyerEmail;

    public ClaimRequest() {
    }

    public ClaimRequest(String buyerName, String buyerPhone, String buyerEmail) {
        this.buyerName = buyerName;
        this.buyerPhone = buyerPhone;
        this.buyerEmail = buyerEmail;
    }

    /** A copy with a different name: used for "same key, different details". */
    public ClaimRequest withBuyerName(String newName) {
        return new ClaimRequest(newName, buyerPhone, buyerEmail);
    }

    public ClaimRequest withBuyerPhone(String newPhone) {
        return new ClaimRequest(buyerName, newPhone, buyerEmail);
    }

    public ClaimRequest withBuyerEmail(String newEmail) {
        return new ClaimRequest(buyerName, buyerPhone, newEmail);
    }

    public String getBuyerName() {
        return buyerName;
    }

    public void setBuyerName(String buyerName) {
        this.buyerName = buyerName;
    }

    public String getBuyerPhone() {
        return buyerPhone;
    }

    public void setBuyerPhone(String buyerPhone) {
        this.buyerPhone = buyerPhone;
    }

    public String getBuyerEmail() {
        return buyerEmail;
    }

    public void setBuyerEmail(String buyerEmail) {
        this.buyerEmail = buyerEmail;
    }

    @Override
    public String toString() {
        return "ClaimRequest{buyerName='" + buyerName + "'}";
    }
}
