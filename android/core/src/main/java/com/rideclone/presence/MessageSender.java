package com.rideclone.presence;

/** Anything that can send text. OkHttp will implement this in the app. */
public interface MessageSender {
    void send(String text);
}
