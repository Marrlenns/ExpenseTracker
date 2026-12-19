package ru.expensetracker.receipt;

public enum ReceiptStatus {
    /** Файл загружен, ждёт обработки. */
    UPLOADED,
    /** Идёт распознавание. */
    PROCESSING,
    /** Распознан, ждёт проверки пользователем. */
    RECOGNIZED,
    /** Пользователь подтвердил, расходы созданы. */
    CONFIRMED,
    /** Не удалось распознать — данные можно ввести вручную. */
    FAILED
}
