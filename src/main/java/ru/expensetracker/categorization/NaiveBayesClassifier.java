package ru.expensetracker.categorization;

import java.util.*;

/**
 * Мультиномиальный наивный байесовский классификатор с лапласовым сглаживанием.
 * Обучается на подтверждённых расходах пользователя: текст (магазин + описание) → категория.
 * Так приложение «запоминает» исправления пользователя.
 */
public class NaiveBayesClassifier {

    private final Map<Long, Integer> docsPerClass = new HashMap<>();
    private final Map<Long, Map<String, Integer>> wordCounts = new HashMap<>();
    private final Map<Long, Integer> totalWordsPerClass = new HashMap<>();
    private final Set<String> vocabulary = new HashSet<>();
    private int totalDocs;

    public record Prediction(Long label, double probability) {
    }

    public void train(String text, Long label) {
        List<String> tokens = TextNormalizer.tokens(text);
        if (tokens.isEmpty() || label == null) {
            return;
        }
        totalDocs++;
        docsPerClass.merge(label, 1, Integer::sum);
        Map<String, Integer> counts = wordCounts.computeIfAbsent(label, k -> new HashMap<>());
        for (String t : tokens) {
            counts.merge(t, 1, Integer::sum);
            totalWordsPerClass.merge(label, 1, Integer::sum);
            vocabulary.add(t);
        }
    }

    public int size() {
        return totalDocs;
    }

    public int classCount() {
        return docsPerClass.size();
    }

    public Optional<Prediction> predict(String text) {
        List<String> tokens = TextNormalizer.tokens(text);
        if (tokens.isEmpty() || totalDocs == 0) {
            return Optional.empty();
        }
        // Слова, которых классификатор не видел, не несут информации — пропускаем их
        List<String> known = tokens.stream().filter(vocabulary::contains).toList();
        if (known.isEmpty()) {
            return Optional.empty();
        }
        int v = vocabulary.size();
        Map<Long, Double> logScores = new HashMap<>();
        for (Long label : docsPerClass.keySet()) {
            double score = Math.log((double) docsPerClass.get(label) / totalDocs);
            Map<String, Integer> counts = wordCounts.get(label);
            int total = totalWordsPerClass.getOrDefault(label, 0);
            for (String t : known) {
                score += Math.log((counts.getOrDefault(t, 0) + 1.0) / (total + v));
            }
            logScores.put(label, score);
        }
        // softmax по логарифмам → вероятности
        double max = Collections.max(logScores.values());
        double sum = 0;
        Long best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Map.Entry<Long, Double> e : logScores.entrySet()) {
            sum += Math.exp(e.getValue() - max);
            if (e.getValue() > bestScore) {
                bestScore = e.getValue();
                best = e.getKey();
            }
        }
        return Optional.of(new Prediction(best, Math.exp(bestScore - max) / sum));
    }
}
