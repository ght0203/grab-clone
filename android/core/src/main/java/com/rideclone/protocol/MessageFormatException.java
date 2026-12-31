package com.rideclone.protocol;

/** Checked (extends Exception, not RuntimeException): callers must catch or declare it. */
public class MessageFormatException extends Exception {
    public MessageFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
