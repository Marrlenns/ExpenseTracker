package ru.expensetracker.receipt.ocr;

import org.springframework.stereotype.Component;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;

/**
 * Подготовка фото чека для OCR: оттенки серого, масштаб до удобной ширины, лёгкая резкость,
 * растяжение контраста. Tesseract сам выполняет бинаризацию.
 */
@Component
public class ImagePreprocessor {

    private static final int MIN_WIDTH = 1200;
    private static final int MAX_WIDTH = 2500;

    public BufferedImage prepare(BufferedImage source) {
        BufferedImage gray = toGray(scale(source));
        gray = sharpen(gray);
        stretchContrast(gray);
        return gray;
    }

    private BufferedImage scale(BufferedImage src) {
        int w = src.getWidth();
        double k = w < MIN_WIDTH ? (double) MIN_WIDTH / w : (w > MAX_WIDTH ? (double) MAX_WIDTH / w : 1.0);
        if (k == 1.0) {
            return src;
        }
        int nw = (int) (w * k);
        int nh = (int) (src.getHeight() * k);
        BufferedImage out = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(src, 0, 0, nw, nh, null);
        g.dispose();
        return out;
    }

    private BufferedImage toGray(BufferedImage src) {
        BufferedImage gray = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = gray.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, src.getWidth(), src.getHeight());
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return gray;
    }

    private BufferedImage sharpen(BufferedImage src) {
        float[] kernel = {0, -0.25f, 0, -0.25f, 2f, -0.25f, 0, -0.25f, 0};
        BufferedImage dst = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        return new ConvolveOp(new Kernel(3, 3, kernel), ConvolveOp.EDGE_NO_OP, null).filter(src, dst);
    }

    /** Растягивает яркость так, чтобы 1% самых тёмных пикселей стал чёрным, а 1% самых светлых — белым. */
    private void stretchContrast(BufferedImage img) {
        var raster = img.getRaster();
        int w = img.getWidth();
        int h = img.getHeight();
        int[] hist = new int[256];
        int[] px = new int[1];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                hist[raster.getPixel(x, y, px)[0]]++;
            }
        }
        int total = w * h;
        int lo = percentile(hist, total, 0.01);
        int hi = percentile(hist, total, 0.99);
        if (hi - lo < 10) {
            return;
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int v = raster.getPixel(x, y, px)[0];
                px[0] = Math.max(0, Math.min(255, (v - lo) * 255 / (hi - lo)));
                raster.setPixel(x, y, px);
            }
        }
    }

    private static int percentile(int[] hist, int total, double p) {
        long target = (long) (total * p);
        long acc = 0;
        for (int i = 0; i < 256; i++) {
            acc += hist[i];
            if (acc >= target) {
                return i;
            }
        }
        return 255;
    }
}
