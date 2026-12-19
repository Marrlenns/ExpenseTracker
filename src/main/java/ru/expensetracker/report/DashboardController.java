package ru.expensetracker.report;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import ru.expensetracker.budget.BudgetService;
import ru.expensetracker.category.CategoryLabels;
import ru.expensetracker.expense.ExpenseRepository;
import ru.expensetracker.security.CurrentUser;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

@Controller
public class DashboardController {

    private final ReportService reportService;
    private final BudgetService budgetService;
    private final ExpenseRepository expenses;
    private final CategoryLabels labels;
    private final CurrentUser currentUser;

    public DashboardController(ReportService reportService, BudgetService budgetService, ExpenseRepository expenses,
                               CategoryLabels labels, CurrentUser currentUser) {
        this.reportService = reportService;
        this.budgetService = budgetService;
        this.expenses = expenses;
        this.labels = labels;
        this.currentUser = currentUser;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        Long uid = currentUser.id();
        YearMonth month = YearMonth.now();
        ReportService.Summary current = reportService.summary(uid, month.atDay(1), LocalDate.now());
        ReportService.Summary previous = reportService.summary(uid, month.minusMonths(1).atDay(1),
                month.minusMonths(1).atEndOfMonth());
        List<ReportService.MonthTotal> months = reportService.byMonth(uid, month, 6);

        model.addAttribute("month", month);
        model.addAttribute("summary", current);
        model.addAttribute("previousTotal", previous.total());
        model.addAttribute("budgets", budgetService.status(uid, month));
        model.addAttribute("recent", expenses.findTop10ByUserIdOrderByExpenseDateDescIdDesc(uid));
        model.addAttribute("categoryChart", ChartData.categories(current.byCategory(), labels));
        model.addAttribute("monthChart", ChartData.months(months));
        return "dashboard";
    }

    /** Данные для Chart.js (передаются в шаблон как JSON через th:inline="javascript"). */
    static final class ChartData {
        private ChartData() {
        }

        static Map<String, Object> categories(List<ReportService.CategoryTotal> totals, CategoryLabels labels) {
            return Map.of(
                    "labels", totals.stream().map(t -> labels.label(t.category())).toList(),
                    "values", totals.stream().map(ReportService.CategoryTotal::amount).toList(),
                    "colors", totals.stream().map(t -> t.category().getColor()).toList());
        }

        static Map<String, Object> months(List<ReportService.MonthTotal> totals) {
            return Map.of(
                    "labels", totals.stream().map(t -> t.month().toString()).toList(),
                    "values", totals.stream().map(ReportService.MonthTotal::amount).toList());
        }
    }
}
