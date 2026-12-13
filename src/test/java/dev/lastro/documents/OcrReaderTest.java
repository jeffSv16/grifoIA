package dev.lastro.documents;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class OcrReaderTest {

    @Test
    @EnabledIf("tesseractReady")
    void readsPrintedWordsFromAnImage() {
        BufferedImage image = textImage("PRAZO TRINTA DIAS");
        String text = new OcrReader("", "eng").read(image).toUpperCase();

        assertThat(text).contains("PRAZO");
        assertThat(text).contains("TRINTA");
        assertThat(text).contains("DIAS");
    }

    static boolean tesseractReady() {
        return Files.isDirectory(Path.of("/usr/share/tesseract-ocr/5/tessdata"))
                || Files.isDirectory(Path.of("/usr/share/tessdata"));
    }

    private static BufferedImage textImage(String text) {
        BufferedImage image = new BufferedImage(900, 200, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
        graphics.setColor(Color.BLACK);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 48));
        graphics.drawString(text, 40, 120);
        graphics.dispose();
        return image;
    }
}
