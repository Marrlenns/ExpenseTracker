package ru.expensetracker.expense;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.expensetracker.category.CategoryLabels;
import ru.expensetracker.security.CurrentUser;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/expenses")
@Tag(name = "Расходы")
public class ExpenseApiController {

    private final ExpenseService expenseService;
    private final CategoryLabels labels;
    private final CurrentUser currentUser;

    public ExpenseApiController(ExpenseService expenseService, CategoryLabels labels, CurrentUser currentUser) {
        this.expenseService = expenseService;
        this.labels = labels;
        this.currentUser = currentUser;
    }

    public record ExpenseDto(Long id, BigDecimal amount, String currency, LocalDate date, Long categoryId,
                             String categoryName, String merchant, String description, ExpenseSource source,
                             Long receiptId, Double categoryConfidence) {
    }

    private ExpenseDto toDto(Expense e) {
        return new ExpenseDto(e.getId(), e.getAmount(), e.getCurrency(), e.getExpenseDate(), e.getCategory().getId(),
                labels.label(e.getCategory()), e.getMerchant(), e.getDescription(), e.getSource(), e.getReceiptId(),
                e.getCategoryConfidence());
    }

    @Operation(summary = "Список расходов с фильтрами и пагинацией")
    @GetMapping
    public Page<ExpenseDto> list(@ParameterObject ExpenseFilter filter,
                                 @RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "20") int size) {
        return expenseService.list(currentUser.id(), filter,
                        PageRequest.of(page, Math.min(size, 200), Sort.by("expenseDate").descending()))
                .map(this::toDto);
    }

    @GetMapping("/{id}")
    public ExpenseDto get(@PathVariable Long id) {
        return toDto(expenseService.get(currentUser.id(), id));
    }

    @Operation(summary = "Создать расход (без categoryId категория определится автоматически)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseDto create(@Valid @RequestBody ExpenseForm form) {
        return toDto(expenseService.create(currentUser.id(), form));
    }

    @PutMapping("/{id}")
    public ExpenseDto update(@PathVariable Long id, @Valid @RequestBody ExpenseForm form) {
        return toDto(expenseService.update(currentUser.id(), id, form));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        expenseService.delete(currentUser.id(), id);
    }
}
