package ru.expensetracker.receipt;

import jakarta.persistence.*;
import ru.expensetracker.category.Category;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "receipt")
public class Receipt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "file_path", nullable = false, length = 500)
    private String filePath;

    @Column(name = "original_filename")
    private String originalFilename;

    @Column(name = "content_type", length = 100)
    private String contentType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReceiptStatus status = ReceiptStatus.UPLOADED;

    /** Текст, распознанный OCR. */
    @Column(name = "raw_text", length = 20000)
    private String rawText;

    /** Содержимое QR-кода чека (фискальные данные). */
    @Column(name = "qr_raw", length = 1000)
    private String qrRaw;

    private String merchant;

    @Column(name = "purchase_date")
    private LocalDate purchaseDate;

    @Column(name = "total_amount", precision = 14, scale = 2)
    private BigDecimal totalAmount;

    /** Предложенная (или выбранная пользователем) категория для всего чека. */
    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(name = "category_confidence")
    private Double categoryConfidence;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    /** Откуда пришёл чек: WEB, API, TELEGRAM. */
    @Column(nullable = false, length = 20)
    private String source = "WEB";

    @Column(name = "uploaded_at", nullable = false)
    private LocalDateTime uploadedAt = LocalDateTime.now();

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @OneToMany(mappedBy = "receipt", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<ReceiptItem> items = new ArrayList<>();

    public boolean isImage() {
        return contentType != null && contentType.startsWith("image/");
    }

    public boolean isEditable() {
        return status == ReceiptStatus.RECOGNIZED || status == ReceiptStatus.FAILED;
    }

    public void replaceItems(List<ReceiptItem> newItems) {
        items.clear();
        for (ReceiptItem item : newItems) {
            item.setReceipt(this);
            items.add(item);
        }
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public ReceiptStatus getStatus() { return status; }
    public void setStatus(ReceiptStatus status) { this.status = status; }
    public String getRawText() { return rawText; }
    public void setRawText(String rawText) { this.rawText = rawText; }
    public String getQrRaw() { return qrRaw; }
    public void setQrRaw(String qrRaw) { this.qrRaw = qrRaw; }
    public String getMerchant() { return merchant; }
    public void setMerchant(String merchant) { this.merchant = merchant; }
    public LocalDate getPurchaseDate() { return purchaseDate; }
    public void setPurchaseDate(LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public Double getCategoryConfidence() { return categoryConfidence; }
    public void setCategoryConfidence(Double categoryConfidence) { this.categoryConfidence = categoryConfidence; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public LocalDateTime getProcessedAt() { return processedAt; }
    public void setProcessedAt(LocalDateTime processedAt) { this.processedAt = processedAt; }
    public List<ReceiptItem> getItems() { return items; }
}
