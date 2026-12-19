package ru.expensetracker.receipt.parser;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Разбор текста кассового чека (после OCR) на магазин, дату, итог и позиции.
 * Рассчитан на типичные чеки Кыргызстана и России (русский язык, суммы вида 1 234.50 / 1234,50).
 * Это эвристики: результат всегда показывается пользователю на проверку.
 */
@Component
public class ReceiptTextParser {

    /** Сумма с копейками/тыйынами: 1234.50, 1 234,50, 12.00 */
    private static final String AMOUNT = "(\\d{1,3}(?:[ \\u00A0]\\d{3})+|\\d+)[.,](\\d{2})";
    private static final Pattern AMOUNT_PATTERN = Pattern.compile(AMOUNT + "(?!\\d)");

    /** «Хлеб 2 x 45.00 = 90.00» или «2.000 * 45.00 =90.00» (название на предыдущей строке). */
    private static final Pattern QTY_LINE = Pattern.compile(
            "^(.*?)\\s*(\\d+(?:[.,]\\d{1,3})?)\\s*[xхXХ×*]\\s*" + AMOUNT + "(?:\\s*=?\\s*" + AMOUNT + ")?\\s*$");

    /** «Хлеб белый ...... 45.00» */
    private static final Pattern NAME_AMOUNT_LINE = Pattern.compile("^(.*?\\p{L}.*?)[\\s.:=*]+" + AMOUNT + "\\s*[^\\d\\s]{0,3}$");

