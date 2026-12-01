package ai.cortex.backend.ingestion;

import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

/**
 * Extracts text from images and screenshots using Tess4J (Tesseract OCR).
 */
@Component
public class TesseractOcrExtractor {

    private final String datapath;
    private final String language;

    public TesseractOcrExtractor(
            @Value("${ingestion.tesseract.datapath:C:/Program Files/Tesseract-OCR/tessdata}") String datapath,
            @Value("${ingestion.tesseract.language:eng}") String language) {
        this.datapath = datapath;
        this.language = language;
    }

    public String extract(byte[] bytes) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null) {
                throw new IllegalArgumentException("Unsupported or unreadable image format");
            }
            ITesseract tesseract = createTesseract();
            String text = tesseract.doOCR(image);
            return text != null ? text.trim() : "";
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to perform OCR on image: " + ex.getMessage(), ex);
        }
    }

    protected ITesseract createTesseract() {
        Tesseract tesseract = new Tesseract();
        if (datapath != null && !datapath.isBlank()) {
            tesseract.setDatapath(datapath);
        }
        if (language != null && !language.isBlank()) {
            tesseract.setLanguage(language);
        }
        return tesseract;
    }
}
