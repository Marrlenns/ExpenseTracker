package ru.expensetracker.category;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

/**
 * Название категории на текущем языке. В шаблонах: ${@categoryLabels.label(category)}.
 */
@Component("categoryLabels")
public class CategoryLabels {

    private final MessageSource messages;

    public CategoryLabels(MessageSource messages) {
        this.messages = messages;
    }

    public String label(Category category) {
        return label(category, LocaleContextHolder.getLocale());
    }

    public String label(Category category, java.util.Locale locale) {
        if (category == null) {
            return "—";
        }
        if (category.getCode() != null) {
            return messages.getMessage("category." + category.getCode(), null, category.getName(), locale);
        }
        return category.getName();
    }
}
