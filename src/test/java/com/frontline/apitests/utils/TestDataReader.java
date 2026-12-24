package com.frontline.apitests.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.frontline.apitests.models.BoundaryCase;
import com.frontline.apitests.models.ClaimRequest;
import com.frontline.apitests.models.InvalidClaimCase;
import com.frontline.apitests.models.InvalidEventCase;
import com.frontline.apitests.models.InvalidTicketTypeCase;

import java.io.IOException;
import java.io.InputStream;

/** Reads the JSON files in src/test/resources/testdata into Java objects. */
public final class TestDataReader {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private TestDataReader() {
    }

    public static ClaimRequest[] buyers() {
        return read("testdata/buyers.json", ClaimRequest[].class);
    }

    public static InvalidClaimCase[] invalidClaims() {
        return read("testdata/invalid-claims.json", InvalidClaimCase[].class);
    }

    public static BoundaryCase[] boundaries() {
        return read("testdata/claim-boundaries.json", BoundaryCase[].class);
    }

    public static InvalidEventCase[] invalidEvents() {
        return read("testdata/invalid-events.json", InvalidEventCase[].class);
    }

    public static InvalidTicketTypeCase[] invalidTicketTypes() {
        return read("testdata/invalid-ticket-types.json", InvalidTicketTypeCase[].class);
    }

    /** Reads one JSON file from the test resources into the given type. */
    private static <T> T read(String path, Class<T> type) {
        try (InputStream file = TestDataReader.class.getClassLoader().getResourceAsStream(path)) {
            if (file == null) {
                throw new IllegalStateException(path + " not found in src/test/resources");
            }
            return MAPPER.readValue(file, type);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + path, e);
        }
    }
}
