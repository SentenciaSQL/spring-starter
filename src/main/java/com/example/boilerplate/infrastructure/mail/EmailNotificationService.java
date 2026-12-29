package com.example.boilerplate.infrastructure.mail;

import com.example.boilerplate.config.properties.NotificationProperties;
import com.example.boilerplate.notification.service.Notification;
import com.example.boilerplate.notification.service.NotificationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationService implements NotificationService {

    private static final String TOKEN = "{token}";

    private final JavaMailSender mailSender;
    private final NotificationProperties properties;
    private final String applicationName;

    public EmailNotificationService(JavaMailSender mailSender, NotificationProperties properties,
                                    @Value("${spring.application.name}") String applicationName) {
        for (String url : new String[] {properties.activationUrl(), properties.verificationUrl(), properties.passwordResetUrl()}) {
            if (!url.contains(TOKEN)) {
                throw new IllegalStateException("Notification URLs must contain the {token} placeholder");
            }
        }
        this.mailSender = mailSender;
        this.properties = properties;
        this.applicationName = applicationName;
    }

    @Override
    public void send(Notification notification) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.from());
        message.setTo(notification.recipient());
        switch (notification.type()) {
            case ACCOUNT_ACTIVATION -> fill(message, "Activate your account",
                    linkBody("An account has been created for you. Activate it and choose a password:",
                            properties.activationUrl(), notification));
            case EMAIL_VERIFICATION -> fill(message, "Verify your email address",
                    linkBody("Confirm your email address:", properties.verificationUrl(), notification));
            case PASSWORD_RESET -> fill(message, "Reset your password",
                    linkBody("We received a request to reset your password:", properties.passwordResetUrl(), notification));
            case PASSWORD_CHANGED -> fill(message, "Your password was changed",
                    "The password for your account was changed. If this was not you, contact an administrator immediately.");
        }
        message.setText("Hello " + notification.recipientName() + ",\n\n" + message.getText() + "\n\n" + applicationName);
        mailSender.send(message);
    }

    private void fill(SimpleMailMessage message, String subject, String body) {
        message.setSubject("[" + applicationName + "] " + subject);
        message.setText(body);
    }

    private static String linkBody(String intro, String template, Notification notification) {
        return intro + "\n\n" + template.replace(TOKEN, notification.token())
                + "\n\nThis link expires in " + notification.validity().toMinutes()
                + " minutes. If you did not expect this email, you can ignore it.";
    }
}
