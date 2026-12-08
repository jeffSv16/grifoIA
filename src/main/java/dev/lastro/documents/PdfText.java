package dev.lastro.documents;

import dev.lastro.web.BadUpload;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.IOException;

public final class PdfText {

    private PdfText() {
    }

    public static String extract(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw new BadUpload("O arquivo está vazio.");
        }
        try (PDDocument document = Loader.loadPDF(bytes)) {
            return new PDFTextStripper().getText(document);
        } catch (IOException exception) {
            throw new BadUpload("Não consegui ler esse PDF.");
        }
    }
}
