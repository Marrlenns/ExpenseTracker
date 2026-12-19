package ru.expensetracker.receipt;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.expensetracker.category.CategoryLabels;
import ru.expensetracker.expense.Expense;
import ru.expensetracker.security.CurrentUser;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/receipts")
@Tag(name = "Чеки")
public class ReceiptApiController {

    private final ReceiptService receiptService;
    private final CategoryLabels labels;
    private final CurrentUser currentUser;

    public ReceiptApiController(ReceiptService receiptService, CategoryLabels labels, CurrentUser currentUser) {
        this.receiptService = receiptService;
        this.labels = labels;
        this.currentUser = currentUser;
    }

    public record ItemDto(String name, BigDecimal quantity, BigDecimal price, BigDecimal total, Long categoryId,
                          String categoryName) {
    }

    public record ReceiptDto(Long id, ReceiptStatus status, String originalFilename, String merchant,
                             LocalDate purchaseDate, BigDecimal totalAmount, Long categoryId, String categoryName,
                             Double categoryConfidence, String qrRaw, String rawText, String errorMessage,
                             LocalDateTime uploadedAt, LocalDateTime processedAt, List<ItemDto> items) {
    }

    public record ConfirmResponse(Long receiptId, List<Long> expenseIds) {
    }

    private ReceiptDto toDto(Receipt r) {
        List<ItemDto> items = r.getItems().stream().map(i -> new ItemDto(i.getName(), i.getQuantity(), i.getPrice(),
                i.getTotal(), i.getCategory() != null ? i.getCategory().getId() : null,
                i.getCategory() != null ? labels.label(i.getCategory()) : null)).toList();
        return new ReceiptDto(r.getId(), r.getStatus(), r.getOriginalFilename(), r.getMerchant(), r.getPurchaseDate(),
                r.getTotalAmount(), r.getCategory() != null ? r.getCategory().getId() : null,
                r.getCategory() != null ? labels.label(r.getCategory()) : null, r.getCategoryConfidence(),
                r.getQrRaw(), r.getRawText(), r.getErrorMessage(), r.getUploadedAt(), r.getProcessedAt(), items);
    }

    @Operation(summary = "Загрузить фото/скан чека (JPG, PNG, PDF). Распознавание идёт в фоне.")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ReceiptDto upload(@RequestPart("file") MultipartFile file) throws IOException {
        return toDto(receiptService.upload(currentUser.id(), file, "API"));
    }

    @GetMapping
    public Page<ReceiptDto> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return receiptService.list(currentUser.id(), PageRequest.of(page, Math.min(size, 100))).map(this::toDto);
    }

    @Operation(summary = "Чек с результатом распознавания (опрашивайте, пока статус PROCESSING)")
    @GetMapping("/{id}")
    public ReceiptDto get(@PathVariable Long id) {
        return toDto(receiptService.get(currentUser.id(), id));
    }

    @Operation(summary = "Сохранить исправления без подтверждения")
    @PutMapping("/{id}")
    public ReceiptDto update(@PathVariable Long id, @RequestBody ReceiptReviewForm form) {
        return toDto(receiptService.saveDraft(currentUser.id(), id, form));
    }

    @Operation(summary = "Подтвердить чек и создать расходы (mode: SINGLE — один расход, SPLIT — по категориям)")
    @PostMapping("/{id}/confirm")
    public ConfirmResponse confirm(@PathVariable Long id, @RequestBody ReceiptReviewForm form) {
        List<Long> ids = receiptService.confirm(currentUser.id(), id, form).stream().map(Expense::getId).toList();
        return new ConfirmResponse(id, ids);
    }

    @Operation(summary = "Отменить запись чека: удалить его расходы и вернуть на проверку")
    @PostMapping("/{id}/unconfirm")
    public ReceiptDto unconfirm(@PathVariable Long id) {
        return toDto(receiptService.unconfirm(currentUser.id(), id));
    }

    @PostMapping("/{id}/reprocess")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void reprocess(@PathVariable Long id) {
        receiptService.reprocess(currentUser.id(), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        receiptService.delete(currentUser.id(), id);
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<Resource> file(@PathVariable Long id) {
        Long uid = currentUser.id();
        Receipt r = receiptService.get(uid, id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(r.getContentType()))
                .body(new FileSystemResource(receiptService.file(uid, id)));
    }
}
