package ru.expensetracker.categorization;

import org.springframework.stereotype.Component;
import ru.expensetracker.category.Category;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Классификатор по правилам: первое подходящее правило (по приоритету) определяет категорию.
 */
@Component
public class RuleBasedClassifier {

    public Optional<Category> classify(List<CategoryRule> rules, String merchant, String text) {
        String normMerchant = TextNormalizer.normalize(merchant);
        String normAll = TextNormalizer.normalize((merchant == null ? "" : merchant) + " " + (text == null ? "" : text));
        String raw = (merchant == null ? "" : merchant) + " " + (text == null ? "" : text);
        for (CategoryRule rule : rules) {
            if (rule.isActive() && matches(rule, normMerchant, normAll, raw)) {
                return Optional.of(rule.getCategory());
            }
        }
        return Optional.empty();
    }

    static boolean matches(CategoryRule rule, String normMerchant, String normAll, String raw) {
        String pattern = rule.getPattern();
        return switch (rule.getMatchType()) {
            case KEYWORD -> containsWord(normAll, TextNormalizer.normalize(pattern));
            case MERCHANT -> containsWord(normMerchant, TextNormalizer.normalize(pattern));
            case REGEX -> Pattern.compile(pattern, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(raw).find();
        };
    }

    /** Ключевое слово должно стоять в начале слова: «сыр» находит «сырок», но не «пересыр». */
    private static boolean containsWord(String text, String keyword) {
        if (keyword.isEmpty() || text.isEmpty()) {
            return false;
        }
        String padded = " " + text;
        return padded.contains(" " + keyword);
    }
}
