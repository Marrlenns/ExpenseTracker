package ru.expensetracker.categorization;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.expensetracker.category.Category;
import ru.expensetracker.category.CategoryRepository;
import ru.expensetracker.category.CategoryService;
import ru.expensetracker.expense.Expense;
import ru.expensetracker.expense.ExpenseRepository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Автокатегоризация. Порядок:
 * 1) правила пользователя;
 * 2) обученный на истории пользователя классификатор (если уверен);
 * 3) системные правила (ключевые слова);
 * 4) классификатор с меньшей уверенностью;
 * 5) категория «Прочее».
 */
@Service
public class CategorizationService {

    private static final Logger log = LoggerFactory.getLogger(CategorizationService.class);
    private static final double ML_HIGH_CONFIDENCE = 0.75;
    private static final double ML_LOW_CONFIDENCE = 0.45;
    private static final int ML_MIN_DOCS = 5;

    private final CategoryRuleRepository rules;
    private final RuleBasedClassifier ruleClassifier;
    private final ExpenseRepository expenses;
    private final CategoryRepository categories;
    private final CategoryService categoryService;
    private final Map<Long, NaiveBayesClassifier> models = new ConcurrentHashMap<>();

    public CategorizationService(CategoryRuleRepository rules, RuleBasedClassifier ruleClassifier,
                                 ExpenseRepository expenses, CategoryRepository categories,
                                 CategoryService categoryService) {
        this.rules = rules;
        this.ruleClassifier = ruleClassifier;
        this.expenses = expenses;
        this.categories = categories;
        this.categoryService = categoryService;
    }

    @Transactional(readOnly = true)
    public CategorySuggestion suggest(Long userId, String merchant, String text) {
        Optional<Category> byUserRule = ruleClassifier.classify(rules.findByUserIdOrderByPriorityDescIdAsc(userId), merchant, text);
        if (byUserRule.isPresent()) {
            return new CategorySuggestion(byUserRule.get(), 1.0, "USER_RULE");
        }

        Optional<CategorySuggestion> ml = predict(userId, merchant, text);
        if (ml.isPresent() && ml.get().confidence() >= ML_HIGH_CONFIDENCE) {
            return ml.get();
        }

        Optional<Category> bySystemRule = ruleClassifier.classify(rules.findByUserIdIsNullOrderByPriorityDescIdAsc(), merchant, text);
        if (bySystemRule.isPresent()) {
            return new CategorySuggestion(bySystemRule.get(), 0.9, "SYSTEM_RULE");
        }

        if (ml.isPresent() && ml.get().confidence() >= ML_LOW_CONFIDENCE) {
            return ml.get();
        }
        return new CategorySuggestion(categoryService.other(), 0.0, "DEFAULT");
    }

    /** Сбросить модель пользователя — она переобучится при следующем запросе. */
    public void invalidate(Long userId) {
        models.remove(userId);
    }

    private Optional<CategorySuggestion> predict(Long userId, String merchant, String text) {
        NaiveBayesClassifier model = models.computeIfAbsent(userId, this::trainModel);
        if (model.size() < ML_MIN_DOCS || model.classCount() < 2) {
            return Optional.empty();
        }
        return model.predict(join(merchant, text))
                .flatMap(p -> categories.findById(p.label())
                        .map(c -> new CategorySuggestion(c, p.probability(), "ML")));
    }

    private NaiveBayesClassifier trainModel(Long userId) {
        NaiveBayesClassifier model = new NaiveBayesClassifier();
        for (Expense e : expenses.findTop2000ByUserIdOrderByIdDesc(userId)) {
            // учимся только на категориях, которые выбрал или подтвердил сам пользователь
            if (e.getCategoryConfidence() == null) {
                model.train(join(e.getMerchant(), e.getDescription()), e.getCategory().getId());
            }
        }
        log.debug("Классификатор пользователя {} обучен на {} расходах", userId, model.size());
        return model;
    }

    private static String join(String a, String b) {
        return (a == null ? "" : a) + " " + (b == null ? "" : b);
    }
}
