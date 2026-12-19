package ru.expensetracker.receipt;

/** Распознавание чека завершено (успешно или нет). */
public record ReceiptProcessedEvent(Long receiptId, Long userId, String source) {
}
