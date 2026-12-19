package ru.expensetracker.budget;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Состояние бюджета: сколько потрачено из лимита. */
public record BudgetStatus(Budget budget, BigDecimal spent) {

    public BigDecimal remaining() {
        return budget.getLimitAmount().subtract(spent);
    }

    public int percent() {
        if (budget.getLimitAmount().signum() == 0) {
            return 100;
        }
        return spent.multiply(BigDecimal.valueOf(100))
                .divide(budget.getLimitAmount(), 0, RoundingMode.HALF_UP).intValue();
    }

    public boolean exceeded() {
        return spent.compareTo(budget.getLimitAmount()) > 0;
    }

    /** Цвет полосы прогресса Bootstrap. */
    public String level() {
        int p = percent();
        return p >= 100 ? "danger" : p >= 80 ? "warning" : "success";
    }
}
