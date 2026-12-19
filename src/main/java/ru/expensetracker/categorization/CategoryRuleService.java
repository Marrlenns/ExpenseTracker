package ru.expensetracker.categorization;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.expensetracker.category.CategoryService;
import ru.expensetracker.common.NotFoundException;

import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

@Service
public class CategoryRuleService {

    private final CategoryRuleRepository rules;
    private final CategoryService categoryService;

    public CategoryRuleService(CategoryRuleRepository rules, CategoryService categoryService) {
        this.rules = rules;
        this.categoryService = categoryService;
    }

    @Transactional(readOnly = true)
    public List<CategoryRule> userRules(Long userId) {
        return rules.findByUserIdOrderByPriorityDescIdAsc(userId);
    }

    @Transactional(readOnly = true)
    public List<CategoryRule> systemRules() {
        return rules.findByUserIdIsNullOrderByPriorityDescIdAsc();
    }

    @Transactional
    public CategoryRule create(Long userId, String pattern, MatchType type, Long categoryId, int priority) {
        CategoryRule r = new CategoryRule();
        r.setUserId(userId);
        apply(userId, r, pattern, type, categoryId, priority);
        return rules.save(r);
    }

    @Transactional
    public CategoryRule update(Long userId, Long id, String pattern, MatchType type, Long categoryId, int priority,
                               boolean active) {
        CategoryRule r = rules.findByIdAndUserId(id, userId).orElseThrow(() -> new NotFoundException("Правило не найдено"));
        apply(userId, r, pattern, type, categoryId, priority);
        r.setActive(active);
        return r;
    }

    @Transactional
    public void delete(Long userId, Long id) {
        rules.delete(rules.findByIdAndUserId(id, userId).orElseThrow(() -> new NotFoundException("Правило не найдено")));
    }

    private void apply(Long userId, CategoryRule r, String pattern, MatchType type, Long categoryId, int priority) {
        if (pattern == null || pattern.isBlank()) {
            throw new IllegalArgumentException("Шаблон правила обязателен");
        }
        if (type == MatchType.REGEX) {
            try {
                Pattern.compile(pattern);
            } catch (PatternSyntaxException e) {
                throw new IllegalArgumentException("Некорректное регулярное выражение: " + e.getDescription());
            }
        }
        r.setPattern(pattern.trim());
        r.setMatchType(type == null ? MatchType.KEYWORD : type);
        r.setCategory(categoryService.getAvailable(userId, categoryId));
        r.setPriority(priority);
    }
}
