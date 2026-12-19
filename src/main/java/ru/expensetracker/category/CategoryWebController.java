package ru.expensetracker.category;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.expensetracker.categorization.CategoryRuleService;
import ru.expensetracker.categorization.MatchType;
import ru.expensetracker.security.CurrentUser;

@Controller
@RequestMapping("/categories")
public class CategoryWebController {

    private final CategoryService categoryService;
    private final CategoryRuleService ruleService;
    private final CurrentUser currentUser;

    public CategoryWebController(CategoryService categoryService, CategoryRuleService ruleService,
                                 CurrentUser currentUser) {
        this.categoryService = categoryService;
        this.ruleService = ruleService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public String list(Model model) {
        Long uid = currentUser.id();
        model.addAttribute("categories", categoryService.available(uid));
        model.addAttribute("userRules", ruleService.userRules(uid));
        model.addAttribute("systemRules", ruleService.systemRules());
        model.addAttribute("matchTypes", MatchType.values());
        return "categories/list";
    }

    @PostMapping
    public String create(@RequestParam String name, @RequestParam(required = false) String icon,
                         @RequestParam(required = false) String color, RedirectAttributes redirect) {
        try {
            categoryService.create(currentUser.id(), name, icon, color);
            redirect.addFlashAttribute("success", "category.saved");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", "validation.required");
        }
        return "redirect:/categories";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @RequestParam String name, @RequestParam(required = false) String icon,
                         @RequestParam(required = false) String color, RedirectAttributes redirect) {
        categoryService.update(currentUser.id(), id, name, icon, color);
        redirect.addFlashAttribute("success", "category.saved");
        return "redirect:/categories";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        categoryService.delete(currentUser.id(), id);
        redirect.addFlashAttribute("success", "category.deleted");
        return "redirect:/categories";
    }
}
