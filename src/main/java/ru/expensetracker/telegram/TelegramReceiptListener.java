package ru.expensetracker.telegram;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import ru.expensetracker.receipt.ReceiptProcessedEvent;
import ru.expensetracker.receipt.ReceiptService;
import ru.expensetracker.user.UserRepository;

/** Когда чек, присланный в Telegram, распознан — отправляет результат с кнопками в тот же чат. */
@Component
public class TelegramReceiptListener {

    private static final Logger log = LoggerFactory.getLogger(TelegramReceiptListener.class);

    private final TelegramBotService bot;
    private final TelegramBotInfo info;
    private final ReceiptService receipts;
    private final UserRepository users;
    private final TransactionTemplate tx;

    public TelegramReceiptListener(TelegramBotService bot, TelegramBotInfo info, ReceiptService receipts,
                                   UserRepository users, PlatformTransactionManager tm) {
        this.bot = bot;
        this.info = info;
        this.receipts = receipts;
        this.users = users;
        this.tx = new TransactionTemplate(tm);
        this.tx.setReadOnly(true);
    }

    @EventListener
    public void onProcessed(ReceiptProcessedEvent event) {
        if (!info.isEnabled() || !"TELEGRAM".equals(event.source())) {
            return;
        }
        try {
            tx.executeWithoutResult(s -> users.findById(event.userId())
                    .filter(u -> u.getTelegramChatId() != null)
                    .ifPresent(u -> bot.sendReceiptResult(u, receipts.get(u.getId(), event.receiptId()))));
        } catch (RuntimeException e) {
            log.warn("Не удалось отправить результат распознавания в Telegram: {}", e.getMessage());
        }
    }
}
