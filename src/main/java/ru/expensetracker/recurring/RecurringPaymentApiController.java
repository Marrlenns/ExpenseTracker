package ru.expensetracker.recurring;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.expensetracker.category.CategoryLabels;
import ru.expensetracker.security.CurrentUser;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/recurring")
@Tag(name = "Регулярные платежи")
public class RecurringPaymentApiController {

    private final RecurringPaymentService service;
    private final CategoryLabels labels;
    private final CurrentUser currentUser;

    public RecurringPaymentApiController(RecurringPaymentService service, CategoryLabels labels, CurrentUser currentUser) {
        this.service = service;
        this.labels = labels;
        this.currentUser = currentUser;
    }

    public record RecurringDto(Long id, String name, BigDecimal amount, Long categoryId, String categoryName,
                               String merchant, Frequency frequency, LocalDate startDate, LocalDate endDate,
                               LocalDate nextDate, boolean active) {
    }

    private RecurringDto toDto(RecurringPayment p) {
        return new RecurringDto(p.getId(), p.getName(), p.getAmount(), p.getCategory().getId(),
                labels.label(p.getCategory()), p.getMerchant(), p.getFrequency(), p.getStartDate(), p.getEndDate(),
                p.getNextDate(), p.isActive());
    }

    @GetMapping
    public List<RecurringDto> list() {
        return service.list(currentUser.id()).stream().map(this::toDto).toList();
    }

    @Operation(summary = "Создать регулярный платёж (frequency: WEEKLY, MONTHLY, YEARLY)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RecurringDto create(@Valid @RequestBody RecurringPaymentForm form) {
        RecurringPayment p = service.create(currentUser.id(), form);
        service.processDue(LocalDate.now());
        return toDto(service.get(currentUser.id(), p.getId()));
    }

    @PutMapping("/{id}")
    public RecurringDto update(@PathVariable Long id, @Valid @RequestBody RecurringPaymentForm form) {
        service.update(currentUser.id(), id, form);
        service.processDue(LocalDate.now());
        return toDto(service.get(currentUser.id(), id));
    }

    @PostMapping("/{id}/pause")
    public RecurringDto pause(@PathVariable Long id) {
        return toDto(service.setActive(currentUser.id(), id, false));
    }

    @PostMapping("/{id}/resume")
    public RecurringDto resume(@PathVariable Long id) {
        return toDto(service.setActive(currentUser.id(), id, true));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(currentUser.id(), id);
    }
}
