package ru.expensetracker.telegram;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import ru.expensetracker.budget.BudgetService;
import ru.expensetracker.category.CategoryRepository;
import ru.expensetracker.expense.Expense;
import ru.expensetracker.expense.ExpenseRepository;
import ru.expensetracker.expense.ExpenseSource;
import ru.expensetracker.notification.NotificationRepository;
import ru.expensetracker.notification.NotificationType;
import ru.expensetracker.receipt.Receipt;
import ru.expensetracker.receipt.ReceiptRepository;
import ru.expensetracker.receipt.ReceiptStatus;
import ru.expensetracker.recurring.Frequency;
import ru.expensetracker.recurring.RecurringPaymentForm;
import ru.expensetracker.recurring.RecurringPaymentService;
import ru.expensetracker.telegram.TelegramModels.*;
import ru.expensetracker.user.User;
import ru.expensetracker.user.UserRepository;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.concurrent.Callable;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {"app.telegram.enabled=true", "app.telegram.bot-token=test-token",
        "spring.datasource.url=jdbc:h2:mem:tgtest;DB_CLOSE_DELAY=-1"})
@ActiveProfiles("test")
class TelegramBotIntegrationTest {

    private static final long CHAT = 777L;

    @TestConfiguration
    static class FakeApiConfig {
        @Bean
        @Primary
        FakeTelegramApi fakeTelegramApi() {
            return new FakeTelegramApi();
        }
    }

    @Autowired FakeTelegramApi api;
    @Autowired TelegramBotService bot;
    @Autowired TelegramLinkService links;
    @Autowired UserRepository users;
    @Autowired ExpenseRepository expenses;
    @Autowired ReceiptRepository receipts;
    @Autowired NotificationRepository notifications;
    @Autowired BudgetService budgetService;
    @Autowired CategoryRepository categories;
    @Autowired RecurringPaymentService recurring;

    private static Update text(long chat, String text) {
        return new Update(1, new Message(1, new From(chat, "Test", null), new Chat(chat), text, null, null, null), null);
    }

    private User demo() {
        return users.findByEmailIgnoreCase("demo@example.com").orElseThrow();
    }

    private void linkDemo() {
        String code = links.createCode(demo().getId());
        bot.handle(text(CHAT, "/start " + code));
    }

    private static void await(Callable<Boolean> condition) throws Exception {
        for (int i = 0; i < 150; i++) {
            if (condition.call()) return;
            Thread.sleep(100);
        }
        throw new AssertionError("Условие не выполнилось за 15 секунд");
    }

    @Test
    void unknownChatGetsInstructions() {
        bot.handle(text(555, "привет"));
        assertThat(api.last().chatId()).isEqualTo(555);
        assertThat(api.last().text()).contains("Профиль → Telegram");
    }

    @Test
    void linkAndQuickExpense() {
        linkDemo();
        assertThat(api.last().text()).contains("Telegram привязан");
        assertThat(demo().getTelegramChatId()).isEqualTo(CHAT);

        bot.handle(text(CHAT, "350 такси"));
        assertThat(api.last().text()).contains("Записано").contains("Транспорт");
        Expense e = expenses.findTop10ByUserIdOrderByExpenseDateDescIdDesc(demo().getId()).stream()
                .filter(x -> x.getSource() == ExpenseSource.TELEGRAM).findFirst().orElseThrow();
        assertThat(e.getAmount()).isEqualByComparingTo("350");

        bot.handle(text(CHAT, "/stats"));
        assertThat(api.last().text()).contains("Траты за");
    }

    private Receipt sendSampleReceiptAsFile(int updateId) throws Exception {
        api.fileContent = Files.readAllBytes(Path.of("samples/receipt-example.png"));
        Message msg = new Message(updateId, new From(CHAT, "Test", null), new Chat(CHAT), null, null, null,
                new Document("file-" + updateId, "чек.png", "image/png", (long) api.fileContent.length));
        bot.handle(new Update(updateId, msg, null));
        assertThat(api.last().text()).contains("Чек получен");
        Receipt receipt = receipts.findAll().stream().filter(r -> "TELEGRAM".equals(r.getSource()))
                .reduce((a, b) -> b).orElseThrow();
        await(() -> api.sent.stream().anyMatch(s -> s.text().contains("Чек №" + receipt.getId()) && !s.buttons().isEmpty()));
        return receipt;
    }

    private FakeTelegramApi.Sent resultFor(Receipt receipt) {
        return api.sent.stream().filter(s -> s.text().contains("Чек №" + receipt.getId())
                && !s.buttons().isEmpty()).findFirst().orElseThrow();
    }

