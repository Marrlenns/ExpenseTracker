package ru.expensetracker.telegram;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Объекты Telegram Bot API (только нужные поля). Документация: https://core.telegram.org/bots/api
 */
public final class TelegramModels {

    private TelegramModels() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Response<T>(boolean ok, T result, String description) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Update(@JsonProperty("update_id") long updateId,
                         Message message,
                         @JsonProperty("callback_query") CallbackQuery callbackQuery) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Message(@JsonProperty("message_id") long messageId,
                          From from,
                          Chat chat,
                          String text,
                          String caption,
                          List<PhotoSize> photo,
                          Document document) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Chat(long id) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record From(long id, @JsonProperty("first_name") String firstName, String username) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PhotoSize(@JsonProperty("file_id") String fileId,
                            @JsonProperty("file_size") Long fileSize,
                            int width, int height) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Document(@JsonProperty("file_id") String fileId,
                           @JsonProperty("file_name") String fileName,
                           @JsonProperty("mime_type") String mimeType,
                           @JsonProperty("file_size") Long fileSize) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CallbackQuery(String id, From from, Message message, String data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TgFile(@JsonProperty("file_id") String fileId,
                         @JsonProperty("file_path") String filePath,
                         @JsonProperty("file_size") Long fileSize) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record BotUser(long id, String username) {
    }

    /** Кнопка под сообщением: текст и данные, которые вернутся в callback_query. */
    public record Button(String text, String callbackData) {
    }
}
