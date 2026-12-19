package ru.expensetracker.telegram;

import org.springframework.stereotype.Component;
import ru.expensetracker.notification.NotificationChannel;
import ru.expensetracker.user.User;

import java.util.List;

/** Отправка уведомлений в Telegram, если бот включён и пользователь привязал чат. */
@Component
public class TelegramNotificationChannel implements NotificationChannel {

    private final TelegramApi api;
    private final TelegramBotInfo info;

    public TelegramNotificationChannel(TelegramApi api, TelegramBotInfo info) {
        this.api = api;
        this.info = info;
    }

    @Override
    public boolean isEnabledFor(User user) {
        return info.isEnabled() && user.isNotifyTelegram() && user.getTelegramChatId() != null;
    }

    @Override
    public void send(User user, String subject, String text) {
        api.sendMessage(user.getTelegramChatId(), "🔔 <b>" + TelegramBotService.escape(subject) + "</b>\n"
                + TelegramBotService.escape(text), List.of());
    }
}
