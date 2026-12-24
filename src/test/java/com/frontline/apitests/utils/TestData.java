package com.frontline.apitests.utils;

import com.frontline.apitests.config.Config;
import com.frontline.apitests.models.BoundaryCase;
import com.frontline.apitests.models.ClaimRequest;
import com.frontline.apitests.models.EventRequest;
import com.frontline.apitests.models.InvalidClaimCase;
import com.frontline.apitests.models.InvalidEventCase;
import com.frontline.apitests.models.InvalidTicketTypeCase;
import com.frontline.apitests.models.TicketTypeRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

/**
 * Builds the values each test sends. Nothing is shared between tests:
 * every call gives a new Idempotency-Key and a buyer email no other test uses.
 */
public final class TestData {

    private static final String EMAIL_DOMAIN = "@example.com";
    private static final int VISIBLE_PHONE_DIGITS = 4;
    private static final int RANDOM_TEXT_LENGTH = 8;
    private static final int BUYERS_NEEDED = 2;

    private TestData() {
    }

    /** A new random UUID for the Idempotency-Key header. */
    public static String newIdempotencyKey() {
        return UUID.randomUUID().toString();
    }

    /** The first buyer from buyers.json, with an email no other test uses. */
    public static ClaimRequest uniqueBuyer() {
        ClaimRequest buyer = buyerAt(0);
        return buyer.withBuyerEmail(uniqueEmail(buyer.buyerEmail()));
    }

    /** The second buyer from buyers.json, with an email no other test uses. */
    public static ClaimRequest uniqueSecondBuyer() {
        ClaimRequest buyer = buyerAt(1);
        return buyer.withBuyerEmail(uniqueEmail(buyer.buyerEmail()));
    }

    /** An email address that has never been used for a claim. */
    public static String unusedEmail() {
        return "nobody." + shortRandomText() + EMAIL_DOMAIN;
    }

    public static List<InvalidClaimCase> invalidClaims() {
        return List.of(TestDataReader.invalidClaims());
    }

    public static List<BoundaryCase> boundaries() {
        return List.of(TestDataReader.boundaries());
    }

    public static List<InvalidEventCase> invalidEvents() {
        return List.of(TestDataReader.invalidEvents());
    }

    public static List<InvalidTicketTypeCase> invalidTicketTypes() {
        return List.of(TestDataReader.invalidTicketTypes());
    }

    public static EventRequest futureEvent() {
        return eventStartingIn(Config.eventDaysAhead());
    }

    /** A new event that starts the given number of days from now (negative: already started). */
    public static EventRequest eventStartingIn(int days) {
        String startsAt = LocalDateTime.now(ZoneOffset.UTC).plusDays(days)
                .truncatedTo(ChronoUnit.SECONDS).toString();
        return new EventRequest("API test event " + shortRandomText(), "API test venue", startsAt);
    }

    public static TicketTypeRequest ticketTypeWithSeats(int capacity) {
        return new TicketTypeRequest("API test pass " + shortRandomText(),
                new BigDecimal(Config.ticketTypePrice()), capacity);
    }

    /** A name of exactly the given number of letters (for the 100 / 101 limit). */
    public static String nameOfLength(int length) {
        return "A".repeat(length);
    }

    /** Public view of a name: first name plus initials. "Ama Mensah" becomes "Ama M.". */
    public static String maskedName(String fullName) {
        String[] words = fullName.trim().split(" ");
        StringBuilder masked = new StringBuilder(words[0]);
        for (int i = 1; i < words.length; i++) {
            masked.append(" ").append(words[i].charAt(0)).append(".");
        }
        return masked.toString();
    }

    /** The API keeps digits only: "+233241234567" comes back as "233241234567". */
    public static String digitsOnly(String phone) {
        return phone.replaceAll("[^0-9]", "");
    }

    /** Public view of a phone: only the last 4 digits. "233241234567" becomes "********4567". */
    public static String maskedPhone(String phone) {
        String digits = digitsOnly(phone);
        int hiddenCount = digits.length() - VISIBLE_PHONE_DIGITS;
        String lastFour = digits.substring(hiddenCount);
        return "*".repeat(hiddenCount) + lastFour;
    }

    /** Public view of an email: "ama@example.com" becomes "a***@example.com". */
    public static String maskedEmail(String email) {
        String lower = email.toLowerCase();
        char firstLetter = lower.charAt(0);
        String domain = lower.substring(lower.indexOf("@"));
        return firstLetter + "***" + domain;
    }

    /** One buyer from buyers.json, with a clear message if the file has too few rows. */
    private static ClaimRequest buyerAt(int index) {
        ClaimRequest[] buyers = TestDataReader.buyers();
        if (buyers.length < BUYERS_NEEDED) {
            throw new IllegalStateException("testdata/buyers.json needs at least " + BUYERS_NEEDED
                    + " buyers, but has " + buyers.length);
        }
        return buyers[index];
    }

    /** "ama.mensah@example.com" becomes "ama.mensah.1a2b3c4d@example.com". */
    private static String uniqueEmail(String email) {
        String name = email.substring(0, email.indexOf("@"));
        String domain = email.substring(email.indexOf("@"));
        return name + "." + shortRandomText() + domain;
    }

    /** Random letters and numbers, so every run uses new values. */
    private static String shortRandomText() {
        return UUID.randomUUID().toString().substring(0, RANDOM_TEXT_LENGTH);
    }
}
