package ru.expensetracker.telegram;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Получает сообщения бота методом длинного опроса (getUpdates) в отдельном потоке.
 * Не требует внешнего адреса и HTTPS — работает и на локальном компьютере.
 */
@Component
public class TelegramPoller implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(TelegramPoller.class);
    private static final int POLL_TIMEOUT_SECONDS = 30;

    private final TelegramApi api;
    private final TelegramBotService bot;
    private final TelegramBotInfo info;
    private volatile boolean running;
    private Thread thread;

    public TelegramPoller(TelegramApi api, TelegramBotService bot, TelegramBotInfo info) {
        this.api = api;
        this.bot = bot;
        this.info = info;
    }

    @Override
    public void start() {
        if (!info.isEnabled()) {
            log.info("Telegram-бот выключен (app.telegram.enabled=false или не задан токен)");
            return;
        }
        running = true;
        thread = new Thread(this::loop, "telegram-poller");
        thread.setDaemon(true);
        thread.start();
    }

    private void loop() {
        long offset = 0;
        boolean initialized = false;
        while (running) {
            try {
                if (!initialized) {
                    info.setUsername(api.getMe().username());
                    api.deleteWebhook();
                    initialized = true;
                    info.setLastError(null);
                    log.info("Telegram-бот @{} запущен", info.getUsername());
                }
                List<TelegramModels.Update> updates = api.getUpdates(offset, POLL_TIMEOUT_SECONDS);
                for (TelegramModels.Update u : updates) {
                    offset = u.updateId() + 1;
                    bot.handle(u);
                }
            } catch (Exception e) {
                if (!running) {
                    break;
                }
                info.setLastError(e.getMessage());
                log.warn("Ошибка связи с Telegram: {}. Повтор через 10 секунд", e.getMessage());
                sleep(10_000);
            }
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void stop() {
        running = false;
        if (thread != null) {
            thread.interrupt();
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }
}
