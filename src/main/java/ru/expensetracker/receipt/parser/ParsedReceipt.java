package ru.expensetracker.receipt.parser;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Результат разбора текста чека. Любое поле может быть null, если его не удалось найти. */
public record ParsedReceipt(String merchant, LocalDate date, BigDecimal total, List<ParsedItem> items) {

    public record ParsedItem(String name, BigDecimal quantity, BigDecimal price, BigDecimal total) {
    }
}
