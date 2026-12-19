package ru.expensetracker.telegram;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Подмена Telegram API в тестах: запоминает отправленные сообщения, файлы отдаёт из памяти. */
public class FakeTelegramApi implements TelegramApi {

    public record Sent(long chatId, String text, List<List<TelegramModels.Button>> buttons) {
    }

    public final List<Sent> sent = new CopyOnWriteArrayList<>();
    public volatile byte[] fileContent = new byte[0];

    @Override
    public List<TelegramModels.Update> getUpdates(long offset, int timeoutSeconds) {
        try {
            Thread.sleep(200);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return List.of();
    }

    @Override
    public void sendMessage(long chatId, String html, List<List<TelegramModels.Button>> buttons) {
        sent.add(new Sent(chatId, html, buttons));
    }

    @Override
    public void editMessage(long chatId, long messageId, String html) {
        sent.add(new Sent(chatId, html, List.of()));
    }

    @Override
    public void answerCallback(String callbackQueryId, String text) {
    }

    @Override
    public TelegramModels.TgFile getFile(String fileId) {
        return new TelegramModels.TgFile(fileId, "files/" + fileId, (long) fileContent.length);
    }

    @Override
    public byte[] downloadFile(String filePath) {
        return fileContent;
    }

    @Override
    public TelegramModels.BotUser getMe() {
        return new TelegramModels.BotUser(1, "test_expense_bot");
    }

    @Override
    public void deleteWebhook() {
    }

    public Sent last() {
        return sent.get(sent.size() - 1);
    }
}
