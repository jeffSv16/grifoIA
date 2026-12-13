package dev.lastro.documents;

import dev.lastro.web.BadUpload;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

public final class ImageText {

    private ImageText() {
    }

    public static String extract(byte[] bytes, OcrReader ocr) {
        if (bytes == null || bytes.length == 0) {
            throw new BadUpload("O arquivo está vazio.");
        }
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null) {
                throw new BadUpload("Não reconheci essa imagem.");
            }
            return ocr.read(image);
        } catch (IOException exception) {
            throw new BadUpload("Não consegui abrir essa imagem.");
        }
    }
}
