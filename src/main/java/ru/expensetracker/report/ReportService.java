package ru.expensetracker.report;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.expensetracker.category.Category;
import ru.expensetracker.expense.Expense;
import ru.expensetracker.expense.ExpenseRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Аналитика расходов за период. Для личного учёта объёмы небольшие, поэтому агрегируем в памяти —
 * так один и тот же код работает и на H2, и на PostgreSQL.
 */
@Service
public class ReportService {

    private final ExpenseRepository expenses;

    public ReportService(ExpenseRepository expenses) {
        this.expenses = expenses;
    }

    public record CategoryTotal(Category category, BigDecimal amount, int percent, long count) {
    }

    public record MonthTotal(YearMonth month, BigDecimal amount) {
    }

    public record MerchantTotal(String merchant, BigDecimal amount, long count) {
    }

    public record Summary(LocalDate from, LocalDate to, BigDecimal total, long count, BigDecimal averagePerDay,
                          List<CategoryTotal> byCategory, List<MerchantTotal> topMerchants) {
    }

    @Transactional(readOnly = true)
    public List<Expense> expenses(Long userId, LocalDate from, LocalDate to) {
        return expenses.findByUserIdAndExpenseDateBetweenOrderByExpenseDateDesc(userId, from, to);
    }

    @Transactional(readOnly = true)
    public Summary summary(Long userId, LocalDate from, LocalDate to) {
        List<Expense> list = expenses(userId, from, to);
        BigDecimal total = sum(list);
        long days = Math.max(1, ChronoUnit.DAYS.between(from, to) + 1);
        BigDecimal avg = total.divide(BigDecimal.valueOf(days), 2, RoundingMode.HALF_UP);
        return new Summary(from, to, total, list.size(), avg, byCategory(list, total), topMerchants(list, 10));
    }

    /** Суммы по месяцам за последние n месяцев (включая текущий). */
    @Transactional(readOnly = true)
    public List<MonthTotal> byMonth(Long userId, YearMonth last, int n) {
        YearMonth first = last.minusMonths(n - 1L);
        Map<YearMonth, BigDecimal> totals = expenses(userId, first.atDay(1), last.atEndOfMonth()).stream()
                .collect(Collectors.groupingBy(e -> YearMonth.from(e.getExpenseDate()),
                        Collectors.reducing(BigDecimal.ZERO, Expense::getAmount, BigDecimal::add)));
        List<MonthTotal> result = new ArrayList<>();
        for (YearMonth m = first; !m.isAfter(last); m = m.plusMonths(1)) {
            result.add(new MonthTotal(m, totals.getOrDefault(m, BigDecimal.ZERO)));
        }
        return result;
    }

    static List<CategoryTotal> byCategory(List<Expense> list, BigDecimal total) {
        Map<Category, List<Expense>> grouped = list.stream()
                .collect(Collectors.groupingBy(Expense::getCategory, LinkedHashMap::new, Collectors.toList()));
        return grouped.entrySet().stream()
                .map(e -> {
                    BigDecimal amount = sum(e.getValue());
                    int percent = total.signum() == 0 ? 0 : amount.multiply(BigDecimal.valueOf(100))
                            .divide(total, 0, RoundingMode.HALF_UP).intValue();
                    return new CategoryTotal(e.getKey(), amount, percent, e.getValue().size());
                })
                .sorted(Comparator.comparing(CategoryTotal::amount).reversed())
                .toList();
    }

    static List<MerchantTotal> topMerchants(List<Expense> list, int limit) {
        return list.stream()
                .filter(e -> e.getMerchant() != null && !e.getMerchant().isBlank())
                .collect(Collectors.groupingBy(e -> e.getMerchant().trim()))
                .entrySet().stream()
                .map(e -> new MerchantTotal(e.getKey(), sum(e.getValue()), e.getValue().size()))
                .sorted(Comparator.comparing(MerchantTotal::amount).reversed())
                .limit(limit)
                .toList();
    }

    private static BigDecimal sum(List<Expense> list) {
        return list.stream().map(Expense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
