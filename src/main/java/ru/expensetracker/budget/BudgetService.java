package ru.expensetracker.budget;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.expensetracker.category.CategoryService;
import ru.expensetracker.common.NotFoundException;
import ru.expensetracker.expense.Expense;
import ru.expensetracker.expense.ExpenseChangedEvent;
import ru.expensetracker.expense.ExpenseRepository;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class BudgetService {

    private final BudgetRepository budgets;
    private final ExpenseRepository expenses;
    private final CategoryService categoryService;
    private final ApplicationEventPublisher events;

    public BudgetService(BudgetRepository budgets, ExpenseRepository expenses, CategoryService categoryService,
                         ApplicationEventPublisher events) {
        this.budgets = budgets;
        this.expenses = expenses;
        this.categoryService = categoryService;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<BudgetStatus> status(Long userId, YearMonth month) {
        Map<Long, BigDecimal> spentByCategory = expenses
                .findByUserIdAndExpenseDateBetweenOrderByExpenseDateDesc(userId, month.atDay(1), month.atEndOfMonth())
                .stream()
                .collect(Collectors.groupingBy(e -> e.getCategory().getId(),
                        Collectors.reducing(BigDecimal.ZERO, Expense::getAmount, BigDecimal::add)));
        return budgets.findByUserIdAndPeriodMonthOrderById(userId, month.toString()).stream()
                .map(b -> new BudgetStatus(b, spentByCategory.getOrDefault(b.getCategory().getId(), BigDecimal.ZERO)))
                .toList();
    }

    /** Создать или обновить лимит категории на месяц. */
    @Transactional
    public Budget save(Long userId, Long categoryId, YearMonth month, BigDecimal limit) {
        if (limit == null || limit.signum() <= 0) {
            throw new IllegalArgumentException("Лимит должен быть больше нуля");
        }
        Budget b = budgets.findByUserIdAndCategoryIdAndPeriodMonth(userId, categoryId, month.toString())
                .orElseGet(Budget::new);
        b.setUserId(userId);
        b.setCategory(categoryService.getAvailable(userId, categoryId));
        b.setPeriodMonth(month.toString());
        b.setLimitAmount(limit);
        Budget saved = budgets.save(b);
        // лимит изменился — заново проверить пороги уведомлений за этот месяц
        events.publishEvent(new ExpenseChangedEvent(userId, month.atDay(1)));
        return saved;
    }

    @Transactional
    public void delete(Long userId, Long id) {
        budgets.delete(budgets.findByIdAndUserId(id, userId).orElseThrow(() -> new NotFoundException("Бюджет не найден")));
    }

    /** Скопировать лимиты предыдущего месяца (если в этом месяце их ещё нет). */
    @Transactional
    public int copyFromPreviousMonth(Long userId, YearMonth month) {
        int copied = 0;
        for (Budget prev : budgets.findByUserIdAndPeriodMonthOrderById(userId, month.minusMonths(1).toString())) {
            if (budgets.findByUserIdAndCategoryIdAndPeriodMonth(userId, prev.getCategory().getId(), month.toString()).isEmpty()) {
                save(userId, prev.getCategory().getId(), month, prev.getLimitAmount());
                copied++;
            }
        }
        return copied;
    }
}
