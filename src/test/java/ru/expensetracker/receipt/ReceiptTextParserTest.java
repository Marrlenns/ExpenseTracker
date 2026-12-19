package ru.expensetracker.receipt;

import org.junit.jupiter.api.Test;
import ru.expensetracker.receipt.parser.ParsedReceipt;
import ru.expensetracker.receipt.parser.ReceiptTextParser;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ReceiptTextParserTest {

    private final ReceiptTextParser parser = new ReceiptTextParser();

    @Test
    void parsesTypicalReceiptWithQuantityLines() {
        String text = """
                ОсОО "Береке Маркет"
                г. Бишкек, ул. Киевская 100
                КАССОВЫЙ ЧЕК / ПРИХОД
                Дата: 15.03.2025 14:32
                Молоко 3,2% 1л
                2 x 89.50 = 179.00
                Хлеб белый 1 x 45.00 =45.00
                Картофель 1.250 * 60.00 = 75.00
                ИТОГ =299.00
                НСП 1% 2.99
                Наличными 500.00
                Сдача 201.00
                """;
        ParsedReceipt r = parser.parse(text);

        assertThat(r.merchant()).isEqualTo("ОсОО Береке Маркет");
        assertThat(r.date()).isEqualTo(LocalDate.of(2025, 3, 15));
        assertThat(r.total()).isEqualByComparingTo("299.00");
        assertThat(r.items()).hasSize(3);
        assertThat(r.items().get(0).name()).isEqualTo("Молоко 3,2% 1л");
        assertThat(r.items().get(0).total()).isEqualByComparingTo("179.00");
        assertThat(r.items().get(1).name()).isEqualTo("Хлеб белый");
        assertThat(r.items().get(2).name()).isEqualTo("Картофель");
        assertThat(r.items().get(2).quantity()).isEqualByComparingTo(new BigDecimal("1.250"));
    }

    @Test
    void parsesSimpleNameAmountLines() {
        String text = """
                Кафе Навват
                01.12.2025
                Лагман ........ 350.00
                Чай черный 80,00
                Самса 1 200.00
                ИТОГО К ОПЛАТЕ: 1 630.00
                """;
        ParsedReceipt r = parser.parse(text);

        assertThat(r.merchant()).isEqualTo("Кафе Навват");
        assertThat(r.total()).isEqualByComparingTo("1630.00");
        assertThat(r.items()).extracting(ParsedReceipt.ParsedItem::name)
                .containsExactly("Лагман", "Чай черный", "Самса");
        assertThat(r.items().get(2).total()).isEqualByComparingTo("1200.00");
    }

    /** Реальный вывод Tesseract (rus+eng) для тестового чека: «0с00», кириллическая «х», пустые строки. */
    @Test
    void parsesRealTesseractOutput() {
        String text = """
                0с00 "Береке Маркет"

                г. Бишкек, ул. Киевская 100
                КАССОВЫЙ ЧЕК

                Дата: 15.03.2025 14:32

                Молоко 3,2% 1л

                2 x 89.50 = 179.00

                Хлеб белый 1 x 45.00 = 45.00
                Аспирин таблетки

                1х 120.00 = 120.00

                ИТОГ =344.00
                НСП 1% 3.44
                Наличными 500.00
                """;
        ParsedReceipt r = parser.parse(text);

        assertThat(r.merchant()).isEqualTo("ОсОО Береке Маркет");
        assertThat(r.total()).isEqualByComparingTo("344.00");
        assertThat(r.items()).extracting(ParsedReceipt.ParsedItem::name)
                .containsExactly("Молоко 3,2% 1л", "Хлеб белый", "Аспирин таблетки");
    }

    @Test
    void emptyTextGivesEmptyResult() {
        ParsedReceipt r = parser.parse("   ");
        assertThat(r.total()).isNull();
        assertThat(r.items()).isEmpty();
    }
}
