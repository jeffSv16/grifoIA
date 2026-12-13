package dev.lastro.documents;

import dev.lastro.web.BadUpload;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    static final int MAX_TEXT = 200_000;

    private final Library library;
    private final OcrReader ocr;

    public DocumentController(Library library, OcrReader ocr) {
        this.library = library;
        this.ocr = ocr;
    }

    @PostMapping(path = "/text", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<StoredDocument> addText(@Valid @RequestBody TextRequest request) {
        ensureLimit(request.text());
        StoredDocument document = library.add(request.title().trim(), "texto", request.text());
        return ResponseEntity.status(201).body(document);
    }

    @PostMapping(path = "/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<StoredDocument> addFile(@RequestPart("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new BadUpload("O arquivo está vazio.");
        }
        String filename = file.getOriginalFilename() == null ? "documento" : file.getOriginalFilename();
        String text = read(file, filename);
        ensureLimit(text);
        StoredDocument document = library.add(titleOf(filename), filename, text);
        return ResponseEntity.status(201).body(document);
    }

    @GetMapping
    public List<StoredDocument> list() {
        return library.list();
    }

    @GetMapping("/{id}")
    public DocumentDetail find(@PathVariable String id) {
        StoredDocument document = library.find(id).orElseThrow(() -> new MissingDocument(id));
        List<ChunkView> chunks = library.chunksOf(id).stream()
                .map(chunk -> new ChunkView(chunk.id(), chunk.position(), chunk.text()))
                .toList();
        return new DocumentDetail(document, chunks);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        if (!library.remove(id)) {
            throw new MissingDocument(id);
        }
        return ResponseEntity.noContent().build();
    }

    private static void ensureLimit(String text) {
        if (text.length() > MAX_TEXT) {
            throw new BadUpload("O texto passa de " + MAX_TEXT + " caracteres.");
        }
    }

    private String read(MultipartFile file, String filename) {
        String lower = filename.toLowerCase(Locale.ROOT);
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        try {
            byte[] bytes = file.getBytes();
            if (lower.endsWith(".pdf") || contentType.contains("pdf")) {
                return PdfText.extract(bytes, ocr);
            }
            if (isImage(lower, contentType)) {
                return ImageText.extract(bytes, ocr);
            }
            if (lower.endsWith(".txt") || lower.endsWith(".md") || contentType.startsWith("text/")) {
                return new String(bytes, StandardCharsets.UTF_8);
            }
        } catch (BadUpload exception) {
            throw exception;
        } catch (IOException exception) {
            throw new BadUpload("Não consegui ler esse arquivo.");
        } catch (RuntimeException exception) {
            throw new BadUpload("Não consegui processar esse arquivo.");
        }
        throw new BadUpload("Envie um PDF, uma imagem ou um arquivo de texto.");
    }

    private static boolean isImage(String filename, String contentType) {
        return lowerEnds(filename, ".png", ".jpg", ".jpeg", ".webp", ".gif", ".tif", ".tiff", ".bmp")
                || contentType.startsWith("image/");
    }

    private static boolean lowerEnds(String value, String... suffixes) {
        for (String suffix : suffixes) {
            if (value.endsWith(suffix)) {
                return true;
            }
        }
        return false;
    }

    private static String titleOf(String filename) {
        int slash = Math.max(filename.lastIndexOf('/'), filename.lastIndexOf('\\'));
        String base = slash >= 0 ? filename.substring(slash + 1) : filename;
        int dot = base.lastIndexOf('.');
        String title = dot > 0 ? base.substring(0, dot) : base;
        title = title.trim();
        return title.isEmpty() ? "documento" : title;
    }

    public record TextRequest(
            @NotBlank @Size(max = 180) String title,
            @NotBlank @Size(max = MAX_TEXT) String text
    ) {
    }

    public record ChunkView(String id, int position, String text) {
    }

    public record DocumentDetail(StoredDocument document, List<ChunkView> chunks) {
    }
}
