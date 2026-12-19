package ru.expensetracker.telegram;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ru.expensetracker.budget.BudgetService;
import ru.expensetracker.budget.BudgetStatus;
import ru.expensetracker.category.CategoryLabels;
import ru.expensetracker.common.MoneyFormatter;
import ru.expensetracker.config.AppProperties;
import ru.expensetracker.expense.Expense;
import ru.expensetracker.expense.ExpenseForm;
import ru.expensetracker.expense.ExpenseService;
import ru.expensetracker.expense.ExpenseSource;
import ru.expensetracker.notification.NotificationService;
import ru.expensetracker.receipt.Receipt;
import ru.expensetracker.receipt.ReceiptReviewForm;
import ru.expensetracker.receipt.ReceiptService;
import ru.expensetracker.receipt.ReceiptStatus;
import ru.expensetracker.report.ReportService;
import ru.expensetracker.telegram.TelegramModels.*;
import ru.expensetracker.user.User;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Логика Telegram-бота: привязка аккаунта, приём чеков (фото и файлы), быстрый ввод расходов, команды.
 */
@Service
public class TelegramBotService {

    private static final Logger log = LoggerFactory.getLogger(TelegramBotService.class);
    private static final Locale RU = NotificationService.OUTBOUND_LOCALE;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    /** Telegram отдаёт ботам файлы не больше 20 МБ. */
    static final long MAX_FILE_SIZE = 20L * 1024 * 1024;

    /** «350 такси», «такси 350», «1 200,50 продукты в Береке» */
    private static final Pattern AMOUNT_FIRST = Pattern.compile("^\\s*(\\d[\\d ]*(?:[.,]\\d{1,2})?)\\s+(\\D.*)$");
    private static final Pattern AMOUNT_LAST = Pattern.compile("^\\s*(\\D.*?)\\s+(\\d[\\d ]*(?:[.,]\\d{1,2})?)\\s*$");

    private final TelegramApi api;
    private final TelegramLinkService linkService;
    private final ReceiptService receiptService;
    private final ExpenseService expenseService;
    private final ReportService reportService;
    private final BudgetService budgetService;
    private final CategoryLabels labels;
    private final MoneyFormatter money;
    private final AppProperties properties;

    public TelegramBotService(TelegramApi api, TelegramLinkService linkService, ReceiptService receiptService,
                              ExpenseService expenseService, ReportService reportService, BudgetService budgetService,
                              CategoryLabels labels, MoneyFormatter money, AppProperties properties) {
        this.api = api;
        this.linkService = linkService;
        this.receiptService = receiptService;
        this.expenseService = expenseService;
        this.reportService = reportService;
        this.budgetService = budgetService;
        this.labels = labels;
        this.money = money;
        this.properties = properties;
    }

    public void handle(Update update) {
        try {
            if (update.callbackQuery() != null) {
                handleCallback(update.callbackQuery());
            } else if (update.message() != null) {
                handleMessage(update.message());
            }
        } catch (RuntimeException e) {
            log.error("Ошибка обработки сообщения Telegram", e);
            Long chatId = chatOf(update);
            if (chatId != null) {
                safeSend(chatId, "⚠️ Что-то пошло не так: " + escape(e.getMessage()));
            }
        }
    }

    // ---------- Сообщения ----------

