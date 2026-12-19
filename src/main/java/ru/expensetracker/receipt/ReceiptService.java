package ru.expensetracker.receipt;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import ru.expensetracker.category.Category;
import ru.expensetracker.category.CategoryService;
import ru.expensetracker.common.NotFoundException;
import ru.expensetracker.expense.Expense;
import ru.expensetracker.expense.ExpenseRepository;
import ru.expensetracker.user.User;
import ru.expensetracker.user.UserRepository;
import ru.expensetracker.expense.ExpenseService;
import ru.expensetracker.receipt.storage.FileStorageService;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReceiptService {

    public static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg", "image/png", "image/bmp", "image/gif", "image/tiff", "application/pdf");

    private final ReceiptRepository receipts;
    private final FileStorageService storage;
    private final CategoryService categoryService;
    private final ExpenseService expenseService;
    private final ApplicationEventPublisher events;
    private final ExpenseRepository expenses;
    private final UserRepository users;

    public ReceiptService(ReceiptRepository receipts, FileStorageService storage, CategoryService categoryService,
                          ExpenseService expenseService, ApplicationEventPublisher events,
                          ExpenseRepository expenses, UserRepository users) {
        this.expenses = expenses;
        this.users = users;
        this.receipts = receipts;
        this.storage = storage;
        this.categoryService = categoryService;
        this.expenseService = expenseService;
        this.events = events;
    }

    @Transactional
    public Receipt upload(Long userId, MultipartFile file) throws IOException {
        return upload(userId, file, "WEB");
    }

    @Transactional
    public Receipt upload(Long userId, MultipartFile file, String source) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Файл не выбран");
        }
        try (InputStream in = file.getInputStream()) {
            return upload(userId, file.getOriginalFilename(), file.getContentType(), in, source);
        }
    }

    /**
     * Сохранить файл чека и запустить распознавание.
     *
     * @param source WEB, API или TELEGRAM
     */
    @Transactional
    public Receipt upload(Long userId, String filename, String contentType, InputStream content, String source)
            throws IOException {
        String type = normalizeType(contentType, filename);
        if (type == null) {
            throw new IllegalArgumentException("Поддерживаются JPG, PNG, BMP, GIF, TIFF и PDF");
        }
        String key = storage.store(userId, filename, content);
        Receipt r = new Receipt();
        r.setUserId(userId);
        r.setFilePath(key);
        r.setOriginalFilename(filename);
        r.setContentType(type);
        r.setSource(source);
        r.setStatus(ReceiptStatus.UPLOADED);
        Receipt saved = receipts.save(r);
        events.publishEvent(new ReceiptUploadedEvent(saved.getId()));
        return saved;
    }

    /** Тип файла по MIME или, если его нет, по расширению. null — формат не поддерживается. */
    public static String normalizeType(String contentType, String filename) {
        if (contentType != null) {
            String t = contentType.toLowerCase(java.util.Locale.ROOT).trim();
            if (t.equals("image/jpg") || t.equals("image/pjpeg")) {
                t = "image/jpeg";
            }
            if (ALLOWED_TYPES.contains(t)) {
                return t;
            }
            if (!t.equals("application/octet-stream")) {
                return null;
            }
        }
        if (filename == null) {
            return null;
        }
        String name = filename.toLowerCase(java.util.Locale.ROOT);
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) return "image/jpeg";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".bmp")) return "image/bmp";
        if (name.endsWith(".gif")) return "image/gif";
        if (name.endsWith(".tif") || name.endsWith(".tiff")) return "image/tiff";
        if (name.endsWith(".pdf")) return "application/pdf";
        return null;
    }

    @Transactional(readOnly = true)
    public Page<Receipt> list(Long userId, Pageable pageable) {
        return receipts.findByUserIdOrderByUploadedAtDesc(userId, pageable);
    }

    @Transactional(readOnly = true)
    public Receipt get(Long userId, Long id) {
        Receipt r = receipts.findByIdAndUserId(id, userId).orElseThrow(() -> new NotFoundException("Чек не найден"));
        r.getItems().size(); // загрузить позиции внутри транзакции
        return r;
    }

    public Path file(Long userId, Long id) {
        return storage.resolve(get(userId, id).getFilePath());
    }

    @Transactional
    public void reprocess(Long userId, Long id) {
        Receipt r = get(userId, id);
        if (r.getStatus() == ReceiptStatus.CONFIRMED) {
            throw new IllegalArgumentException("Чек уже подтверждён");
        }
        r.setStatus(ReceiptStatus.UPLOADED);
        events.publishEvent(new ReceiptUploadedEvent(r.getId()));
    }

    /** Сохранить исправления пользователя без подтверждения. */
    @Transactional
    public Receipt saveDraft(Long userId, Long id, ReceiptReviewForm form) {
        Receipt r = get(userId, id);
        if (!r.isEditable()) {
            throw new IllegalArgumentException("Чек нельзя изменить в статусе " + r.getStatus());
        }
        applyForm(userId, r, form);
        return r;
    }

    /** Подтвердить чек: создать расходы. */
    @Transactional
    public List<Expense> confirm(Long userId, Long id, ReceiptReviewForm form) {
        Receipt r = saveDraft(userId, id, form);
        List<ReceiptReviewForm.Item> items = form.getItems().stream().filter(ReceiptReviewForm.Item::isFilled).toList();
        Long defaultCategory = form.getCategoryId() != null ? form.getCategoryId() : categoryService.other().getId();
        List<Expense> created = new ArrayList<>();

        if (form.getMode() == ReceiptReviewForm.Mode.SPLIT && !items.isEmpty()) {
            Map<Long, List<ReceiptReviewForm.Item>> byCategory = items.stream().collect(Collectors.groupingBy(
                    i -> i.getCategoryId() != null ? i.getCategoryId() : defaultCategory, LinkedHashMap::new, Collectors.toList()));
            byCategory.forEach((categoryId, group) -> {
                BigDecimal sum = group.stream().map(ReceiptReviewForm.Item::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
                created.add(expenseService.createFromReceipt(userId, r.getId(), sum, r.getPurchaseDate(), categoryId,
                        r.getMerchant(), describe(group)));
            });
        } else {
            BigDecimal amount = r.getTotalAmount();
            if (amount == null || amount.signum() <= 0) {
                amount = items.stream().map(ReceiptReviewForm.Item::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
            }
            if (amount.signum() <= 0) {
                throw new IllegalArgumentException("Укажите сумму чека");
            }
            created.add(expenseService.createFromReceipt(userId, r.getId(), amount, r.getPurchaseDate(), defaultCategory,
                    r.getMerchant(), items.isEmpty() ? null : describe(items)));
        }
        r.setStatus(ReceiptStatus.CONFIRMED);
        return created;
    }

    /**
     * Автоматически записать чек в расходы сразу после распознавания — если пользователь это включил
     * и распознавание надёжное: OCR сработал без ошибок и найдена сумма.
     * Если позиции относятся к разным категориям, чек делится по категориям.
     *
     * @return созданные расходы (пусто — чек ждёт проверки пользователем)
     */
    @Transactional
    public List<Expense> autoConfirmIfPossible(Long receiptId) {
        Receipt r = receipts.findById(receiptId).orElse(null);
        if (r == null || r.getStatus() != ReceiptStatus.RECOGNIZED || r.getErrorMessage() != null) {
            return List.of();
        }
        boolean auto = users.findById(r.getUserId()).map(User::isAutoConfirmReceipts).orElse(false);
        boolean hasTotal = r.getTotalAmount() != null && r.getTotalAmount().signum() > 0;
        boolean hasItems = r.getItems().stream().anyMatch(i -> i.getTotal() != null && i.getTotal().signum() > 0);
        if (!auto || (!hasTotal && !hasItems)) {
            return List.of();
        }
        return confirm(r.getUserId(), r.getId(), ReceiptReviewForm.of(r));
    }

    /** Расходы, созданные из чека. */
    @Transactional(readOnly = true)
    public List<Expense> expensesOf(Long userId, Long receiptId) {
        return expenses.findByUserIdAndReceiptIdOrderByIdAsc(userId, receiptId);
    }

    /** Отменить запись: удалить расходы чека и вернуть его на проверку (чтобы исправить и записать заново). */
    @Transactional
    public Receipt unconfirm(Long userId, Long id) {
        Receipt r = get(userId, id);
        if (r.getStatus() != ReceiptStatus.CONFIRMED) {
            return r;
        }
        for (Expense e : expensesOf(userId, id)) {
            expenseService.delete(userId, e.getId());
        }
        r.setStatus(ReceiptStatus.RECOGNIZED);
        return r;
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Receipt r = get(userId, id);
        receipts.delete(r);
        storage.delete(r.getFilePath());
    }

    private void applyForm(Long userId, Receipt r, ReceiptReviewForm form) {
        r.setMerchant(form.getMerchant() == null || form.getMerchant().isBlank() ? null : form.getMerchant().trim());
        r.setPurchaseDate(form.getPurchaseDate());
        r.setTotalAmount(form.getTotalAmount());
        Category category = form.getCategoryId() != null ? categoryService.getAvailable(userId, form.getCategoryId()) : null;
        r.setCategory(category);
        r.setCategoryConfidence(null);
        List<ReceiptItem> items = new ArrayList<>();
        int pos = 0;
        for (ReceiptReviewForm.Item i : form.getItems()) {
            if (!i.isFilled()) {
                continue;
            }
            ReceiptItem item = new ReceiptItem(pos++, i.getName().trim(), BigDecimal.ONE, i.getTotal(), i.getTotal());
            if (i.getCategoryId() != null) {
                item.setCategory(categoryService.getAvailable(userId, i.getCategoryId()));
            }
            items.add(item);
        }
        r.replaceItems(items);
        if (r.getStatus() == ReceiptStatus.FAILED) {
            r.setStatus(ReceiptStatus.RECOGNIZED);
        }
    }

    private static String describe(List<ReceiptReviewForm.Item> items) {
        String s = items.stream().map(i -> i.getName().trim()).collect(Collectors.joining(", "));
        return s.length() > 500 ? s.substring(0, 497) + "..." : s;
    }
}
