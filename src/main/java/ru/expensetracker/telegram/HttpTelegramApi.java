package ru.expensetracker.telegram;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Реализация Telegram Bot API через HTTPS (RestClient).
 */
public class HttpTelegramApi implements TelegramApi {

    private static final String API = "https://api.telegram.org";

    private final RestClient client;
    private final String token;

    public HttpTelegramApi(String token) {
        this.token = token;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(60)); // больше, чем таймаут длинного опроса
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    private String method(String name) {
        return API + "/bot" + token + "/" + name;
    }

    private <T> T call(String name, Map<String, Object> body, ParameterizedTypeReference<TelegramModels.Response<T>> type) {
        TelegramModels.Response<T> response = client.post()
                .uri(method(name))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(type);
        if (response == null || !response.ok()) {
            throw new IllegalStateException("Telegram API " + name + ": " + (response == null ? "нет ответа" : response.description()));
        }
        return response.result();
    }

    @Override
    public List<TelegramModels.Update> getUpdates(long offset, int timeoutSeconds) {
        return call("getUpdates", Map.of("offset", offset, "timeout", timeoutSeconds,
                        "allowed_updates", List.of("message", "callback_query")),
                new ParameterizedTypeReference<>() {
                });
    }

    @Override
    public void sendMessage(long chatId, String html, List<List<TelegramModels.Button>> buttons) {
        Map<String, Object> body = new HashMap<>();
        body.put("chat_id", chatId);
        body.put("text", html);
        body.put("parse_mode", "HTML");
        body.put("disable_web_page_preview", true);
        if (buttons != null && !buttons.isEmpty()) {
            body.put("reply_markup", keyboard(buttons));
        }
        call("sendMessage", body, new ParameterizedTypeReference<TelegramModels.Response<Object>>() {
        });
    }

    @Override
    public void editMessage(long chatId, long messageId, String html) {
        call("editMessageText", Map.of("chat_id", chatId, "message_id", messageId, "text", html, "parse_mode", "HTML"),
                new ParameterizedTypeReference<TelegramModels.Response<Object>>() {
                });
    }

    @Override
    public void answerCallback(String callbackQueryId, String text) {
        Map<String, Object> body = new HashMap<>();
        body.put("callback_query_id", callbackQueryId);
        if (text != null) {
            body.put("text", text);
        }
        call("answerCallbackQuery", body, new ParameterizedTypeReference<TelegramModels.Response<Object>>() {
        });
    }

    @Override
    public TelegramModels.TgFile getFile(String fileId) {
        return call("getFile", Map.of("file_id", fileId), new ParameterizedTypeReference<>() {
        });
    }

    @Override
    public byte[] downloadFile(String filePath) {
        return client.get().uri(API + "/file/bot" + token + "/" + filePath).retrieve().body(byte[].class);
    }

    @Override
    public TelegramModels.BotUser getMe() {
        return call("getMe", Map.of(), new ParameterizedTypeReference<>() {
        });
    }

    @Override
    public void deleteWebhook() {
        call("deleteWebhook", Map.of(), new ParameterizedTypeReference<TelegramModels.Response<Object>>() {
        });
    }

    private static Map<String, Object> keyboard(List<List<TelegramModels.Button>> rows) {
        List<List<Map<String, String>>> result = new ArrayList<>();
        for (List<TelegramModels.Button> row : rows) {
            List<Map<String, String>> r = new ArrayList<>();
            for (TelegramModels.Button b : row) {
                r.add(Map.of("text", b.text(), "callback_data", b.callbackData()));
            }
            result.add(r);
        }
        return Map.of("inline_keyboard", result);
    }
}
