package ru.expensetracker.expense;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Данные для создания/изменения расхода (и из веб-формы, и из API).
 * Если categoryId не указан — категория определяется автоматически.
 */
public class ExpenseForm {

    @NotNull
    @DecimalMin(value = "0.01")
    private BigDecimal amount;

    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate expenseDate = LocalDate.now();

    private Long categoryId;

    @Size(max = 255)
    private String merchant;

    @Size(max = 500)
    private String description;

    public static ExpenseForm of(Expense e) {
        ExpenseForm f = new ExpenseForm();
        f.amount = e.getAmount();
        f.expenseDate = e.getExpenseDate();
        f.categoryId = e.getCategory().getId();
        f.merchant = e.getMerchant();
        f.description = e.getDescription();
        return f;
    }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public LocalDate getExpenseDate() { return expenseDate; }
    public void setExpenseDate(LocalDate expenseDate) { this.expenseDate = expenseDate; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public String getMerchant() { return merchant; }
    public void setMerchant(String merchant) { this.merchant = merchant; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
