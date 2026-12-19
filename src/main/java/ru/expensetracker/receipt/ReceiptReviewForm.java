package ru.expensetracker.receipt;

import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Данные экрана «Проверьте чек»: пользователь исправляет распознанное и подтверждает.
 */
public class ReceiptReviewForm {

    public enum Mode {
        /** Один расход на всю сумму чека. */
        SINGLE,
        /** Отдельный расход на каждую категорию позиций. */
        SPLIT
    }

    private String merchant;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate purchaseDate;
    private BigDecimal totalAmount;
    private Long categoryId;
    private Mode mode = Mode.SINGLE;
    private List<Item> items = new ArrayList<>();

    public static class Item {
        private String name;
        private BigDecimal total;
        private Long categoryId;

        public Item() {
        }

        public Item(String name, BigDecimal total, Long categoryId) {
            this.name = name;
            this.total = total;
            this.categoryId = categoryId;
        }

        public boolean isFilled() {
            return name != null && !name.isBlank() && total != null && total.signum() > 0;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public BigDecimal getTotal() { return total; }
        public void setTotal(BigDecimal total) { this.total = total; }
        public Long getCategoryId() { return categoryId; }
        public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    }

    public static ReceiptReviewForm of(Receipt r) {
        ReceiptReviewForm f = new ReceiptReviewForm();
        f.merchant = r.getMerchant();
        f.purchaseDate = r.getPurchaseDate() != null ? r.getPurchaseDate() : LocalDate.now();
        f.totalAmount = r.getTotalAmount();
        f.categoryId = r.getCategory() != null ? r.getCategory().getId() : null;
        for (ReceiptItem i : r.getItems()) {
            f.items.add(new Item(i.getName(), i.getTotal(), i.getCategory() != null ? i.getCategory().getId() : f.categoryId));
        }
        boolean differentCategories = f.items.stream().map(Item::getCategoryId).distinct().count() > 1;
        f.mode = differentCategories ? Mode.SPLIT : Mode.SINGLE;
        return f;
    }

    public String getMerchant() { return merchant; }
    public void setMerchant(String merchant) { this.merchant = merchant; }
    public LocalDate getPurchaseDate() { return purchaseDate; }
    public void setPurchaseDate(LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public Mode getMode() { return mode; }
    public void setMode(Mode mode) { this.mode = mode; }
    public List<Item> getItems() { return items; }
    public void setItems(List<Item> items) { this.items = items; }
}
