package ru.expensetracker.expense;

import java.time.LocalDate;

/**
 * Расходы пользователя изменились в указанную дату (создание, изменение, удаление).
 * Используется для проверки бюджетов и отправки уведомлений.
 */
public record ExpenseChangedEvent(Long userId, LocalDate date) {
}
