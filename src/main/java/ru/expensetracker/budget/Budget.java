package ru.expensetracker.budget;

import jakarta.persistence.*;
import ru.expensetracker.category.Category;

import java.math.BigDecimal;
import java.time.YearMonth;

/** Месячный лимит расходов по категории. */
@Entity
@Table(name = "budget")
public class Budget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    /** Месяц в формате 2026-12. */
    @Column(name = "period_month", nullable = false, length = 7)
    private String periodMonth;

    @Column(name = "limit_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal limitAmount;

    /** Какой порог (0, 80, 100 %) уже был оповещён — чтобы не присылать одно и то же дважды. */
    @Column(name = "alert_level", nullable = false)
    private int alertLevel = 0;

    public int getAlertLevel() { return alertLevel; }
    public void setAlertLevel(int alertLevel) { this.alertLevel = alertLevel; }

    public YearMonth getMonth() {
        return YearMonth.parse(periodMonth);
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public String getPeriodMonth() { return periodMonth; }
    public void setPeriodMonth(String periodMonth) { this.periodMonth = periodMonth; }
    public BigDecimal getLimitAmount() { return limitAmount; }
    public void setLimitAmount(BigDecimal limitAmount) { this.limitAmount = limitAmount; }
}
