package ru.expensetracker.recurring;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.expensetracker.category.CategoryService;
import ru.expensetracker.common.MoneyFormatter;
import ru.expensetracker.common.NotFoundException;
import ru.expensetracker.expense.ExpenseService;
import ru.expensetracker.notification.NotificationService;
import ru.expensetracker.notification.NotificationType;
import ru.expensetracker.user.UserRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class RecurringPaymentService {

    private static final Logger log = LoggerFactory.getLogger(RecurringPaymentService.class);
    /** Защита от бесконечного цикла, если приложение долго не запускалось. */
    private static final int MAX_CATCH_UP = 60;

    private final RecurringPaymentRepository payments;
    private final CategoryService categoryService;
    private final ExpenseService expenseService;
    private final NotificationService notifications;
    private final MoneyFormatter money;
    private final UserRepository users;

    public RecurringPaymentService(RecurringPaymentRepository payments, CategoryService categoryService,
                                   ExpenseService expenseService, NotificationService notifications,
                                   MoneyFormatter money, UserRepository users) {
        this.payments = payments;
        this.categoryService = categoryService;
        this.expenseService = expenseService;
        this.notifications = notifications;
        this.money = money;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<RecurringPayment> list(Long userId) {
        return payments.findByUserIdOrderByNextDateAsc(userId);
    }

    @Transactional(readOnly = true)
    public RecurringPayment get(Long userId, Long id) {
        return payments.findByIdAndUserId(id, userId).orElseThrow(() -> new NotFoundException("Платёж не найден"));
    }

    @Transactional
    public RecurringPayment create(Long userId, RecurringPaymentForm form) {
        RecurringPayment p = new RecurringPayment();
        p.setUserId(userId);
        apply(userId, p, form);
        return payments.save(p);
    }

    @Transactional
    public RecurringPayment update(Long userId, Long id, RecurringPaymentForm form) {
        RecurringPayment p = get(userId, id);
        apply(userId, p, form);
        return p;
    }

    @Transactional
    public RecurringPayment setActive(Long userId, Long id, boolean active) {
        RecurringPayment p = get(userId, id);
        if (active && !p.isActive()) {
            // после паузы не создаём расходы задним числом — переносим на ближайшую будущую дату
            LocalDate today = LocalDate.now();
            int guard = 0;
            while (p.getNextDate().isBefore(today) && guard++ < 1000) {
                p.setNextDate(p.dateAfter(p.getNextDate()));
            }
        }
        p.setActive(active);
        return p;
    }

    @Transactional
    public void delete(Long userId, Long id) {
        payments.delete(get(userId, id));
    }

    /** Сумма регулярных платежей в месяц (для подсказки на странице). */
    @Transactional(readOnly = true)
    public BigDecimal monthlyTotal(Long userId) {
        return list(userId).stream().filter(RecurringPayment::isActive).map(p -> switch (p.getFrequency()) {
            case WEEKLY -> p.getAmount().multiply(BigDecimal.valueOf(52)).divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
            case MONTHLY -> p.getAmount();
            case YEARLY -> p.getAmount().divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
        }).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Создать расходы по всем платежам, срок которых наступил (включая пропущенные, если приложение было выключено).
     *
     * @return сколько расходов создано
     */
    @Transactional
    public int processDue(LocalDate today) {
        int created = 0;
        for (RecurringPayment p : payments.findByActiveTrueAndNextDateLessThanEqual(today)) {
            int guard = 0;
            while (p.isActive() && !p.getNextDate().isAfter(today) && guard++ < MAX_CATCH_UP) {
                if (p.isFinished()) {
                    p.setActive(false);
                    break;
                }
                LocalDate date = p.getNextDate();
                expenseService.createRecurring(p.getUserId(), p.getCategory().getId(), p.getAmount(), date,
                        p.getMerchant(), p.getName());
                created++;
                notifyCreated(p, date);
                p.setNextDate(p.dateAfter(date));
                if (p.isFinished()) {
                    p.setActive(false);
                }
            }
        }
        if (created > 0) {
            log.info("Создано расходов по регулярным платежам: {}", created);
        }
        return created;
    }

    private void notifyCreated(RecurringPayment p, LocalDate date) {
        String currency = users.findById(p.getUserId()).map(u -> u.getCurrency()).orElse("KGS");
        notifications.notifyAsync(p.getUserId(), NotificationType.RECURRING_CREATED, "/recurring",
                "notification.recurringCreated", p.getName(),
                money.format(p.getAmount(), currency, NotificationService.OUTBOUND_LOCALE),
                date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
    }

    private void apply(Long userId, RecurringPayment p, RecurringPaymentForm form) {
        if (form.getEndDate() != null && form.getEndDate().isBefore(form.getStartDate())) {
            throw new IllegalArgumentException("Дата окончания раньше даты начала");
        }
        p.setName(form.getName().trim());
        p.setAmount(form.getAmount().setScale(2, RoundingMode.HALF_UP));
        p.setCategory(categoryService.getAvailable(userId, form.getCategoryId()));
        p.setMerchant(form.getMerchant() == null || form.getMerchant().isBlank() ? null : form.getMerchant().trim());
        p.setFrequency(form.getFrequency());
        if (p.getId() == null) {
            p.setStartDate(form.getStartDate());
        }
        p.setDayOfMonth(form.getStartDate().getDayOfMonth());
        p.setNextDate(form.getStartDate());
        p.setEndDate(form.getEndDate());
        p.setActive(true);
    }
}
