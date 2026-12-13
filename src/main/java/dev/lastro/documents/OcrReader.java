package dev.lastro.documents;

import dev.lastro.web.BadUpload;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class OcrReader {

    private final String dataPath;
    private final String language;

    public OcrReader(
            @Value("${lastro.ocr.datapath:}") String dataPath,
            @Value("${lastro.ocr.language:por+eng}") String language
    ) {
        this.dataPath = dataPath == null ? "" : dataPath.trim();
        this.language = language == null || language.isBlank() ? "por+eng" : language.trim();
    }

    public String read(BufferedImage image) {
        if (image == null) {
            throw new BadUpload("A imagem está vazia.");
        }
        try {
            String text = tesseract().doOCR(image);
            if (text == null || text.isBlank()) {
                throw new BadUpload("Não achei texto legível nessa imagem.");
            }
            return text.trim();
        } catch (BadUpload exception) {
            throw exception;
        } catch (TesseractException | UnsatisfiedLinkError | NoClassDefFoundError exception) {
            throw new BadUpload(
                    "Não consegui usar o OCR. Confira se o Tesseract está instalado (por+eng)."
            );
        } catch (RuntimeException exception) {
            throw new BadUpload("Não consegui ler o texto dessa imagem.");
        }
    }

    private Tesseract tesseract() {
        Tesseract engine = new Tesseract();
        engine.setLanguage(language);
        Path path = resolveDataPath();
        if (path != null) {
            engine.setDatapath(path.toString());
        }
        return engine;
    }

    private Path resolveDataPath() {
        if (!dataPath.isEmpty()) {
            Path configured = Path.of(dataPath);
            if (Files.isDirectory(configured)) {
                return configured;
            }
        }
        for (String candidate : new String[]{
                "/usr/share/tesseract-ocr/5/tessdata",
                "/usr/share/tesseract-ocr/4.00/tessdata",
                "/usr/share/tessdata"
        }) {
            Path path = Path.of(candidate);
            if (Files.isDirectory(path)) {
                return path;
            }
        }
        return null;
    }
}
