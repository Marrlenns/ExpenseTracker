package ru.expensetracker.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.expensetracker.config.WebConfig;
import ru.expensetracker.user.User;
import ru.expensetracker.user.UserRepository;

import java.util.List;
import java.util.Locale;

/**
 * Уведомления: сохраняются в приложении (колокольчик в шапке) и отправляются во внешние каналы —
 * Telegram и email, если пользователь их включил.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    /** Внешние сообщения (Telegram, почта) пишем на русском — основном языке приложения. */
    public static final Locale OUTBOUND_LOCALE = WebConfig.RUSSIAN;

    private final NotificationRepository notifications;
    private final UserRepository users;
    private final MessageSource messages;
    private final List<NotificationChannel> channels;

    public NotificationService(NotificationRepository notifications, UserRepository users, MessageSource messages,
                               List<NotificationChannel> channels) {
        this.notifications = notifications;
        this.users = users;
        this.messages = messages;
        this.channels = channels;
    }

    /** Создать уведомление и разослать его по внешним каналам. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Notification notify(Long userId, NotificationType type, String link, String messageKey, String... args) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setLink(link);
        n.setMessageKey(messageKey);
        n.setArgs(List.of(args));
        Notification saved = notifications.save(n);
        users.findById(userId).ifPresent(user -> deliver(user, saved));
        return saved;
    }

    private void deliver(User user, Notification n) {
        String text = render(n, OUTBOUND_LOCALE);
        String subject = messages.getMessage("notification.subject." + n.getType(), null,
                messages.getMessage("app.name", null, OUTBOUND_LOCALE), OUTBOUND_LOCALE);
        for (NotificationChannel channel : channels) {
            try {
                if (channel.isEnabledFor(user)) {
                    channel.send(user, subject, text);
                }
            } catch (RuntimeException e) {
                log.warn("Не удалось отправить уведомление через {}: {}", channel.getClass().getSimpleName(), e.getMessage());
            }
        }
    }

    public String render(Notification n, Locale locale) {
        return messages.getMessage(n.getMessageKey(), n.args(), n.getMessageKey(), locale);
    }

    @Transactional(readOnly = true)
    public Page<Notification> list(Long userId, Pageable pageable) {
        return notifications.findByUserIdOrderByCreatedAtDesc(userId, pageable);
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notifications.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markAllRead(Long userId) {
        notifications.markAllRead(userId);
    }

    /** Асинхронная обёртка — чтобы отправка в Telegram/почту не задерживала ответ пользователю. */
    @Async
    public void notifyAsync(Long userId, NotificationType type, String link, String messageKey, String... args) {
        notify(userId, type, link, messageKey, args);
    }
}
