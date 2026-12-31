package com.rideclone.presence;

import com.google.gson.JsonObject;
import com.rideclone.protocol.Envelope;
import com.rideclone.protocol.MessageFormatException;
import com.rideclone.protocol.MessageParser;
import com.rideclone.protocol.MessageType;
import java.time.Clock;

public class PresenceClient {

    private final String senderId;
    private final MessageSender sender;
    private final PresenceListener listener;
    private final Clock clock;
    private final MessageParser parser = new MessageParser();

    public PresenceClient(String senderId, MessageSender sender, PresenceListener listener, Clock clock) {
        this.senderId = senderId;
        this.sender = sender;
        this.listener = listener;
        this.clock = clock;
    }

    public void sendHeartbeat() {
        Envelope ping = new Envelope(1, MessageType.PING, null, senderId, clock.instant(), new JsonObject());
        sender.send(parser.toJson(ping));
    }

    public void onMessage(String text) {
        try {
            Envelope message = parser.parse(text);
            if (message.type() != MessageType.PONG) {
                return;
            }
            JsonObject online = message.payload().getAsJsonObject("online");
            listener.onPresenceChanged(online.get("riders").getAsInt(), online.get("drivers").getAsInt());
        } catch (MessageFormatException e) {
            // Ignore unreadable messages; one bad frame shouldn't crash the app.
        }
    }
}
