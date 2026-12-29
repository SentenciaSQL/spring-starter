package com.example.boilerplate.notification.service;

/** Delivery channel for user notifications. Implement to add other channels or providers. */
public interface NotificationService {

    void send(Notification notification);
}
