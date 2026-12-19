package ru.expensetracker.receipt;

import jakarta.persistence.*;
import ru.expensetracker.category.Category;

import java.math.BigDecimal;

/** Позиция (товар) в чеке. */
@Entity
@Table(name = "receipt_item")
public class ReceiptItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "receipt_id")
    private Receipt receipt;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false, length = 500)
    private String name;

    @Column(precision = 12, scale = 3)
    private BigDecimal quantity;

    @Column(precision = 14, scale = 2)
    private BigDecimal price;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal total;

    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;

    public ReceiptItem() {
    }

    public ReceiptItem(int position, String name, BigDecimal quantity, BigDecimal price, BigDecimal total) {
        this.position = position;
        this.name = name;
        this.quantity = quantity;
        this.price = price;
        this.total = total;
    }

    public Long getId() { return id; }
    public Receipt getReceipt() { return receipt; }
    public void setReceipt(Receipt receipt) { this.receipt = receipt; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
}
