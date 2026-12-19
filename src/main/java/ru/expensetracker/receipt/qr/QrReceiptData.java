package ru.expensetracker.receipt.qr;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * Данные из QR-кода фискального чека.
 *
 * @param sumMayBeInMinorUnits сумма записана целым числом без разделителя — возможно, в тыйынах/копейках;
 *                             окончательно решается сверкой с итогом из OCR
 */
public record QrReceiptData(String raw, BigDecimal sum, LocalDate date, boolean sumMayBeInMinorUnits,
                            Map<String, String> params) {
}
