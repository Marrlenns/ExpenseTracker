package ru.expensetracker.receipt.qr;

import com.google.zxing.*;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import org.springframework.stereotype.Component;

import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Чтение QR-кода чека (ZXing) и разбор фискальной строки.
 * Поддерживаются:
 * <ul>
 *   <li>формат ФНС России: {@code t=20240115T1430&s=1234.50&fn=...&i=...&fp=...&n=1};</li>
 *   <li>ссылки ГНС КР и других ОФД вида {@code https://...?date=20240115T143000&sum=...&...}.</li>
 * </ul>
 */
@Component
public class QrReceiptDecoder {

    private static final List<String> SUM_KEYS = List.of("s", "sum", "total", "amount");
    private static final List<String> DATE_KEYS = List.of("t", "date", "datetime");

    public Optional<String> decodeImage(BufferedImage image) {
        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        hints.put(DecodeHintType.POSSIBLE_FORMATS, List.of(BarcodeFormat.QR_CODE));
        hints.put(DecodeHintType.CHARACTER_SET, "UTF-8");
        for (BufferedImage candidate : candidates(image)) {
            try {
                LuminanceSource source = new BufferedImageLuminanceSource(candidate);
                Result result = new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(source)), hints);
                return Optional.of(result.getText());
            } catch (NotFoundException e) {
                // пробуем следующий вариант масштаба
            }
        }
        return Optional.empty();
    }

    /** Исходное изображение и уменьшенные копии: большие фото с телефона ZXing читает хуже. */
    private static List<BufferedImage> candidates(BufferedImage image) {
        List<BufferedImage> list = new ArrayList<>();
        list.add(image);
        int w = image.getWidth();
        for (int target : new int[]{1600, 1000}) {
            if (w > target * 1.2) {
                double k = (double) target / w;
                int h = (int) (image.getHeight() * k);
                BufferedImage scaled = new BufferedImage(target, h, BufferedImage.TYPE_BYTE_GRAY);
                var g = scaled.createGraphics();
                g.drawImage(image, 0, 0, target, h, null);
                g.dispose();
                list.add(scaled);
            }
        }
        return list;
    }

    public Optional<QrReceiptData> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String query = raw.contains("?") ? raw.substring(raw.indexOf('?') + 1) : raw;
        Map<String, String> params = new LinkedHashMap<>();
        for (String pair : query.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                String key = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8).trim().toLowerCase(Locale.ROOT);
                String value = URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8).trim();
                params.put(key, value);
            }
        }
        if (params.isEmpty()) {
            return Optional.empty();
        }
        BigDecimal sum = null;
        boolean minorUnits = false;
        for (String key : SUM_KEYS) {
            String v = params.get(key);
            if (v != null && v.matches("\\d+([.,]\\d{1,2})?")) {
                sum = new BigDecimal(v.replace(',', '.'));
                minorUnits = !key.equals("s") && v.matches("\\d+") && v.length() > 2;
                break;
            }
        }
        LocalDate date = null;
        for (String key : DATE_KEYS) {
            date = parseDate(params.get(key));
            if (date != null) {
                break;
            }
        }
        if (sum == null && date == null) {
            return Optional.empty();
        }
        return Optional.of(new QrReceiptData(raw, sum, date, minorUnits, params));
    }

    static LocalDate parseDate(String v) {
        if (v == null) {
            return null;
        }
        try {
            if (v.matches("\\d{8}.*")) {
                return LocalDate.parse(v.substring(0, 8), DateTimeFormatter.BASIC_ISO_DATE);
            }
            if (v.matches("\\d{4}-\\d{2}-\\d{2}.*")) {
                return LocalDate.parse(v.substring(0, 10));
            }
            if (v.matches("\\d{2}\\.\\d{2}\\.\\d{4}.*")) {
                return LocalDate.parse(v.substring(0, 10), DateTimeFormatter.ofPattern("dd.MM.yyyy"));
            }
        } catch (RuntimeException e) {
            return null;
        }
        return null;
    }
}
