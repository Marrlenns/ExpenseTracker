package ru.expensetracker.categorization;

/** Как правило сравнивается с текстом. */
public enum MatchType {
    /** Слово или часть слова в названии товара/описании/магазине. */
    KEYWORD,
    /** Только в названии магазина. */
    MERCHANT,
    /** Регулярное выражение по всему тексту. */
    REGEX
}