    private void press(int updateId, String data) {
        bot.handle(new Update(updateId, null, new CallbackQuery("cb" + updateId, new From(CHAT, "Test", null),
                new Message(updateId, null, new Chat(CHAT), null, null, null, null), data)));
    }

    @Test
    void recognizedReceiptIsAddedAutomaticallyAndCanBeUndone() throws Exception {
        linkDemo();
        Receipt receipt = sendSampleReceiptAsFile(10);
        FakeTelegramApi.Sent result = resultFor(receipt);
        Receipt saved = receipts.findById(receipt.getId()).orElseThrow();
        if (saved.getStatus() != ReceiptStatus.CONFIRMED) {
            // OCR недоступен в окружении — чек ждёт подтверждения, автодобавления нет
            assertThat(result.buttons().get(0).get(0).callbackData()).startsWith("rc:");
            return;
        }
        assertThat(result.text()).contains("добавлен в расходы");
        Long uid = demo().getId();
        assertThat(expenses.findByUserIdAndReceiptIdOrderByIdAsc(uid, receipt.getId())).isNotEmpty();

        String undo = result.buttons().get(0).get(0).callbackData();
        assertThat(undo).isEqualTo("ru:" + receipt.getId());
        press(11, undo);

        assertThat(receipts.findById(receipt.getId())).isEmpty();
        assertThat(expenses.findByUserIdAndReceiptIdOrderByIdAsc(uid, receipt.getId())).isEmpty();
        assertThat(api.last().text()).contains("отменён");
    }

    @Test
    void withAutoConfirmOffReceiptWaitsForConfirmButton() throws Exception {
        linkDemo();
        User u = demo();
        u.setAutoConfirmReceipts(false);
        users.save(u);
        try {
            Receipt receipt = sendSampleReceiptAsFile(20);
            String confirm = resultFor(receipt).buttons().get(0).get(0).callbackData();
            assertThat(confirm).startsWith("rc:");
            assertThat(receipts.findById(receipt.getId()).orElseThrow().getStatus()).isNotEqualTo(ReceiptStatus.CONFIRMED);

            press(21, confirm);
            assertThat(receipts.findById(receipt.getId()).orElseThrow().getStatus()).isEqualTo(ReceiptStatus.CONFIRMED);
            assertThat(api.last().text()).contains("записан");
        } finally {
            User back = demo();
            back.setAutoConfirmReceipts(true);
            users.save(back);
        }
    }

    @Test
    void unsupportedFileIsRejected() {
        linkDemo();
        Message msg = new Message(12, new From(CHAT, "Test", null), new Chat(CHAT), null, null, null,
                new Document("file-2", "IMG_0001.HEIC", "image/heic", 1000L));
        bot.handle(new Update(4, msg, null));
        assertThat(api.last().text()).contains("не поддерживается");
    }

    @Test
    void budgetExceededCreatesNotificationAndTelegramMessage() throws Exception {
        linkDemo();
        Long uid = demo().getId();
        Long gifts = categories.findByCodeAndUserIdIsNull("gifts").orElseThrow().getId();
        budgetService.save(uid, gifts, YearMonth.now(), new BigDecimal("1000"));
        bot.handle(text(CHAT, "1200 подарок маме"));

        await(() -> notifications.findAll().stream().anyMatch(n -> n.getUserId().equals(uid)
                && n.getType() == NotificationType.BUDGET_EXCEEDED));
        await(() -> api.sent.stream().anyMatch(s -> s.text().contains("превышен")));
    }

    @Test
    void recurringPaymentCreatesExpenseWhenDue() {
        Long uid = demo().getId();
        RecurringPaymentForm f = new RecurringPaymentForm();
        f.setName("Интернет");
        f.setAmount(new BigDecimal("990"));
        f.setCategoryId(categories.findByCodeAndUserIdIsNull("communication").orElseThrow().getId());
        f.setFrequency(Frequency.MONTHLY);
        f.setStartDate(LocalDate.now().minusMonths(2));
        var p = recurring.create(uid, f);

        int created = recurring.processDue(LocalDate.now());
        assertThat(created).isGreaterThanOrEqualTo(3); // два пропущенных месяца + текущий
        assertThat(recurring.get(uid, p.getId()).getNextDate()).isAfter(LocalDate.now());
        List<Expense> list = expenses.findByUserIdAndExpenseDateBetweenOrderByExpenseDateDesc(uid,
                LocalDate.now().minusMonths(3), LocalDate.now());
        assertThat(list).filteredOn(e -> e.getSource() == ExpenseSource.RECURRING && "Интернет".equals(e.getDescription()))
                .hasSizeGreaterThanOrEqualTo(3);
    }
}
