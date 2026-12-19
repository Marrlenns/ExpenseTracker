package ru.expensetracker.categorization;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.expensetracker.security.CurrentUser;

@Controller
@RequestMapping("/rules")
public class RuleWebController {

    private final CategoryRuleService ruleService;
    private final CurrentUser currentUser;

    public RuleWebController(CategoryRuleService ruleService, CurrentUser currentUser) {
        this.ruleService = ruleService;
        this.currentUser = currentUser;
    }

    @PostMapping
    public String create(@RequestParam String pattern, @RequestParam MatchType matchType,
                         @RequestParam Long categoryId, @RequestParam(defaultValue = "0") int priority,
                         RedirectAttributes redirect) {
        try {
            ruleService.create(currentUser.id(), pattern, matchType, categoryId, priority);
            redirect.addFlashAttribute("success", "rule.saved");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("errorText", e.getMessage());
        }
        return "redirect:/categories#rules";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        ruleService.delete(currentUser.id(), id);
        redirect.addFlashAttribute("success", "rule.deleted");
        return "redirect:/categories#rules";
    }
}
