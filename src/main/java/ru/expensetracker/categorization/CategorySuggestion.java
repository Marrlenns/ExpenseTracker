package ru.expensetracker.categorization;

import ru.expensetracker.category.Category;

/**
 * Результат автокатегоризации.
 *
 * @param confidence уверенность 0..1
 * @param method     как определена категория: USER_RULE, ML, SYSTEM_RULE, DEFAULT
 */
public record CategorySuggestion(Category category, double confidence, String method) {
}
