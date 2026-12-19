package ru.expensetracker.categorization;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Нормализация текста для сравнения: нижний регистр, «ё» → «е», только буквы и цифры.
 */
public final class TextNormalizer {

    /** Длина «псевдоосновы»: грубая замена стемминга для русских окончаний (молоко/молока/молоком). */
    private static final int STEM_LENGTH = 6;

    private TextNormalizer() {
    }

    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String s = text.toLowerCase(Locale.ROOT).replace('ё', 'е');
        s = s.replaceAll("[^\\p{L}\\p{N}%!]+", " ");
        return s.trim().replaceAll("\\s+", " ");
    }

    /** Слова для классификатора: без коротких слов и чистых чисел, обрезанные до основы. */
    public static List<String> tokens(String text) {
        List<String> result = new ArrayList<>();
        for (String t : normalize(text).split(" ")) {
            if (t.length() < 3 || t.chars().allMatch(Character::isDigit)) {
                continue;
            }
            result.add(t.length() > STEM_LENGTH ? t.substring(0, STEM_LENGTH) : t);
        }
        return result;
    }
}
