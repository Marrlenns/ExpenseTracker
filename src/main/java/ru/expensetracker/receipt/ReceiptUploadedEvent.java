package ru.expensetracker.receipt;

/** Публикуется после сохранения чека — запускает фоновое распознавание. */
public record ReceiptUploadedEvent(Long receiptId) {
}
