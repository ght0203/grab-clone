package com.rideclone.protocol;

import com.google.gson.JsonObject;
import java.time.Instant;

/** One message on the wire. tripId is null for PING and PONG. */
public record Envelope(
        int v,
        MessageType type,
        String tripId,
        String senderId,
        Instant timestamp,
        JsonObject payload) {
}
