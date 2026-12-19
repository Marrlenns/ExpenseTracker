package ru.expensetracker.recurring;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.expensetracker.category.CategoryService;
import ru.expensetracker.security.CurrentUser;

import java.time.LocalDate;

@Controller
@RequestMapping("/recurring")
public class RecurringPaymentWebController {

    private final RecurringPaymentService service;
    private final CategoryService categoryService;
    private final CurrentUser currentUser;

    public RecurringPaymentWebController(RecurringPaymentService service, CategoryService categoryService,
                                         CurrentUser currentUser) {
        this.service = service;
        this.categoryService = categoryService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public String list(Model model) {
        return page(model, new RecurringPaymentForm(), null);
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        return page(model, RecurringPaymentForm.of(service.get(currentUser.id(), id)), id);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") RecurringPaymentForm form, BindingResult result, Model model,
                         RedirectAttributes redirect) {
        return save(null, form, result, model, redirect);
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") RecurringPaymentForm form,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        return save(id, form, result, model, redirect);
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Long id) {
        Long uid = currentUser.id();
        RecurringPayment p = service.get(uid, id);
        service.setActive(uid, id, !p.isActive());
        return "redirect:/recurring";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        service.delete(currentUser.id(), id);
        redirect.addFlashAttribute("success", "recurring.deleted");
        return "redirect:/recurring";
    }

    private String save(Long id, RecurringPaymentForm form, BindingResult result, Model model,
                        RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return page(model, form, id);
        }
        Long uid = currentUser.id();
        try {
            if (id == null) {
                service.create(uid, form);
            } else {
                service.update(uid, id, form);
            }
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorText", e.getMessage());
            return page(model, form, id);
        }
        // если дата начала сегодня или в прошлом — расход создаётся сразу
        int created = service.processDue(LocalDate.now());
        redirect.addFlashAttribute("success", created > 0 ? "recurring.savedAndCreated" : "recurring.saved");
        redirect.addFlashAttribute("successArg", created);
        return "redirect:/recurring";
    }

    private String page(Model model, RecurringPaymentForm form, Long editId) {
        Long uid = currentUser.id();
        model.addAttribute("payments", service.list(uid));
        model.addAttribute("monthlyTotal", service.monthlyTotal(uid));
        model.addAttribute("categories", categoryService.available(uid));
        model.addAttribute("frequencies", Frequency.values());
        model.addAttribute("form", form);
        model.addAttribute("editId", editId);
        return "recurring/list";
    }
}
