package ai.cortex.backend.ingestion;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;

/**
 * Transcribes audio uploads using the Groq Whisper REST API.
 */
@Component
public class WhisperTranscriber {

    private static final String GROQ_BASE_URL = "https://api.groq.com/openai/v1";
    private static final Duration API_TIMEOUT = Duration.ofSeconds(60);

    private final WebClient webClient;
    private final String groqApiKey;
    private final String whisperModel;

    public WhisperTranscriber(
            WebClient.Builder webClientBuilder,
            @Value("${ai.groq.api-key:}") String groqApiKey,
            @Value("${ai.groq.whisper-model:whisper-large-v3-turbo}") String whisperModel) {
        this.webClient = webClientBuilder.baseUrl(GROQ_BASE_URL).build();
        this.groqApiKey = groqApiKey;
        this.whisperModel = whisperModel;
    }

    public String transcribe(byte[] bytes, String filename, String contentType) {
        if (groqApiKey == null || groqApiKey.isBlank()) {
            throw new IllegalStateException("Groq API key (ai.groq.api-key) is not configured for audio transcription");
        }

        String safeFilename = (filename != null && !filename.isBlank()) ? filename : "audio.mp3";
        MediaType partMediaType = parseMediaTypeOrDefault(contentType);

        ByteArrayResource fileResource = new ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return safeFilename;
            }
        };

        MultipartBodyBuilder bodyBuilder = new MultipartBodyBuilder();
        bodyBuilder.part("file", fileResource).contentType(partMediaType);
        bodyBuilder.part("model", whisperModel);

        WhisperResponse response = webClient.post()
                .uri("/audio/transcriptions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + groqApiKey)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData(bodyBuilder.build()))
                .retrieve()
                .bodyToMono(WhisperResponse.class)
                .block(API_TIMEOUT);

        if (response == null || response.text() == null) {
            throw new IllegalStateException("Whisper transcription returned an empty response");
        }
        return response.text().trim();
    }

    private static MediaType parseMediaTypeOrDefault(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        try {
            return MediaType.parseMediaType(contentType);
        } catch (Exception ex) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }

    private record WhisperResponse(String text) {}
}
