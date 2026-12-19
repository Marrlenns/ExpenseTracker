package ru.expensetracker.telegram;

import java.util.List;

/**
 * Минимальный клиент Telegram Bot API. Интерфейс позволяет подменить его в тестах.
 */
public interface TelegramApi {

    /** Длинный опрос новых сообщений. */
    List<TelegramModels.Update> getUpdates(long offset, int timeoutSeconds);

    /** Отправить сообщение (HTML-разметка). buttons — ряды кнопок, может быть пустым. */
    void sendMessage(long chatId, String html, List<List<TelegramModels.Button>> buttons);

    /** Заменить текст сообщения и убрать кнопки. */
    void editMessage(long chatId, long messageId, String html);

    void answerCallback(String callbackQueryId, String text);

    TelegramModels.TgFile getFile(String fileId);

    byte[] downloadFile(String filePath);

    TelegramModels.BotUser getMe();

    void deleteWebhook();
}
