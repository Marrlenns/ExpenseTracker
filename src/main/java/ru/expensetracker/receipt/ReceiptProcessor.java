package ru.expensetracker.receipt;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import ru.expensetracker.categorization.CategorizationService;
import ru.expensetracker.categorization.CategorySuggestion;
import ru.expensetracker.receipt.ocr.OcrException;
import ru.expensetracker.receipt.ocr.OcrService;
import ru.expensetracker.receipt.parser.ParsedReceipt;
import ru.expensetracker.receipt.parser.ReceiptTextParser;
import ru.expensetracker.receipt.qr.QrReceiptData;
import ru.expensetracker.receipt.qr.QrReceiptDecoder;
import ru.expensetracker.receipt.storage.FileStorageService;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Фоновое распознавание чека: QR-код → OCR → разбор текста → автокатегоризация.
 */
@Component
public class ReceiptProcessor {

    private static final Logger log = LoggerFactory.getLogger(ReceiptProcessor.class);
    private static final int MAX_PDF_PAGES = 3;

    private final ReceiptRepository receipts;
    private final FileStorageService storage;
    private final QrReceiptDecoder qrDecoder;
    private final OcrService ocr;
    private final ReceiptTextParser parser;
    private final CategorizationService categorization;
    private final TransactionTemplate tx;
    private final ApplicationEventPublisher events;
    private final ReceiptService receiptService;

    public ReceiptProcessor(ReceiptRepository receipts, FileStorageService storage, QrReceiptDecoder qrDecoder,
                            OcrService ocr, ReceiptTextParser parser, CategorizationService categorization,
                            PlatformTransactionManager transactionManager, ApplicationEventPublisher events,
                            ReceiptService receiptService) {
        this.events = events;
        this.receiptService = receiptService;
        this.receipts = receipts;
        this.storage = storage;
        this.qrDecoder = qrDecoder;
        this.ocr = ocr;
        this.parser = parser;
        this.categorization = categorization;
        this.tx = new TransactionTemplate(transactionManager);
    }

    @Async
    @TransactionalEventListener
    public void onReceiptUploaded(ReceiptUploadedEvent event) {
        process(event.receiptId());
    }

    public void process(Long receiptId) {
        Receipt snapshot = tx.execute(s -> {
            Receipt r = receipts.findById(receiptId).orElse(null);
            if (r != null) {
                r.setStatus(ReceiptStatus.PROCESSING);
                r.setErrorMessage(null);
            }
            return r;
        });
        if (snapshot == null) {
            return;
        }
        try {
            Result result = recognize(snapshot);
            tx.executeWithoutResult(s -> receipts.findById(receiptId).ifPresent(r -> apply(r, result)));
            log.info("Чек {} обработан: статус {}, позиций {}", receiptId, result.status, result.items.size());
            int created = receiptService.autoConfirmIfPossible(receiptId).size();
            if (created > 0) {
                log.info("Чек {} автоматически добавлен в расходы ({} шт.)", receiptId, created);
            }
        } catch (Exception e) {
            log.error("Ошибка обработки чека {}", receiptId, e);
            tx.executeWithoutResult(s -> receipts.findById(receiptId).ifPresent(r -> {
                r.setStatus(ReceiptStatus.FAILED);
                r.setErrorMessage(truncate(e.getMessage(), 1000));
                r.setProcessedAt(LocalDateTime.now());
            }));
        }
        events.publishEvent(new ReceiptProcessedEvent(receiptId, snapshot.getUserId(), snapshot.getSource()));
    }

    private record Result(ReceiptStatus status, String rawText, String qrRaw, String merchant, LocalDate date,
                          BigDecimal total, CategorySuggestion category, List<ReceiptItem> items, String note) {
    }

