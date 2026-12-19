package ru.expensetracker.expense;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Фильтры списка расходов. Пустые поля не учитываются.
 */
public record ExpenseFilter(
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        Long categoryId,
        String q,
        BigDecimal minAmount,
        BigDecimal maxAmount
) {
    public static ExpenseFilter empty() {
        return new ExpenseFilter(null, null, null, null, null, null);
    }

    public Specification<Expense> toSpecification(Long userId) {
        Specification<Expense> spec = (root, query, cb) -> cb.equal(root.get("userId"), userId);
        if (from != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("expenseDate"), from));
        }
        if (to != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("expenseDate"), to));
        }
        if (categoryId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId));
        }
        if (minAmount != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("amount"), minAmount));
        }
        if (maxAmount != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("amount"), maxAmount));
        }
        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(cb.coalesce(root.get("merchant"), "")), like),
                    cb.like(cb.lower(cb.coalesce(root.get("description"), "")), like)));
        }
        return spec;
    }
}
