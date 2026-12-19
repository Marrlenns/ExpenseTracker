package ru.expensetracker.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Настройки приложения из application.yml (раздел app.*).
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String storageDir,
        String defaultCurrency,
        boolean demoData,
        Ocr ocr,
        Jwt jwt,
        Telegram telegram,
        /** Адрес приложения для ссылок в Telegram и письмах, например https://money.example.kg */
        String baseUrl
) {
    /**
     * Telegram-бот. Токен выдаёт @BotFather. Имя бота определяется автоматически.
     */
    public record Telegram(boolean enabled, String botToken) {
    }

    public record Ocr(boolean enabled, String tessdataPath, String language, String engine, String tesseractPath) {
    }

    public record Jwt(String secret, Duration ttl) {
    }
}
