package com.rideclone.presence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.rideclone.protocol.Envelope;
import com.rideclone.protocol.MessageParser;
import com.rideclone.protocol.MessageType;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PresenceClientTest {

    private static final Instant NOW = Instant.parse("2026-12-30T13:30:00Z");

    // Both are interfaces we own, so no real socket or screen is needed.
    @Mock MessageSender sender;
    @Mock PresenceListener listener;

    private PresenceClient client;

    @BeforeEach
    void setUp() {
        client = new PresenceClient("rider-1", sender, listener, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void heartbeatSendsPing() throws Exception {
        client.sendHeartbeat();

        ArgumentCaptor<String> sent = ArgumentCaptor.forClass(String.class);
        verify(sender).send(sent.capture());
        Envelope ping = new MessageParser().parse(sent.getValue());
        assertEquals(MessageType.PING, ping.type());
        assertEquals("rider-1", ping.senderId());
        assertEquals(NOW, ping.timestamp());
    }

    @Test
    void pongUpdatesOnlineCounts() {
        client.onMessage("{\"v\":1,\"type\":\"PONG\",\"tripId\":null,\"senderId\":\"server\","
                + "\"timestamp\":\"2026-12-30T13:30:00Z\",\"payload\":{\"fromId\":\"driver-1\","
                + "\"fromRole\":\"DRIVER\",\"online\":{\"riders\":1,\"drivers\":2}}}");

        verify(listener).onPresenceChanged(1, 2);
    }

    @Test
    void garbageIsIgnored() {
        client.onMessage("not json");

        verifyNoInteractions(listener);
    }
}
