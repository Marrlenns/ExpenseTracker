package ru.expensetracker.demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.expensetracker.budget.BudgetService;
import ru.expensetracker.category.Category;
import ru.expensetracker.category.CategoryRepository;
import ru.expensetracker.config.AppProperties;
import ru.expensetracker.expense.Expense;
import ru.expensetracker.expense.ExpenseRepository;
import ru.expensetracker.expense.ExpenseSource;
import ru.expensetracker.user.User;
import ru.expensetracker.user.UserRepository;
import ru.expensetracker.user.UserService;
import ru.expensetracker.recurring.Frequency;
import ru.expensetracker.recurring.RecurringPaymentForm;
import ru.expensetracker.recurring.RecurringPaymentService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Random;

/**
 * Демо-пользователь с расходами за 3 месяца, чтобы сразу увидеть графики.
 * Вход: demo@example.com / demo123. Отключается настройкой app.demo-data=false.
 */
@Component
public class DemoDataInitializer implements ApplicationRunner {

    public static final String DEMO_EMAIL = "demo@example.com";
    public static final String DEMO_PASSWORD = "demo123";

    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);

    /** код категории, магазин, описание, мин. сумма, макс. сумма */
    private static final Object[][] SAMPLES = {
            {"groceries", "Супермаркет «Береке»", "Молоко, хлеб, яйца", 250, 1800},
            {"groceries", "Рынок «Дордой»", "Овощи и фрукты", 300, 1500},
            {"groceries", "Магазин «Ак-Кеме»", "Продукты на неделю", 1200, 4500},
            {"cafe", "Кафе «Навват»", "Обед", 450, 1200},
            {"cafe", "Кофейня «Sierra»", "Кофе", 180, 400},
            {"transport", "Такси", "Поездка по городу", 150, 450},
            {"transport", "Автобус", "Проезд", 20, 40},
            {"fuel", "АЗС", "Бензин АИ-92", 1500, 3500},
            {"health", "Аптека «Неман»", "Лекарства", 300, 2500},
            {"communication", "Мобильная связь", "Пополнение баланса", 300, 600},
            {"utilities", "Коммунальные услуги", "Электроэнергия и вода", 1500, 3000},
            {"entertainment", "Кинотеатр", "Билеты в кино", 400, 900},
            {"clothing", "ТЦ «Бишкек Парк»", "Одежда", 1500, 6000},
            {"home", "Хозяйственный магазин", "Бытовая химия", 300, 1200},
    };

    private final AppProperties properties;
    private final UserRepository users;
    private final UserService userService;
    private final CategoryRepository categories;
    private final ExpenseRepository expenses;
    private final BudgetService budgetService;
    private final RecurringPaymentService recurringService;

    public DemoDataInitializer(AppProperties properties, UserRepository users, UserService userService,
                               CategoryRepository categories, ExpenseRepository expenses, BudgetService budgetService,
                               RecurringPaymentService recurringService) {
        this.recurringService = recurringService;
        this.properties = properties;
        this.users = users;
        this.userService = userService;
        this.categories = categories;
        this.expenses = expenses;
        this.budgetService = budgetService;
    }

    private void recurring(Long userId, String name, String categoryCode, String amount, Frequency frequency, LocalDate start) {
        RecurringPaymentForm f = new RecurringPaymentForm();
        f.setName(name);
        f.setAmount(new BigDecimal(amount));
        f.setCategoryId(categories.findByCodeAndUserIdIsNull(categoryCode).orElseThrow().getId());
        f.setFrequency(frequency);
        f.setStartDate(start);
        recurringService.create(userId, f);
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.demoData() || users.existsByEmailIgnoreCase(DEMO_EMAIL)) {
            return;
        }
        User demo = userService.register(DEMO_EMAIL, DEMO_PASSWORD, "Демо");
        Random random = new Random(42);
        LocalDate today = LocalDate.now();
        LocalDate start = YearMonth.now().minusMonths(2).atDay(1);
        int count = 0;
        for (LocalDate d = start; !d.isAfter(today); d = d.plusDays(1)) {
            int perDay = random.nextInt(3);
            for (int i = 0; i < perDay; i++) {
                Object[] s = SAMPLES[random.nextInt(SAMPLES.length)];
                Category c = categories.findByCodeAndUserIdIsNull((String) s[0]).orElseThrow();
                int min = (int) s[3];
                int max = (int) s[4];
                Expense e = new Expense();
                e.setUserId(demo.getId());
                e.setCategory(c);
                e.setAmount(BigDecimal.valueOf(min + random.nextInt(max - min + 1)).setScale(2, RoundingMode.HALF_UP));
                e.setCurrency("KGS");
                e.setExpenseDate(d);
                e.setMerchant((String) s[1]);
                e.setDescription((String) s[2]);
                e.setSource(ExpenseSource.MANUAL);
                expenses.save(e);
                count++;
            }
        }
        YearMonth month = YearMonth.now();
        budgetService.save(demo.getId(), categories.findByCodeAndUserIdIsNull("groceries").orElseThrow().getId(), month, new BigDecimal("15000"));
        budgetService.save(demo.getId(), categories.findByCodeAndUserIdIsNull("cafe").orElseThrow().getId(), month, new BigDecimal("5000"));
        budgetService.save(demo.getId(), categories.findByCodeAndUserIdIsNull("transport").orElseThrow().getId(), month, new BigDecimal("3000"));
        recurring(demo.getId(), "Аренда квартиры", "home", "25000", Frequency.MONTHLY, YearMonth.now().plusMonths(1).atDay(1));
        recurring(demo.getId(), "Мобильная связь", "communication", "500", Frequency.MONTHLY, today.plusDays(5));
        recurring(demo.getId(), "Спортзал", "entertainment", "2500", Frequency.MONTHLY, today.plusDays(12));
        log.info("Создан демо-пользователь {} / {} и {} расходов", DEMO_EMAIL, DEMO_PASSWORD, count);
    }
}
