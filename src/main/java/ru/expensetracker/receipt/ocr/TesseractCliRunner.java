package ru.expensetracker.receipt.ocr;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Запуск установленной программы Tesseract (tesseract.exe) отдельным процессом.
 * Нужен там, где Windows (Smart App Control) блокирует DLL, которые Tess4J распаковывает из jar.
 */
public class TesseractCliRunner {

    private static final Logger log = LoggerFactory.getLogger(TesseractCliRunner.class);
    private static final long TIMEOUT_SECONDS = 120;

    private final Path executable;

    public TesseractCliRunner(Path executable) {
        this.executable = executable;
    }

    public Path executable() {
        return executable;
    }

    /** Найти tesseract: сначала путь из настроек, затем типичные папки установки и PATH. */
    public static Optional<Path> find(String configuredPath) {
        if (configuredPath != null && !configuredPath.isBlank()) {
            Path p = Path.of(configuredPath.trim().replace("\"", ""));
            if (Files.isDirectory(p)) {
                p = p.resolve(isWindows() ? "tesseract.exe" : "tesseract");
            }
            if (Files.isRegularFile(p)) {
                return Optional.of(p);
            }
            log.warn("app.ocr.tesseract-path указывает на несуществующий файл: {}", p);
        }
        List<Path> candidates = new ArrayList<>();
        if (isWindows()) {
            for (String env : new String[]{"ProgramFiles", "ProgramFiles(x86)", "ProgramW6432"}) {
                String dir = System.getenv(env);
                if (dir != null) {
                    candidates.add(Path.of(dir, "Tesseract-OCR", "tesseract.exe"));
                }
            }
            String local = System.getenv("LOCALAPPDATA");
            if (local != null) {
                candidates.add(Path.of(local, "Programs", "Tesseract-OCR", "tesseract.exe"));
                candidates.add(Path.of(local, "Tesseract-OCR", "tesseract.exe"));
            }
            candidates.add(Path.of("C:\\Program Files\\Tesseract-OCR\\tesseract.exe"));
        } else {
            candidates.add(Path.of("/opt/homebrew/bin/tesseract"));
            candidates.add(Path.of("/usr/local/bin/tesseract"));
            candidates.add(Path.of("/usr/bin/tesseract"));
        }
        String pathEnv = System.getenv("PATH");
        if (pathEnv != null) {
            for (String dir : pathEnv.split(File.pathSeparator)) {
                if (!dir.isBlank()) {
                    try {
                        candidates.add(Path.of(dir.trim().replace("\"", ""), isWindows() ? "tesseract.exe" : "tesseract"));
                    } catch (RuntimeException ignored) {
                        // некорректный элемент PATH
                    }
                }
            }
        }
        return candidates.stream().filter(Files::isRegularFile).findFirst();
    }

    /**
     * Распознать изображение.
     *
     * @param tessdataDir папка с *.traineddata; null — модели, установленные вместе с программой
     */
    public String recognize(BufferedImage image, String language, Path tessdataDir) throws OcrException {
        Path input = null;
        Path errors = null;
        try {
            input = Files.createTempFile("receipt-ocr-", ".png");
            errors = Files.createTempFile("receipt-ocr-", ".err");
            ImageIO.write(image, "png", input.toFile());

            List<String> cmd = new ArrayList<>(List.of(executable.toString(), input.toString(), "stdout",
                    "-l", language, "--psm", "4", "--dpi", "300", "-c", "preserve_interword_spaces=1"));
            if (tessdataDir != null) {
                cmd.add("--tessdata-dir");
                cmd.add(tessdataDir.toString());
            }
            Process process = new ProcessBuilder(cmd)
                    .redirectError(errors.toFile())
                    .start();
            byte[] out;
            try (InputStream in = process.getInputStream()) {
                out = in.readAllBytes();
            }
            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new OcrException("Tesseract не ответил за " + TIMEOUT_SECONDS + " секунд", null);
            }
            if (process.exitValue() != 0) {
                String err = Files.readString(errors, StandardCharsets.UTF_8).lines()
                        .filter(l -> !l.isBlank()).findFirst().orElse("код " + process.exitValue());
                throw new OcrException("Tesseract завершился с ошибкой: " + err, null);
            }
            return new String(out, StandardCharsets.UTF_8);
        } catch (IOException e) {
            // например, «CreateProcess error=…»: программа не запускается или заблокирована
            throw new OcrException("Не удалось запустить " + executable + ": " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OcrException("Распознавание прервано", e);
        } finally {
            deleteQuietly(input);
            deleteQuietly(errors);
        }
    }

    private static void deleteQuietly(Path p) {
        if (p != null) {
            try {
                Files.deleteIfExists(p);
            } catch (IOException ignored) {
                // временный файл удалится системой
            }
        }
    }

    static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }
}