    private Result recognize(Receipt receipt) throws IOException {
        List<BufferedImage> pages = loadPages(storage.resolve(receipt.getFilePath()), receipt.getContentType());

        String qrRaw = null;
        for (BufferedImage page : pages) {
            Optional<String> qr = qrDecoder.decodeImage(page);
            if (qr.isPresent()) {
                qrRaw = qr.get();
                break;
            }
        }

        StringBuilder text = new StringBuilder();
        String ocrError = null;
        for (BufferedImage page : pages) {
            try {
                text.append(ocr.recognize(page)).append('\n');
            } catch (OcrException e) {
                ocrError = e.getMessage();
                log.warn("OCR не выполнен: {}", e.getMessage());
                break;
            }
        }

        ParsedReceipt parsed = parser.parse(text.toString());
        Optional<QrReceiptData> qr = qrDecoder.parse(qrRaw);

        LocalDate date = qr.map(QrReceiptData::date).orElse(null);
        if (date == null) {
            date = parsed.date();
        }
        BigDecimal total = reconcileTotal(qr.orElse(null), parsed);

        Long userId = receipt.getUserId();
        String allItems = parsed.items().stream().map(ParsedReceipt.ParsedItem::name).collect(Collectors.joining(" "));
        CategorySuggestion receiptCategory = categorization.suggest(userId, parsed.merchant(), allItems);

        List<ReceiptItem> items = new ArrayList<>();
        int pos = 0;
        for (ParsedReceipt.ParsedItem p : parsed.items()) {
            ReceiptItem item = new ReceiptItem(pos++, truncate(p.name(), 500), p.quantity(), p.price(), p.total());
            CategorySuggestion s = categorization.suggest(userId, null, p.name());
            item.setCategory("DEFAULT".equals(s.method()) ? receiptCategory.category() : s.category());
            items.add(item);
        }

        boolean nothing = text.toString().isBlank() && qrRaw == null;
        ReceiptStatus status = nothing ? ReceiptStatus.FAILED : ReceiptStatus.RECOGNIZED;
        String note = nothing ? (ocrError != null ? ocrError : "Не удалось распознать текст и QR-код") : ocrError;
        return new Result(status, text.toString().trim(), qrRaw, parsed.merchant(), date, total, receiptCategory, items, note);
    }

    /**
     * Сумма из QR точнее, но в некоторых QR она записана в тыйынах/копейках — сверяем с итогом из OCR.
     */
    static BigDecimal reconcileTotal(QrReceiptData qr, ParsedReceipt parsed) {
        BigDecimal ocrTotal = parsed.total();
        if (qr == null || qr.sum() == null) {
            return ocrTotal;
        }
        BigDecimal qrSum = qr.sum();
        if (qr.sumMayBeInMinorUnits()) {
            BigDecimal minor = qrSum.divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            if (ocrTotal != null && ocrTotal.compareTo(minor) == 0) {
                return minor;
            }
            if (ocrTotal != null && ocrTotal.compareTo(qrSum) == 0) {
                return qrSum;
            }
            BigDecimal itemsSum = parsed.items().stream().map(ParsedReceipt.ParsedItem::total)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (itemsSum.compareTo(minor) == 0) {
                return minor;
            }
            return ocrTotal != null ? ocrTotal : qrSum;
        }
        return qrSum;
    }

    private void apply(Receipt r, Result result) {
        r.setStatus(result.status);
        r.setRawText(truncate(result.rawText, 20000));
        r.setQrRaw(truncate(result.qrRaw, 1000));
        r.setMerchant(truncate(result.merchant, 255));
        r.setPurchaseDate(result.date);
        r.setTotalAmount(result.total);
        r.setCategory(result.category.category());
        r.setCategoryConfidence(result.category.confidence());
        r.setErrorMessage(truncate(result.note, 1000));
        r.replaceItems(result.items);
        r.setProcessedAt(LocalDateTime.now());
    }

    private List<BufferedImage> loadPages(Path file, String contentType) throws IOException {
        List<BufferedImage> pages = new ArrayList<>();
        if ("application/pdf".equals(contentType) || file.toString().toLowerCase().endsWith(".pdf")) {
            try (PDDocument doc = Loader.loadPDF(file.toFile())) {
                PDFRenderer renderer = new PDFRenderer(doc);
                for (int i = 0; i < Math.min(doc.getNumberOfPages(), MAX_PDF_PAGES); i++) {
                    pages.add(renderer.renderImageWithDPI(i, 300, ImageType.RGB));
                }
            }
        } else {
            BufferedImage img = ImageIO.read(file.toFile());
            if (img == null) {
                throw new IOException("Формат изображения не поддерживается");
            }
            pages.add(img);
        }
        return pages;
    }

    private static String truncate(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
