package ru.expensetracker.receipt.ocr;

import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ru.expensetracker.config.AppProperties;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * OCR на Tesseract. Два способа запуска:
 * 1) программа tesseract (tesseract.exe), установленная в системе, — отдельным процессом.
 *    Работает и при включённом Smart App Control в Windows 11;
 * 2) библиотека Tess4J — нативные DLL внутри jar (Windows) или системные библиотеки (macOS/Linux).
 * Режим задаётся app.ocr.engine: auto (сначала программа, если найдена, потом библиотека), cli, tess4j.
 * Языковые модели (rus, eng) берутся из папки tessdata проекта.
 */
@Service
public class TesseractOcrService implements OcrService {

    private static final Logger log = LoggerFactory.getLogger(TesseractOcrService.class);

    private final AppProperties.Ocr config;
    private final ImagePreprocessor preprocessor;
    private final String engine;
    private final Path tessdata;
    private final TesseractCliRunner cli;

    public TesseractOcrService(AppProperties properties, ImagePreprocessor preprocessor) {
        this.config = properties.ocr();
        this.preprocessor = preprocessor;
        this.engine = config.engine() == null || config.engine().isBlank()
                ? "auto" : config.engine().trim().toLowerCase(Locale.ROOT);
        addMacLibraryPath();

        Path dir = Path.of(config.tessdataPath()).toAbsolutePath().normalize();
        this.tessdata = Files.isDirectory(dir) ? dir : null;
        if (tessdata == null) {
            log.warn("Папка с моделями Tesseract не найдена: {}. Будут использованы модели из установленной программы.", dir);
        }

        Optional<Path> exe = engine.equals("tess4j") ? Optional.empty() : TesseractCliRunner.find(config.tesseractPath());
        this.cli = exe.map(TesseractCliRunner::new).orElse(null);
        if (cli != null) {
            log.info("OCR: используется программа {}", cli.executable());
        } else if (engine.equals("cli")) {
            log.warn("OCR: app.ocr.engine=cli, но программа tesseract не найдена. Укажите app.ocr.tesseract-path.");
        } else {
            log.info("OCR: программа tesseract не найдена, используется библиотека Tess4J");
        }
    }

    @Override
    public String recognize(BufferedImage image) throws OcrException {
        if (!config.enabled()) {
            throw new OcrException("OCR отключён в настройках (app.ocr.enabled=false)", null);
        }
        BufferedImage prepared = preprocessor.prepare(image);

        OcrException cliError = null;
        if (cli != null) {
            try {
                return cli.recognize(prepared, config.language(), tessdataFor(config.language()));
            } catch (OcrException e) {
                cliError = e;
                log.warn("OCR через программу не удался: {}", e.getMessage());
            }
        }
        if (engine.equals("cli")) {
            throw cliError != null ? cliError
                    : new OcrException("Программа tesseract не найдена. Укажите путь в app.ocr.tesseract-path", null);
        }
        try {
            return recognizeWithTess4j(prepared);
        } catch (OcrException e) {
            // показываем пользователю первую, более понятную ошибку
            throw cliError != null ? cliError : e;
        }
    }

    private String recognizeWithTess4j(BufferedImage prepared) throws OcrException {
        ITesseract tesseract = new Tesseract();
        if (tessdata != null) {
            tesseract.setDatapath(tessdata.toString());
        }
        tesseract.setLanguage(config.language());
        tesseract.setPageSegMode(4); // один столбец текста переменного размера — типично для чека
        tesseract.setVariable("preserve_interword_spaces", "1");
        tesseract.setVariable("user_defined_dpi", "300");
        try {
            return tesseract.doOCR(prepared);
        } catch (LinkageError e) {
            // UnsatisfiedLinkError — нативная библиотека не найдена или заблокирована (Smart App Control)
            log.debug("Tess4J не загрузился", e);
            throw new OcrException("Tesseract OCR недоступен (" + firstLine(e.getMessage()) + "). "
                    + "Установите программу Tesseract — см. README, раздел «Tesseract на вашей системе»", e);
        } catch (Exception e) {
            throw new OcrException("Ошибка OCR: " + firstLine(e.getMessage()), e);
        }
    }

    /** Папка tessdata проекта, если в ней есть все нужные языки; иначе null — модели самой программы. */
    private Path tessdataFor(String language) {
        if (tessdata == null) {
            return null;
        }
        boolean all = Arrays.stream(language.split("\\+"))
                .allMatch(lang -> Files.isRegularFile(tessdata.resolve(lang.trim() + ".traineddata")));
        return all ? tessdata : null;
    }

    private static String firstLine(String s) {
        if (s == null) {
            return "";
        }
        String line = s.lines().findFirst().orElse("").trim();
        return line.length() > 200 ? line.substring(0, 200) : line;
    }

    /** На macOS Homebrew ставит библиотеки в нестандартные папки — подсказываем JNA, где искать. */
    private static void addMacLibraryPath() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (!os.contains("mac")) {
            return;
        }
        String current = System.getProperty("jna.library.path", "");
        StringBuilder sb = new StringBuilder(current);
        for (String dir : new String[]{"/opt/homebrew/lib", "/usr/local/lib"}) {
            if (Files.isDirectory(Path.of(dir)) && !current.contains(dir)) {
                if (!sb.isEmpty()) {
                    sb.append(File.pathSeparator);
                }
                sb.append(dir);
            }
        }
        System.setProperty("jna.library.path", sb.toString());
    }
}