    void handleMessage(Message message) {
        long chatId = message.chat().id();
        String text = message.text() != null ? message.text().trim() : "";

        if (text.startsWith("/start")) {
            String code = text.length() > 6 ? text.substring(6).trim() : "";
            if (!code.isEmpty()) {
                Optional<User> linked = linkService.link(code, chatId);
                if (linked.isPresent()) {
                    api.sendMessage(chatId, "✅ Готово! Telegram привязан к аккаунту <b>" + escape(linked.get().getEmail())
                            + "</b>.\n\n" + helpText(), List.of());
                } else {
                    api.sendMessage(chatId, "❌ Код неверный или устарел. Получите новый в приложении: "
                            + "Профиль → Telegram.", List.of());
                }
                return;
            }
        }

        Optional<User> userOpt = linkService.findByChat(chatId);
        if (userOpt.isEmpty()) {
            api.sendMessage(chatId, "👋 Это бот трекера расходов.\n\nЧтобы начать, привяжите аккаунт: откройте приложение → "
                    + "<b>Профиль → Telegram → Подключить</b> и перейдите по ссылке.", List.of());
            return;
        }
        User user = userOpt.get();

        if (message.photo() != null && !message.photo().isEmpty()) {
            PhotoSize best = message.photo().stream()
                    .max(Comparator.comparingInt(p -> p.width() * p.height())).orElseThrow();
            receiveFile(user, chatId, best.fileId(), "telegram_photo_" + message.messageId() + ".jpg", "image/jpeg", best.fileSize());
            return;
        }
        if (message.document() != null) {
            Document doc = message.document();
            String type = ReceiptService.normalizeType(doc.mimeType(), doc.fileName());
            if (type == null) {
                api.sendMessage(chatId, "❌ Формат файла не поддерживается"
                        + (doc.fileName() != null ? " (" + escape(doc.fileName()) + ")" : "")
                        + ".\nПришлите чек как <b>JPG, PNG, BMP, GIF, TIFF или PDF</b>. Фото с iPhone (HEIC) отправьте как обычное фото.",
                        List.of());
                return;
            }
            String name = doc.fileName() != null ? doc.fileName() : "telegram_file_" + message.messageId();
            receiveFile(user, chatId, doc.fileId(), name, type, doc.fileSize());
            return;
        }

        switch (text.split("\\s+")[0].split("@")[0]) {
            case "/start", "/help" -> api.sendMessage(chatId, helpText(), List.of());
            case "/stats" -> api.sendMessage(chatId, stats(user), List.of());
            case "/budgets" -> api.sendMessage(chatId, budgets(user), List.of());
            case "/unlink" -> {
                linkService.unlink(user.getId());
                api.sendMessage(chatId, "Telegram отвязан от аккаунта. Чтобы подключить снова — Профиль → Telegram.", List.of());
            }
            default -> {
                if (!quickExpense(user, chatId, text)) {
                    api.sendMessage(chatId, "Не понял 🤔 Пришлите фото или файл чека, либо расход в виде "
                            + "<code>350 такси</code>.\n/help — все команды", List.of());
                }
            }
        }
    }

    private void receiveFile(User user, long chatId, String fileId, String filename, String contentType, Long size) {
        if (size != null && size > MAX_FILE_SIZE) {
            api.sendMessage(chatId, "❌ Файл больше 20 МБ — Telegram не позволяет ботам скачивать такие файлы. "
                    + "Загрузите его через сайт.", List.of());
            return;
        }
        TgFile file = api.getFile(fileId);
        byte[] bytes = api.downloadFile(file.filePath());
        try {
            Receipt r = receiptService.upload(user.getId(), filename, contentType, new ByteArrayInputStream(bytes), "TELEGRAM");
            api.sendMessage(chatId, "🧾 Чек получен, распознаю… (№" + r.getId() + ")", List.of());
        } catch (IllegalArgumentException e) {
            api.sendMessage(chatId, "❌ " + escape(e.getMessage()), List.of());
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Не удалось сохранить файл", e);
        }
    }

    /** Быстрый ввод: «350 такси» или «такси 350». */
    boolean quickExpense(User user, long chatId, String text) {
        Matcher m = AMOUNT_FIRST.matcher(text);
        String amount;
        String description;
        if (m.matches()) {
            amount = m.group(1);
            description = m.group(2);
        } else {
            m = AMOUNT_LAST.matcher(text);
            if (!m.matches()) {
                return false;
            }
            description = m.group(1);
            amount = m.group(2);
        }
        BigDecimal value = new BigDecimal(amount.replace(" ", "").replace(',', '.'));
        if (value.signum() <= 0) {
            return false;
        }
        ExpenseForm form = new ExpenseForm();
        form.setAmount(value);
        form.setExpenseDate(LocalDate.now());
        form.setDescription(description.trim());
        Expense e = expenseService.create(user.getId(), form, ExpenseSource.TELEGRAM);
        api.sendMessage(chatId, "✅ Записано: <b>" + money.format(e.getAmount(), e.getCurrency(), RU) + "</b> — "
                        + escape(labels.label(e.getCategory(), RU)) + " (" + escape(description.trim()) + ")",
                List.of(List.of(new Button("↩️ Отменить", "ed:" + e.getId()))));
        return true;
    }

    // ---------- Кнопки ----------

