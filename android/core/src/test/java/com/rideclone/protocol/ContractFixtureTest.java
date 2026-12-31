package com.rideclone.protocol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ContractFixtureTest {

    @ParameterizedTest
    @CsvSource({
            "ping,PING",
            "pong,PONG",
            "driver_location,DRIVER_LOCATION",
            "ride_request,RIDE_REQUEST",
            "ride_accept,RIDE_ACCEPT",
            "ride_status,RIDE_STATUS"
    })
    void fixtureHasV1Envelope(String file, String expectedType) throws IOException {
        // "final" means this variable can't be reassigned.
        final Path path = Path.of(System.getProperty("contracts.dir"), file + ".json");
        final JsonObject root = JsonParser.parseString(Files.readString(path)).getAsJsonObject();

        assertEquals(1, root.get("v").getAsInt());
        assertEquals(expectedType, root.get("type").getAsString());
        for (String field : new String[] {"tripId", "senderId", "timestamp", "payload"}) {
            assertTrue(root.has(field), "missing " + field);
        }
    }
}
