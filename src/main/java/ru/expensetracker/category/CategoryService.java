package ru.expensetracker.category;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.expensetracker.common.NotFoundException;
import ru.expensetracker.expense.ExpenseRepository;

import java.util.List;
import java.util.Objects;

@Service
public class CategoryService {

    private final CategoryRepository categories;
    private final ExpenseRepository expenses;

    public CategoryService(CategoryRepository categories, ExpenseRepository expenses) {
        this.categories = categories;
        this.expenses = expenses;
    }

    @Transactional(readOnly = true)
    public List<Category> available(Long userId) {
        return categories.findAvailable(userId);
    }

    /** Категория, доступная пользователю (своя или системная). */
    @Transactional(readOnly = true)
    public Category getAvailable(Long userId, Long categoryId) {
        Category c = categories.findById(categoryId)
                .orElseThrow(() -> new NotFoundException("Категория не найдена"));
        if (c.getUserId() != null && !Objects.equals(c.getUserId(), userId)) {
            throw new NotFoundException("Категория не найдена");
        }
        return c;
    }

    /** Своя (не системная) категория — её можно менять и удалять. */
    @Transactional(readOnly = true)
    public Category getOwn(Long userId, Long categoryId) {
        Category c = getAvailable(userId, categoryId);
        if (c.isSystem()) {
            throw new IllegalArgumentException("Системную категорию нельзя изменить");
        }
        return c;
    }

    @Transactional(readOnly = true)
    public Category other() {
        return categories.findByCodeAndUserIdIsNull(Category.OTHER_CODE)
                .orElseThrow(() -> new IllegalStateException("Нет системной категории 'other'"));
    }

    @Transactional
    public Category create(Long userId, String name, String icon, String color) {
        Category c = new Category();
        c.setUserId(userId);
        apply(c, name, icon, color);
        return categories.save(c);
    }

    @Transactional
    public Category update(Long userId, Long id, String name, String icon, String color) {
        Category c = getOwn(userId, id);
        apply(c, name, icon, color);
        return c;
    }

    /** Удаление: расходы этой категории переносятся в «Прочее». */
    @Transactional
    public void delete(Long userId, Long id) {
        Category c = getOwn(userId, id);
        expenses.reassignCategory(c.getId(), other().getId());
        categories.delete(c);
    }

    private void apply(Category c, String name, String icon, String color) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Название категории обязательно");
        }
        c.setName(name.trim());
        c.setIcon(icon == null || icon.isBlank() ? "tag" : icon.trim());
        c.setColor(color == null || !color.matches("#[0-9a-fA-F]{6}") ? "#6c757d" : color);
    }
}
