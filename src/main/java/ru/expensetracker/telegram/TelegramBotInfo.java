package ru.expensetracker.telegram;

import org.springframework.stereotype.Component;
import ru.expensetracker.config.AppProperties;

/** Состояние бота для страниц приложения: включён ли он и как называется. */
@Component
public class TelegramBotInfo {

    private final boolean enabled;
    private volatile String username;
    private volatile String lastError;

    public TelegramBotInfo(AppProperties properties) {
        this.enabled = TelegramConfig.isEnabled(properties);
    }

    public boolean isEnabled() { return enabled; }
    public String getUsername() { return username; }
    void setUsername(String username) { this.username = username; }
    public String getLastError() { return lastError; }
    void setLastError(String lastError) { this.lastError = lastError; }

    /** Ссылка для привязки: https://t.me/бот?start=КОД */
    public String linkUrl(String code) {
        return username == null ? null : "https://t.me/" + username + "?start=" + code;
    }
}
