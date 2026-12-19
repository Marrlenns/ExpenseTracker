package ru.expensetracker.categorization;

import org.junit.jupiter.api.Test;
import ru.expensetracker.category.Category;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ClassifierTest {

    @Test
    void naiveBayesLearnsFromExamples() {
        NaiveBayesClassifier nb = new NaiveBayesClassifier();
        nb.train("Береке молоко хлеб", 1L);
        nb.train("Береке сыр колбаса", 1L);
        nb.train("Такси поездка домой", 2L);
        nb.train("Такси аэропорт", 2L);
        nb.train("Аптека таблетки", 3L);

        var p = nb.predict("такси до работы").orElseThrow();
        assertThat(p.label()).isEqualTo(2L);
        assertThat(p.probability()).isGreaterThan(0.5);
        assertThat(nb.predict("молока Береке").orElseThrow().label()).isEqualTo(1L);
        assertThat(nb.predict("совсем незнакомое")).isEmpty();
    }

    @Test
    void ruleClassifierMatchesWordStartsCaseInsensitive() {
        Category groceries = new Category();
        groceries.setName("Продукты");
        CategoryRule rule = new CategoryRule();
        rule.setPattern("молок");
        rule.setMatchType(MatchType.KEYWORD);
        rule.setCategory(groceries);

        RuleBasedClassifier classifier = new RuleBasedClassifier();
        assertThat(classifier.classify(List.of(rule), null, "МОЛОКО 3,2% 1л")).contains(groceries);
        assertThat(classifier.classify(List.of(rule), null, "Хлеб")).isEmpty();
    }

    @Test
    void merchantRuleChecksOnlyMerchant() {
        Category cafe = new Category();
        CategoryRule rule = new CategoryRule();
        rule.setPattern("навват");
        rule.setMatchType(MatchType.MERCHANT);
        rule.setCategory(cafe);

        RuleBasedClassifier classifier = new RuleBasedClassifier();
        assertThat(classifier.classify(List.of(rule), "Кафе «Навват»", "обед")).contains(cafe);
        assertThat(classifier.classify(List.of(rule), "Другое", "навват")).isEmpty();
    }
}
