package ru.expensetracker.expense;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.expensetracker.category.CategoryService;
import ru.expensetracker.security.CurrentUser;

import java.math.BigDecimal;
import java.util.Objects;

@Controller
@RequestMapping("/expenses")
public class ExpenseWebController {

    private static final int PAGE_SIZE = 20;

    private final ExpenseService expenseService;
    private final CategoryService categoryService;
    private final CurrentUser currentUser;

    public ExpenseWebController(ExpenseService expenseService, CategoryService categoryService,
                                CurrentUser currentUser) {
        this.expenseService = expenseService;
        this.categoryService = categoryService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public String list(@ModelAttribute("filter") ExpenseFilter filter,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        Long uid = currentUser.id();
        Page<Expense> result = expenseService.list(uid, filter,
                PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by("expenseDate").descending().and(Sort.by("id").descending())));
        BigDecimal pageTotal = result.getContent().stream().map(Expense::getAmount)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        model.addAttribute("page", result);
        model.addAttribute("pageTotal", pageTotal);
        model.addAttribute("categories", categoryService.available(uid));
        return "expenses/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new ExpenseForm());
        model.addAttribute("categories", categoryService.available(currentUser.id()));
        return "expenses/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") ExpenseForm form, BindingResult result, Model model,
                         RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("categories", categoryService.available(currentUser.id()));
            return "expenses/form";
        }
        expenseService.create(currentUser.id(), form);
        redirect.addFlashAttribute("success", "expense.saved");
        return "redirect:/expenses";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Long uid = currentUser.id();
        model.addAttribute("expenseId", id);
        model.addAttribute("form", ExpenseForm.of(expenseService.get(uid, id)));
        model.addAttribute("categories", categoryService.available(uid));
        return "expenses/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") ExpenseForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("expenseId", id);
            model.addAttribute("categories", categoryService.available(currentUser.id()));
            return "expenses/form";
        }
        expenseService.update(currentUser.id(), id, form);
        redirect.addFlashAttribute("success", "expense.saved");
        return "redirect:/expenses";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        expenseService.delete(currentUser.id(), id);
        redirect.addFlashAttribute("success", "expense.deleted");
        return "redirect:/expenses";
    }
}