    void handleCallback(CallbackQuery cb) {
        long chatId = cb.message().chat().id();
        long messageId = cb.message().messageId();
        Optional<User> userOpt = linkService.findByChat(chatId);
        if (userOpt.isEmpty() || cb.data() == null) {
            api.answerCallback(cb.id(), "Аккаунт не привязан");
            return;
        }
        Long userId = userOpt.get().getId();
        String[] parts = cb.data().split(":");
        try {
            switch (parts[0]) {
                case "rc" -> { // подтвердить чек: rc:<id>:S|P
                    Receipt r = receiptService.get(userId, Long.parseLong(parts[1]));
                    if (!r.isEditable()) {
                        api.answerCallback(cb.id(), "Чек уже обработан");
                        return;
                    }
                    ReceiptReviewForm form = ReceiptReviewForm.of(r);
                    form.setMode(parts.length > 2 && parts[2].equals("P") ? ReceiptReviewForm.Mode.SPLIT : ReceiptReviewForm.Mode.SINGLE);
                    List<Expense> created = receiptService.confirm(userId, r.getId(), form);
                    StringBuilder sb = new StringBuilder("✅ Чек №" + r.getId() + " записан:\n");
                    for (Expense e : created) {
                        sb.append("• ").append(escape(labels.label(e.getCategory(), RU))).append(" — ")
                                .append(money.format(e.getAmount(), e.getCurrency(), RU)).append('\n');
                    }
                    api.editMessage(chatId, messageId, sb.toString());
                    api.answerCallback(cb.id(), "Записано");
                }
                case "ru" -> { // отменить автоматическую запись чека и удалить его
                    Long receiptId = Long.parseLong(parts[1]);
                    receiptService.unconfirm(userId, receiptId);
                    receiptService.delete(userId, receiptId);
                    api.editMessage(chatId, messageId, "↩️ Чек №" + receiptId + " отменён, расходы удалены");
                    api.answerCallback(cb.id(), null);
                }
                case "rd" -> { // удалить чек
                    receiptService.delete(userId, Long.parseLong(parts[1]));
                    api.editMessage(chatId, messageId, "🗑 Чек удалён");
                    api.answerCallback(cb.id(), null);
                }
                case "ed" -> { // отменить быстрый расход
                    expenseService.delete(userId, Long.parseLong(parts[1]));
                    api.editMessage(chatId, messageId, "↩️ Расход отменён");
                    api.answerCallback(cb.id(), null);
                }
                default -> api.answerCallback(cb.id(), "Неизвестная команда");
            }
        } catch (IllegalArgumentException | ru.expensetracker.common.NotFoundException e) {
            api.answerCallback(cb.id(), e.getMessage());
        }
    }

    // ---------- Результат распознавания ----------

    /** Сообщение с результатом распознавания и кнопками подтверждения. */
    public void sendReceiptResult(User user, Receipt r) {
        long chatId = user.getTelegramChatId();
        String currency = user.getCurrency();
        String link = appUrl("/receipts/" + r.getId());
        if (r.getStatus() == ReceiptStatus.FAILED || (r.getTotalAmount() == null && r.getItems().isEmpty())) {
            api.sendMessage(chatId, "😕 Чек №" + r.getId() + " не удалось распознать."
                            + (link != null ? "\nВведите данные вручную: " + link : "\nВведите данные вручную в приложении (раздел «Чеки»)."),
                    List.of(List.of(new Button("🗑 Удалить", "rd:" + r.getId()))));
            return;
        }
        if (r.getStatus() == ReceiptStatus.CONFIRMED) {
            sendAutoConfirmed(user, r, link);
            return;
        }
        StringBuilder sb = new StringBuilder("🧾 <b>Чек №" + r.getId() + " распознан</b>\n");
        if (r.getMerchant() != null) sb.append("Магазин: ").append(escape(r.getMerchant())).append('\n');
        if (r.getPurchaseDate() != null) sb.append("Дата: ").append(r.getPurchaseDate().format(DATE)).append('\n');
        if (r.getTotalAmount() != null) sb.append("Итого: <b>").append(money.format(r.getTotalAmount(), currency, RU)).append("</b>\n");
        if (r.getCategory() != null) sb.append("Категория: ").append(escape(labels.label(r.getCategory(), RU))).append('\n');
        if (!r.getItems().isEmpty()) {
            sb.append("\nПозиции:\n");
            r.getItems().stream().limit(15).forEach(i -> sb.append("• ").append(escape(i.getName())).append(" — ")
                    .append(money.format(i.getTotal(), currency, RU))
                    .append(i.getCategory() != null ? " (" + escape(labels.label(i.getCategory(), RU)) + ")" : "")
                    .append('\n'));
            if (r.getItems().size() > 15) sb.append("… и ещё ").append(r.getItems().size() - 15).append('\n');
        }
        if (link != null) sb.append("\nИсправить: ").append(link);

        List<List<Button>> buttons = new ArrayList<>();
        buttons.add(List.of(new Button("✅ Записать одной суммой", "rc:" + r.getId() + ":S")));
        long categories = r.getItems().stream().filter(i -> i.getCategory() != null).map(i -> i.getCategory().getId()).distinct().count();
        if (categories > 1) {
            buttons.add(List.of(new Button("🗂 Разбить по категориям", "rc:" + r.getId() + ":P")));
        }
        buttons.add(List.of(new Button("🗑 Удалить", "rd:" + r.getId())));
        api.sendMessage(chatId, sb.toString(), buttons);
    }

