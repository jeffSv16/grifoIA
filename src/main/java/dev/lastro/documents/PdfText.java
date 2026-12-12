package dev.lastro.documents;

import dev.lastro.web.BadUpload;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class PdfText {

    private static final int MIN_SELECTABLE = 40;
    private static final int MAX_OCR_PAGES = 20;
    private static final int OCR_DPI = 200;

    private PdfText() {
    }

    public static String extract(byte[] bytes, OcrReader ocr) {
        if (bytes == null || bytes.length == 0) {
            throw new BadUpload("O arquivo está vazio.");
        }
        try (PDDocument document = Loader.loadPDF(bytes)) {
            String selectable = new PDFTextStripper().getText(document);
            if (selectable != null && selectable.trim().length() >= MIN_SELECTABLE) {
                return selectable;
            }
            return ocrPages(document, ocr);
        } catch (BadUpload exception) {
            throw exception;
        } catch (IOException exception) {
            throw new BadUpload("Não consegui ler esse PDF.");
        } catch (RuntimeException exception) {
            throw new BadUpload("Não consegui processar esse PDF.");
        }
    }

    private static String ocrPages(PDDocument document, OcrReader ocr) throws IOException {
        if (document.getNumberOfPages() == 0) {
            throw new BadUpload("O PDF não tem páginas.");
        }
        PDFRenderer renderer = new PDFRenderer(document);
        List<String> pages = new ArrayList<>();
        int limit = Math.min(document.getNumberOfPages(), MAX_OCR_PAGES);
        for (int page = 0; page < limit; page++) {
            BufferedImage image = renderer.renderImageWithDPI(page, OCR_DPI, ImageType.RGB);
            pages.add(ocr.read(image));
        }
        String text = String.join("\n\n", pages).trim();
        if (text.isBlank()) {
            throw new BadUpload("Não achei texto legível nesse PDF.");
        }
        return text;
    }
}
