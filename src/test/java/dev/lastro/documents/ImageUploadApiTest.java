package dev.lastro.documents;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ImageUploadApiTest {

    @Autowired
    private MockMvc mvc;

    @Test
    @EnabledIf("tesseractReady")
    void imageUploadAcceptsAPhotoOfText() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "recibo.png",
                "image/png",
                png("PAGAMENTO EM TRINTA DIAS")
        );

        mvc.perform(multipart("/api/documents/file").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("recibo"))
                .andExpect(jsonPath("$.chunkCount").value(1));
    }

    static boolean tesseractReady() {
        return Files.isDirectory(Path.of("/usr/share/tesseract-ocr/5/tessdata"))
                || Files.isDirectory(Path.of("/usr/share/tessdata"));
    }

    private static byte[] png(String text) throws Exception {
        BufferedImage image = new BufferedImage(1000, 220, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
        graphics.setColor(Color.BLACK);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 42));
        graphics.drawString(text, 40, 130);
        graphics.dispose();
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return output.toByteArray();
        }
    }
}
