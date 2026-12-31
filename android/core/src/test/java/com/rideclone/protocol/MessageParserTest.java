package com.rideclone.protocol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MessageParserTest {

    private final MessageParser parser = new MessageParser();

    private static String fixture(String name) throws IOException {
        return Files.readString(Path.of(System.getProperty("contracts.dir"), name + ".json"));
    }

    @Test
    void parsesPingEnvelope() throws Exception {
        Envelope message = parser.parse(fixture("ping"));

        // A record generates accessors named after its fields: type(), not getType().
        assertEquals(1, message.v());
        assertEquals(MessageType.PING, message.type());
        assertNull(message.tripId());
        assertEquals("rider-1", message.senderId());
        assertEquals(Instant.parse("2026-12-30T13:30:00Z"), message.timestamp());
    }

    @Test
    void keepsRouteInPayload() throws Exception {
        Envelope message = parser.parse(fixture("ride_request"));

        assertEquals(5600, message.payload().getAsJsonObject("route").get("distanceMeters").getAsInt());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ping", "pong", "driver_location", "ride_request", "ride_accept", "ride_status"})
    void survivesRoundTrip(String name) throws Exception {
        Envelope first = parser.parse(fixture(name));

        assertEquals(first, parser.parse(parser.toJson(first)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "not json",
            "{}",
            "{\"v\":2,\"type\":\"PING\",\"senderId\":\"a\",\"timestamp\":\"2026-12-30T13:30:00Z\",\"payload\":{}}",
            "{\"v\":1,\"type\":\"NOPE\",\"senderId\":\"a\",\"timestamp\":\"2026-12-30T13:30:00Z\",\"payload\":{}}",
            "{\"v\":1,\"type\":\"PING\",\"senderId\":\"a\",\"timestamp\":\"yesterday\",\"payload\":{}}"
    })
    void rejectsInvalidMessages(String json) {
        // MessageFormatException should be a *checked* exception: callers must handle it.
        assertThrows(MessageFormatException.class, () -> parser.parse(json));
    }
}
