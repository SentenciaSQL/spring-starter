package com.example.boilerplate.notification.service;

import java.time.Duration;

/** A message to deliver to a user. {@code token} and {@code validity} are set only for link-based messages. */
public record Notification(NotificationType type, String recipient, String recipientName, String token, Duration validity) {

    @Override
    public String toString() {
        return "Notification[type=" + type + "]";
    }
}
