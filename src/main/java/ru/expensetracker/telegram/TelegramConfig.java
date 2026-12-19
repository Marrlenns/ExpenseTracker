package ru.expensetracker.telegram;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.expensetracker.config.AppProperties;

@Configuration
public class TelegramConfig {

    /** Бот включён, если app.telegram.enabled=true и задан токен. */
    public static boolean isEnabled(AppProperties properties) {
        AppProperties.Telegram t = properties.telegram();
        return t != null && t.enabled() && t.botToken() != null && !t.botToken().isBlank();
    }

    @Bean
    public TelegramApi telegramApi(AppProperties properties) {
        String token = properties.telegram() != null ? properties.telegram().botToken() : null;
        return new HttpTelegramApi(token == null ? "" : token.trim());
    }
}
