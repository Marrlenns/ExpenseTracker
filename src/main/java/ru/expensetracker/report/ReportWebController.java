package ru.expensetracker.report;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.expensetracker.category.CategoryLabels;
import ru.expensetracker.security.CurrentUser;

import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;

@Controller
@RequestMapping("/reports")
public class ReportWebController {

    private final ReportService reportService;
    private final ExportService exportService;
    private final CategoryLabels labels;
    private final CurrentUser currentUser;

    public ReportWebController(ReportService reportService, ExportService exportService, CategoryLabels labels,
                               CurrentUser currentUser) {
        this.reportService = reportService;
        this.exportService = exportService;
        this.labels = labels;
        this.currentUser = currentUser;
    }

    @GetMapping
    public String reports(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                          Model model) {
        LocalDate f = from != null ? from : YearMonth.now().atDay(1);
        LocalDate t = to != null ? to : LocalDate.now();
        if (t.isBefore(f)) {
            LocalDate tmp = f;
            f = t;
            t = tmp;
        }
        Long uid = currentUser.id();
        ReportService.Summary summary = reportService.summary(uid, f, t);
        model.addAttribute("from", f);
        model.addAttribute("to", t);
        model.addAttribute("summary", summary);
        model.addAttribute("categoryChart", DashboardController.ChartData.categories(summary.byCategory(), labels));
        model.addAttribute("monthChart", DashboardController.ChartData.months(reportService.byMonth(uid, YearMonth.from(t), 12)));
        return "reports";
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                         @RequestParam(defaultValue = "xlsx") String format) throws IOException {
        return ExportResponses.build(exportService, reportService.expenses(currentUser.id(), from, to), from, to, format);
    }

    /** Общий код формирования файла — используется и вебом, и API. */
    static final class ExportResponses {
        private ExportResponses() {
        }

        static ResponseEntity<byte[]> build(ExportService exportService, java.util.List<ru.expensetracker.expense.Expense> list,
                                            LocalDate from, LocalDate to, String format) throws IOException {
            boolean csv = "csv".equalsIgnoreCase(format);
            byte[] body = csv ? exportService.csv(list) : exportService.xlsx(list);
            String filename = "expenses_" + from + "_" + to + (csv ? ".csv" : ".xlsx");
            MediaType type = csv ? new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8)
                    : MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                    .contentType(type)
                    .body(body);
        }
    }
}
