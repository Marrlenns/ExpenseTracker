package ru.expensetracker.budget;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.expensetracker.category.CategoryLabels;
import ru.expensetracker.security.CurrentUser;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/v1/budgets")
@Tag(name = "Бюджеты")
public class BudgetApiController {

    private final BudgetService budgetService;
    private final CategoryLabels labels;
    private final CurrentUser currentUser;

    public BudgetApiController(BudgetService budgetService, CategoryLabels labels, CurrentUser currentUser) {
        this.budgetService = budgetService;
        this.labels = labels;
        this.currentUser = currentUser;
    }

    public record BudgetRequest(@NotNull Long categoryId, @NotNull @Pattern(regexp = "\\d{4}-\\d{2}") String month,
                                @NotNull BigDecimal limitAmount) {
    }

    public record BudgetDto(Long id, Long categoryId, String categoryName, String month, BigDecimal limitAmount,
                            BigDecimal spent, BigDecimal remaining, int percent, boolean exceeded) {
        static BudgetDto of(BudgetStatus s, String categoryName) {
            Budget b = s.budget();
            return new BudgetDto(b.getId(), b.getCategory().getId(), categoryName, b.getPeriodMonth(),
                    b.getLimitAmount(), s.spent(), s.remaining(), s.percent(), s.exceeded());
        }
    }

    @GetMapping("/status")
    public List<BudgetDto> status(@RequestParam(required = false) String month) {
        YearMonth m = month != null ? YearMonth.parse(month) : YearMonth.now();
        return budgetService.status(currentUser.id(), m).stream()
                .map(s -> BudgetDto.of(s, labels.label(s.budget().getCategory()))).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BudgetDto save(@Valid @RequestBody BudgetRequest r) {
        Long uid = currentUser.id();
        YearMonth m = YearMonth.parse(r.month());
        Budget saved = budgetService.save(uid, r.categoryId(), m, r.limitAmount());
        return budgetService.status(uid, m).stream()
                .filter(s -> s.budget().getId().equals(saved.getId()))
                .findFirst()
                .map(s -> BudgetDto.of(s, labels.label(s.budget().getCategory())))
                .orElseThrow();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        budgetService.delete(currentUser.id(), id);
    }
}
