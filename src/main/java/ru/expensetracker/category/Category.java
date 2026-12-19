package ru.expensetracker.category;

import jakarta.persistence.*;

/**
 * Категория расходов. Системные категории (userId = null) общие для всех и имеют code —
 * по нему берётся перевод названия из messages*.properties (category.groceries и т.д.).
 */
@Entity
@Table(name = "category")
public class Category {

    public static final String OTHER_CODE = "other";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(length = 50)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 50)
    private String icon = "tag";

    @Column(length = 7)
    private String color = "#6c757d";

    public boolean isSystem() {
        return userId == null;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
}
