package ru.expensetracker.expense;

/** Откуда появился расход: вручную, из чека, регулярный платёж или через Telegram. */
public enum ExpenseSource {
    MANUAL, RECEIPT, RECURRING, TELEGRAM
}
