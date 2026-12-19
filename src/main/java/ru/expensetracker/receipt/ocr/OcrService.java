package ru.expensetracker.receipt.ocr;

import java.awt.image.BufferedImage;

/** Распознавание текста на изображении. */
public interface OcrService {

    String recognize(BufferedImage image) throws OcrException;
}
