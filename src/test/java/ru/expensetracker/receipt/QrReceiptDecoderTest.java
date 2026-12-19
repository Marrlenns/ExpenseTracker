package ru.expensetracker.receipt;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;
import org.junit.jupiter.api.Test;
import ru.expensetracker.receipt.parser.ParsedReceipt;
import ru.expensetracker.receipt.qr.QrReceiptData;
import ru.expensetracker.receipt.qr.QrReceiptDecoder;

import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class QrReceiptDecoderTest {

    private final QrReceiptDecoder decoder = new QrReceiptDecoder();

    @Test
    void parsesRussianFiscalString() {
        QrReceiptData d = decoder.parse("t=20250315T1432&s=299.00&fn=9960440300000000&i=12345&fp=1234567890&n=1").orElseThrow();
        assertThat(d.sum()).isEqualByComparingTo("299.00");
        assertThat(d.date()).isEqualTo(LocalDate.of(2025, 3, 15));
        assertThat(d.sumMayBeInMinorUnits()).isFalse();
    }

    @Test
    void parsesUrlWithQueryParameters() {
        QrReceiptData d = decoder.parse("https://tax.example.kg/ticket?date=20250315T143200&sum=29900&fm=123").orElseThrow();
        assertThat(d.date()).isEqualTo(LocalDate.of(2025, 3, 15));
        assertThat(d.sum()).isEqualByComparingTo("29900");
        assertThat(d.sumMayBeInMinorUnits()).isTrue();
    }

    @Test
    void reconcilesMinorUnitsWithOcrTotal() {
        QrReceiptData qr = decoder.parse("https://x/?date=20250315&sum=29900").orElseThrow();
        ParsedReceipt parsed = new ParsedReceipt(null, null, new BigDecimal("299.00"), List.of());
        assertThat(ReceiptProcessor.reconcileTotal(qr, parsed)).isEqualByComparingTo("299.00");
    }

    @Test
    void decodesQrFromImage() throws Exception {
        String content = "t=20250315T1432&s=150.50&fn=1&i=2&fp=3&n=1";
        BufferedImage img = MatrixToImageWriter.toBufferedImage(
                new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 300, 300));
        assertThat(decoder.decodeImage(img)).contains(content);
    }
}
