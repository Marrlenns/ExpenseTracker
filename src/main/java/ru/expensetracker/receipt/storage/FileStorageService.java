package ru.expensetracker.receipt.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

/**
 * Хранилище файлов чеков. Сейчас — локальная папка; можно заменить на S3/MinIO, реализовав этот интерфейс.
 */
public interface FileStorageService {

    /** Сохранить файл и вернуть ключ (относительный путь). */
    String store(Long userId, String originalFilename, InputStream content) throws IOException;

    Path resolve(String key);

    void delete(String key);
}
