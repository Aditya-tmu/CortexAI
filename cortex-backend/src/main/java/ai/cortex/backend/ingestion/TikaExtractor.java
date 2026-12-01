package ai.cortex.backend.ingestion;

import org.apache.tika.metadata.Metadata;
import org.apache.tika.metadata.TikaCoreProperties;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

/**
 * Extracts plain text from PDF and document uploads using Apache Tika.
 */
@Component
public class TikaExtractor {

    public String extract(byte[] bytes, String filename) {
        try (InputStream stream = new ByteArrayInputStream(bytes)) {
            AutoDetectParser parser = new AutoDetectParser();
            BodyContentHandler handler = new BodyContentHandler(-1);
            Metadata metadata = new Metadata();
            if (filename != null && !filename.isBlank()) {
                metadata.set(TikaCoreProperties.RESOURCE_NAME_KEY, filename);
            }
            parser.parse(stream, handler, metadata, new ParseContext());
            return handler.toString().trim();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to extract text from document: " + ex.getMessage(), ex);
        }
    }
}
