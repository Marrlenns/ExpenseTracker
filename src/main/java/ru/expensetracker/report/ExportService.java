package ru.expensetracker.report;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;
import ru.expensetracker.category.CategoryLabels;
import ru.expensetracker.expense.Expense;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

/** Экспорт расходов в CSV (для Excel, с BOM и «;») и XLSX. */
@Service
public class ExportService {

    private final CategoryLabels labels;
    private final MessageSource messages;

    public ExportService(CategoryLabels labels, MessageSource messages) {
        this.labels = labels;
        this.messages = messages;
    }

    private String[] headers() {
        Locale l = LocaleContextHolder.getLocale();
        return new String[]{
                messages.getMessage("expense.date", null, l),
                messages.getMessage("expense.category", null, l),
                messages.getMessage("expense.amount", null, l),
                messages.getMessage("expense.currency", null, l),
                messages.getMessage("expense.merchant", null, l),
                messages.getMessage("expense.description", null, l),
                messages.getMessage("expense.source", null, l)
        };
    }

    public byte[] csv(List<Expense> expenses) {
        StringBuilder sb = new StringBuilder("\uFEFF"); // BOM — чтобы Excel открыл кириллицу правильно
        sb.append(String.join(";", headers())).append("\r\n");
        for (Expense e : expenses) {
            sb.append(e.getExpenseDate()).append(';')
                    .append(csvCell(labels.label(e.getCategory()))).append(';')
                    .append(e.getAmount().toPlainString().replace('.', ',')).append(';')
                    .append(e.getCurrency()).append(';')
                    .append(csvCell(e.getMerchant())).append(';')
                    .append(csvCell(e.getDescription())).append(';')
                    .append(e.getSource()).append("\r\n");
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] xlsx(List<Expense> expenses) throws IOException {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet(messages.getMessage("nav.expenses", null, LocaleContextHolder.getLocale()));
            CellStyle bold = wb.createCellStyle();
            Font font = wb.createFont();
            font.setBold(true);
            bold.setFont(font);
            CellStyle dateStyle = wb.createCellStyle();
            dateStyle.setDataFormat(wb.getCreationHelper().createDataFormat().getFormat("dd.mm.yyyy"));
            CellStyle moneyStyle = wb.createCellStyle();
            moneyStyle.setDataFormat(wb.getCreationHelper().createDataFormat().getFormat("#,##0.00"));

            String[] headers = headers();
            Row head = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell c = head.createCell(i);
                c.setCellValue(headers[i]);
                c.setCellStyle(bold);
            }
            int r = 1;
            for (Expense e : expenses) {
                Row row = sheet.createRow(r++);
                Cell date = row.createCell(0);
                date.setCellValue(e.getExpenseDate());
                date.setCellStyle(dateStyle);
                row.createCell(1).setCellValue(labels.label(e.getCategory()));
                Cell amount = row.createCell(2);
                amount.setCellValue(e.getAmount().doubleValue());
                amount.setCellStyle(moneyStyle);
                row.createCell(3).setCellValue(e.getCurrency());
                row.createCell(4).setCellValue(e.getMerchant() == null ? "" : e.getMerchant());
                row.createCell(5).setCellValue(e.getDescription() == null ? "" : e.getDescription());
                row.createCell(6).setCellValue(e.getSource().name());
            }
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }
            wb.write(out);
            return out.toByteArray();
        }
    }

    private static String csvCell(String value) {
        if (value == null) {
            return "";
        }
        String v = value.replace("\"", "\"\"");
        // защита от формул при открытии в Excel
        if (!v.isEmpty() && "=+-@".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        return "\"" + v + "\"";
    }
}
