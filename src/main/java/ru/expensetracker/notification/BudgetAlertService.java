package ru.expensetracker.notification;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;
import ru.expensetracker.budget.Budget;
import ru.expensetracker.budget.BudgetRepository;
import ru.expensetracker.budget.BudgetService;
import ru.expensetracker.budget.BudgetStatus;
import ru.expensetracker.category.CategoryLabels;
import ru.expensetracker.common.MoneyFormatter;
import ru.expensetracker.expense.ExpenseChangedEvent;
import ru.expensetracker.user.UserRepository;

import java.time.YearMonth;

/**
 * Следит за бюджетами: при достижении 80% и 100% лимита отправляет уведомление (один раз на каждый порог).
 */
@Service
public class BudgetAlertService {

    public static final int WARNING_PERCENT = 80;
    public static final int EXCEEDED_PERCENT = 100;

    private final BudgetService budgetService;
    private final BudgetRepository budgets;
    private final NotificationService notifications;
    private final CategoryLabels labels;
    private final MoneyFormatter money;
    private final UserRepository users;

    public BudgetAlertService(BudgetService budgetService, BudgetRepository budgets, NotificationService notifications,
                              CategoryLabels labels, MoneyFormatter money, UserRepository users) {
        this.budgetService = budgetService;
        this.budgets = budgets;
        this.notifications = notifications;
        this.labels = labels;
        this.money = money;
        this.users = users;
    }

    @TransactionalEventListener(fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onExpenseChanged(ExpenseChangedEvent event) {
        check(event.userId(), YearMonth.from(event.date()));
    }

    @Transactional
    public void check(Long userId, YearMonth month) {
        String currency = users.findById(userId).map(u -> u.getCurrency()).orElse("KGS");
        for (BudgetStatus status : budgetService.status(userId, month)) {
            Budget budget = budgets.findById(status.budget().getId()).orElseThrow();
            int percent = status.percent();
            int level = percent >= EXCEEDED_PERCENT ? EXCEEDED_PERCENT : percent >= WARNING_PERCENT ? WARNING_PERCENT : 0;
            if (level > budget.getAlertLevel()) {
                String category = labels.label(budget.getCategory(), NotificationService.OUTBOUND_LOCALE);
                String spent = money.format(status.spent(), currency, NotificationService.OUTBOUND_LOCALE);
                String limit = money.format(budget.getLimitAmount(), currency, NotificationService.OUTBOUND_LOCALE);
                if (level == EXCEEDED_PERCENT) {
                    String over = money.format(status.remaining().negate(), currency, NotificationService.OUTBOUND_LOCALE);
                    notifications.notifyAsync(userId, NotificationType.BUDGET_EXCEEDED, "/budgets?month=" + month,
                            "notification.budgetExceeded", category, spent, limit, over);
                } else {
                    notifications.notifyAsync(userId, NotificationType.BUDGET_WARNING, "/budgets?month=" + month,
                            "notification.budgetWarning", category, String.valueOf(percent), spent, limit);
                }
            }
            if (level != budget.getAlertLevel()) {
                // если траты уменьшились (расход удалён), порог снова «взводится»
                budget.setAlertLevel(level);
            }
        }
    }
}
