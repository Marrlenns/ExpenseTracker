package ru.expensetracker.notification;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import ru.expensetracker.user.User;

/**
 * Уведомления по email. Работает, только если в application.yml настроен SMTP (spring.mail.host и т.д.).
 */
@Component
public class EmailNotificationChannel implements NotificationChannel {

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String from;

    public EmailNotificationChannel(ObjectProvider<JavaMailSender> mailSender,
                                    @Value("${app.mail.from:}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    public boolean isConfigured() {
        return mailSender.getIfAvailable() != null;
    }

    @Override
    public boolean isEnabledFor(User user) {
        return user.isNotifyEmail() && isConfigured();
    }

    @Override
    public void send(User user, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        if (from != null && !from.isBlank()) {
            message.setFrom(from);
        }
        message.setTo(user.getEmail());
        message.setSubject(subject);
        message.setText(text);
        mailSender.getObject().send(message);
    }
}
