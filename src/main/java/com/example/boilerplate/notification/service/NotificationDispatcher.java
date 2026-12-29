package com.example.boilerplate.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Delivers notifications asynchronously and only after the originating transaction commits. */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationDispatcher {

    private final ApplicationEventPublisher publisher;
    private final NotificationService notificationService;

    public void dispatch(Notification notification) {
        publisher.publishEvent(notification);
    }

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void onNotification(Notification notification) {
        try {
            notificationService.send(notification);
        } catch (RuntimeException e) {
            log.error("Failed to deliver {} notification: {}", notification.type(), e.getClass().getSimpleName());
        }
    }
}
