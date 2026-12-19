package ru.expensetracker.budget;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.expensetracker.category.CategoryService;
import ru.expensetracker.security.CurrentUser;

import java.math.BigDecimal;
import java.time.YearMonth;

@Controller
@RequestMapping("/budgets")
public class BudgetWebController {

    private final BudgetService budgetService;
    private final CategoryService categoryService;
    private final CurrentUser currentUser;

    public BudgetWebController(BudgetService budgetService, CategoryService categoryService, CurrentUser currentUser) {
        this.budgetService = budgetService;
        this.categoryService = categoryService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public String list(@RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month, Model model) {
        YearMonth m = month != null ? month : YearMonth.now();
        Long uid = currentUser.id();
        var statuses = budgetService.status(uid, m);
        model.addAttribute("month", m);
        model.addAttribute("statuses", statuses);
        model.addAttribute("totalLimit", statuses.stream().map(s -> s.budget().getLimitAmount()).reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("totalSpent", statuses.stream().map(BudgetStatus::spent).reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("categories", categoryService.available(uid));
        return "budgets/list";
    }

    @PostMapping
    public String save(@RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth month, @RequestParam Long categoryId,
                       @RequestParam BigDecimal limitAmount, RedirectAttributes redirect) {
        try {
            budgetService.save(currentUser.id(), categoryId, month, limitAmount);
            redirect.addFlashAttribute("success", "budget.saved");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("errorText", e.getMessage());
        }
        return "redirect:/budgets?month=" + month;
    }

    @PostMapping("/copy")
    public String copy(@RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth month, RedirectAttributes redirect) {
        int n = budgetService.copyFromPreviousMonth(currentUser.id(), month);
        redirect.addFlashAttribute("success", "budget.copied");
        redirect.addFlashAttribute("successArg", n);
        return "redirect:/budgets?month=" + month;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, @RequestParam String month, RedirectAttributes redirect) {
        budgetService.delete(currentUser.id(), id);
        redirect.addFlashAttribute("success", "budget.deleted");
        return "redirect:/budgets?month=" + month;
    }
}
