package ru.expensetracker.notification;

import ru.expensetracker.user.User;

/**
 * Внешний канал доставки уведомлений (Telegram, email). Реализации — Spring-бины,
 * NotificationService отправляет через все включённые у пользователя каналы.
 */
public interface NotificationChannel {

    /** Включён ли канал у пользователя и настроен ли в приложении. */
    boolean isEnabledFor(User user);

    void send(User user, String subject, String text);
}
