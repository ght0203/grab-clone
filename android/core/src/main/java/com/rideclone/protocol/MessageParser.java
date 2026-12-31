package com.rideclone.protocol;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.time.Instant;

public class MessageParser {

    public Envelope parse(String json) throws MessageFormatException {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            int version = root.get("v").getAsInt();
            if (version != 1) {
                throw new IllegalArgumentException("unsupported version " + version);
            }
            JsonElement tripId = root.get("tripId");
            return new Envelope(
                    version,
                    MessageType.valueOf(root.get("type").getAsString()),
                    tripId == null || tripId.isJsonNull() ? null : tripId.getAsString(),
                    root.get("senderId").getAsString(),
                    Instant.parse(root.get("timestamp").getAsString()),
                    root.getAsJsonObject("payload"));
        } catch (RuntimeException e) {
            // Gson and java.time throw unchecked exceptions; turn them into our checked one.
            throw new MessageFormatException("invalid message", e);
        }
    }

    public String toJson(Envelope message) {
        JsonObject root = new JsonObject();
        root.addProperty("v", message.v());
        root.addProperty("type", message.type().name());
        root.addProperty("tripId", message.tripId());
        root.addProperty("senderId", message.senderId());
        root.addProperty("timestamp", message.timestamp().toString());
        root.add("payload", message.payload());
        return root.toString();
    }
}
