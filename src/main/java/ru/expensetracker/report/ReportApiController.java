package ru.expensetracker.report;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.expensetracker.category.CategoryLabels;
import ru.expensetracker.security.CurrentUser;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Отчёты")
public class ReportApiController {

    private final ReportService reportService;
    private final ExportService exportService;
    private final CategoryLabels labels;
    private final CurrentUser currentUser;

    public ReportApiController(ReportService reportService, ExportService exportService, CategoryLabels labels,
                               CurrentUser currentUser) {
        this.reportService = reportService;
        this.exportService = exportService;
        this.labels = labels;
        this.currentUser = currentUser;
    }

    public record CategoryTotalDto(Long categoryId, String categoryName, String color, BigDecimal amount, int percent,
                                   long count) {
    }

    public record MonthTotalDto(String month, BigDecimal amount) {
    }

    public record SummaryDto(LocalDate from, LocalDate to, BigDecimal total, long count, BigDecimal averagePerDay,
                             List<CategoryTotalDto> byCategory, List<ReportService.MerchantTotal> topMerchants) {
    }

    private static LocalDate orMonthStart(LocalDate d) {
        return d != null ? d : YearMonth.now().atDay(1);
    }

    private static LocalDate orToday(LocalDate d) {
        return d != null ? d : LocalDate.now();
    }

    @Operation(summary = "Сводка за период: итог, среднее в день, по категориям, топ магазинов")
    @GetMapping("/summary")
    public SummaryDto summary(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        ReportService.Summary s = reportService.summary(currentUser.id(), orMonthStart(from), orToday(to));
        List<CategoryTotalDto> cats = s.byCategory().stream().map(c -> new CategoryTotalDto(c.category().getId(),
                labels.label(c.category()), c.category().getColor(), c.amount(), c.percent(), c.count())).toList();
        return new SummaryDto(s.from(), s.to(), s.total(), s.count(), s.averagePerDay(), cats, s.topMerchants());
    }

    @Operation(summary = "Суммы по месяцам")
    @GetMapping("/by-month")
    public List<MonthTotalDto> byMonth(@RequestParam(defaultValue = "12") int months) {
        return reportService.byMonth(currentUser.id(), YearMonth.now(), Math.max(1, Math.min(months, 36))).stream()
                .map(m -> new MonthTotalDto(m.month().toString(), m.amount())).toList();
    }

    @Operation(summary = "Экспорт расходов: format=csv или xlsx")
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                         @RequestParam(defaultValue = "xlsx") String format) throws IOException {
        LocalDate f = orMonthStart(from);
        LocalDate t = orToday(to);
        return ReportWebController.ExportResponses.build(exportService, reportService.expenses(currentUser.id(), f, t),
                f, t, format);
    }
}