    /** Чек уже добавлен в расходы автоматически — сообщаем итог и даём отменить. */
    private void sendAutoConfirmed(User user, Receipt r, String link) {
        String currency = user.getCurrency();
        StringBuilder sb = new StringBuilder("✅ <b>Чек №" + r.getId() + " добавлен в расходы</b>\n");
        if (r.getMerchant() != null) sb.append("Магазин: ").append(escape(r.getMerchant())).append('\n');
        if (r.getPurchaseDate() != null) sb.append("Дата: ").append(r.getPurchaseDate().format(DATE)).append('\n');
        sb.append('\n');
        for (Expense e : receiptService.expensesOf(user.getId(), r.getId())) {
            sb.append("• ").append(escape(labels.label(e.getCategory(), RU))).append(" — ")
                    .append(money.format(e.getAmount(), currency, RU)).append('\n');
        }
        sb.append(link != null ? "\nИсправить: " + link : "\nИсправить можно в приложении: «Чеки» → «Изменить».");
        api.sendMessage(user.getTelegramChatId(), sb.toString(),
                List.of(List.of(new Button("↩️ Отменить", "ru:" + r.getId()))));
    }

    // ---------- Тексты ----------

    static String helpText() {
        return """
                <b>Что умеет бот</b>
                📷 Пришлите <b>фото чека</b> или <b>файл</b> (JPG, PNG, PDF и др.) — я распознаю его и сразу добавлю в расходы (отменить можно кнопкой). Если сумму не удалось найти, попрошу подтвердить.
                Для лучшего качества отправляйте чек <i>файлом</i> (без сжатия).
                ✍️ Напишите расход текстом: <code>350 такси</code> или <code>обед 450</code> — категория подберётся сама.

                /stats — траты за месяц
                /budgets — бюджеты месяца
                /unlink — отвязать Telegram
                /help — эта справка""";
    }

    String stats(User user) {
        YearMonth month = YearMonth.now();
        ReportService.Summary s = reportService.summary(user.getId(), month.atDay(1), LocalDate.now());
        StringBuilder sb = new StringBuilder("📊 <b>Траты за " + month.format(DateTimeFormatter.ofPattern("LLLL yyyy", RU)) + "</b>\n");
        sb.append("Всего: <b>").append(money.format(s.total(), user.getCurrency(), RU)).append("</b> (")
                .append(s.count()).append(" операций)\n");
        sb.append("В среднем в день: ").append(money.format(s.averagePerDay(), user.getCurrency(), RU)).append("\n\n");
        s.byCategory().stream().limit(8).forEach(c -> sb.append("• ").append(escape(labels.label(c.category(), RU)))
                .append(" — ").append(money.format(c.amount(), user.getCurrency(), RU))
                .append(" (").append(c.percent()).append("%)\n"));
        return sb.toString();
    }

    String budgets(User user) {
        List<BudgetStatus> list = budgetService.status(user.getId(), YearMonth.now());
        if (list.isEmpty()) {
            return "Бюджеты на этот месяц не заданы. Их можно добавить в приложении → «Бюджеты».";
        }
        StringBuilder sb = new StringBuilder("💰 <b>Бюджеты месяца</b>\n");
        for (BudgetStatus b : list) {
            String icon = b.exceeded() ? "🔴" : b.percent() >= 80 ? "🟡" : "🟢";
            sb.append(icon).append(' ').append(escape(labels.label(b.budget().getCategory(), RU))).append(": ")
                    .append(money.format(b.spent(), user.getCurrency(), RU)).append(" из ")
                    .append(money.format(b.budget().getLimitAmount(), user.getCurrency(), RU))
                    .append(" (").append(b.percent()).append("%)\n");
        }
        return sb.toString();
    }

    private String appUrl(String path) {
        String base = properties.baseUrl();
        return base == null || base.isBlank() ? null : base.replaceAll("/+$", "") + path;
    }

    static String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static Long chatOf(Update u) {
        if (u.message() != null) return u.message().chat().id();
        if (u.callbackQuery() != null && u.callbackQuery().message() != null) return u.callbackQuery().message().chat().id();
        return null;
    }

    private void safeSend(long chatId, String html) {
        try {
            api.sendMessage(chatId, html, List.of());
        } catch (RuntimeException ignored) {
            // нечего делать, если Telegram недоступен
        }
    }
}