    private static final Pattern TOTAL_KEYWORDS = Pattern.compile(
            "(итог|к\\s*оплате|всего|total|жалпы)", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private static final Pattern TAX_KEYWORDS = Pattern.compile("(ндс|нсп|налог|vat)", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS;

    /** Служебные строки чека, которые не являются товарами. */
    private static final Pattern SERVICE_WORDS = Pattern.compile(
            "(итог|всего|сумм|ндс|нсп|налог|сдача|наличн|безнал|\\bкарт(а|ой|ы|у)\\b|оплат|получено|скидк|бонус|"
                    + "кассир|смена|\\bчек\\b|ккм|ккт|\\b(инн|рнм|рн|фн|фд|фп|фм|тел)\\b|сайт|спасибо|приход|возврат|"
                    + "www|http|total|change|cash|card)", FLAGS);

    private static final Pattern MERCHANT_LEGAL = Pattern.compile(
            "\\b(осоо|ооо|оао|зао|пао|ао|ип|llc|ltd)\\b|[«\"]", FLAGS);

    private static final Pattern MERCHANT_SKIP = Pattern.compile(
            "(кассовый|\\bчек|приход|добро пожаловать|касса|кассир|дата|адрес|\\b(инн|ккм|ккт|рнм|смена|тел)\\b|"
                    + "\\bг\\.|\\bул\\.|www|http|\\d{2}[./]\\d{2}[./]\\d{2})", FLAGS);

    private static final Pattern[] DATE_PATTERNS = {
            Pattern.compile("(?<!\\d)(\\d{2})[./-](\\d{2})[./-](\\d{4})(?!\\d)"),
            Pattern.compile("(?<!\\d)(\\d{4})-(\\d{2})-(\\d{2})(?!\\d)"),
            Pattern.compile("(?<!\\d)(\\d{2})[./-](\\d{2})[./-](\\d{2})(?!\\d)")
    };

    public ParsedReceipt parse(String text) {
        if (text == null || text.isBlank()) {
            return new ParsedReceipt(null, null, null, List.of());
        }
        List<String> lines = text.lines()
                .map(l -> l.replace('\u00A0', ' ').replaceAll("[ \\t]+", " ").trim())
                .filter(l -> !l.isEmpty())
                .toList();
        return new ParsedReceipt(findMerchant(lines), findDate(lines), findTotal(lines), findItems(lines));
    }

    // ---------- Магазин ----------

    String findMerchant(List<String> lines) {
        List<String> head = lines.subList(0, Math.min(8, lines.size()));
        for (String line : head) {
            if (MERCHANT_LEGAL.matcher(line).find() && letters(line) >= 3) {
                return cleanMerchant(line);
            }
        }
        for (String line : head) {
            if (letters(line) >= 3 && !MERCHANT_SKIP.matcher(line).find() && AMOUNT_PATTERN.matcher(line).results().count() == 0) {
                return cleanMerchant(line);
            }
        }
        return null;
    }

    private static String cleanMerchant(String line) {
        String s = line.replaceAll("[«»\"“”]", "").replaceAll("\\s+", " ").trim();
        // OCR часто путает «О» и «0»: «0с00» → «ОсОО», «000» → «ООО»
        s = s.replaceFirst("^[0OО][cсCС][0OО][0OО](?=\\s)", "ОсОО").replaceFirst("^[0OО]{3}(?=\\s)", "ООО");
        return s.length() > 255 ? s.substring(0, 255) : s;
    }

    // ---------- Дата ----------

    LocalDate findDate(List<String> lines) {
        LocalDate today = LocalDate.now();
        for (String line : lines) {
            for (int i = 0; i < DATE_PATTERNS.length; i++) {
                Matcher m = DATE_PATTERNS[i].matcher(line);
                while (m.find()) {
                    LocalDate d = toDate(i, m);
                    if (d != null && d.getYear() >= 2000 && !d.isAfter(today.plusDays(1))) {
                        return d;
                    }
                }
            }
        }
        return null;
    }

    private static LocalDate toDate(int patternIndex, Matcher m) {
        try {
            return switch (patternIndex) {
                case 0 -> LocalDate.of(Integer.parseInt(m.group(3)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1)));
                case 1 -> LocalDate.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
                default -> LocalDate.parse(m.group(1) + "." + m.group(2) + "." + m.group(3),
                        DateTimeFormatter.ofPattern("dd.MM.yy", Locale.ROOT));
            };
        } catch (RuntimeException e) {
            return null;
        }
    }

    // ---------- Итог ----------

    BigDecimal findTotal(List<String> lines) {
        // Сначала «ИТОГ», затем «К ОПЛАТЕ», затем «ВСЕГО»
        for (String keyword : new String[]{"итог", "к оплате", "всего", "total", "жалпы"}) {
            for (int i = 0; i < lines.size(); i++) {
                String lower = lines.get(i).toLowerCase(Locale.ROOT);
                if (!lower.contains(keyword) || TAX_KEYWORDS.matcher(lower).find()) {
                    continue;
                }
                BigDecimal amount = lastAmount(lines.get(i));
                if (amount == null && i + 1 < lines.size()) {
                    amount = lastAmount(lines.get(i + 1));
                }
                if (amount != null && amount.signum() > 0) {
                    return amount;
                }
            }
        }
        return null;
    }

    // ---------- Позиции ----------

    List<ParsedReceipt.ParsedItem> findItems(List<String> lines) {
        List<ParsedReceipt.ParsedItem> items = new ArrayList<>();
        String pendingName = null;
        for (String line : lines) {
            if (TOTAL_KEYWORDS.matcher(line).find()) {
                break; // после итога позиций уже нет
            }
            Matcher m = QTY_LINE.matcher(line);
            if (m.matches()) {
                String name = m.group(1).replaceAll("[\\s.:]+$", "").trim();
                if (letters(name) < 2) {
                    name = pendingName;
                }
                if (name != null) {
                    BigDecimal qty = new BigDecimal(m.group(2).replace(',', '.'));
                    BigDecimal price = amount(m.group(3), m.group(4));
                    BigDecimal total = m.group(5) != null ? amount(m.group(5), m.group(6))
                            : price.multiply(qty).setScale(2, RoundingMode.HALF_UP);
                    items.add(new ParsedReceipt.ParsedItem(name, qty, price, total));
                }
                pendingName = null;
                continue;
            }
            if (letters(line) >= 3 && !SERVICE_WORDS.matcher(line).find()) {
                pendingName = AMOUNT_PATTERN.matcher(line).find() ? null : line;
            }
        }
        if (!items.isEmpty()) {
            return items;
        }
        // Запасной вариант: строки «название ... сумма»
        for (String line : lines) {
            if (TOTAL_KEYWORDS.matcher(line).find()) {
                break;
            }
            if (SERVICE_WORDS.matcher(line).find()) {
                continue;
            }
            Matcher m = NAME_AMOUNT_LINE.matcher(line);
            if (m.matches() && letters(m.group(1)) >= 3) {
                BigDecimal total = amount(m.group(2), m.group(3));
                items.add(new ParsedReceipt.ParsedItem(m.group(1).trim(), BigDecimal.ONE, total, total));
            }
        }
        return items;
    }

    // ---------- Вспомогательное ----------

    private static BigDecimal lastAmount(String line) {
        Matcher m = AMOUNT_PATTERN.matcher(line);
        BigDecimal last = null;
        while (m.find()) {
            last = amount(m.group(1), m.group(2));
        }
        return last;
    }

    private static BigDecimal amount(String integerPart, String fraction) {
        return new BigDecimal(integerPart.replaceAll("[ \\u00A0]", "") + "." + fraction);
    }

    private static int letters(String s) {
        if (s == null) {
            return 0;
        }
        return (int) s.chars().filter(Character::isLetter).count();
    }
}
