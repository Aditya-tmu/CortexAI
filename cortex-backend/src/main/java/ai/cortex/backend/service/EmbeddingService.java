package ai.cortex.backend.service;

import ai.cortex.backend.entity.Note;
import ai.cortex.backend.repository.NoteChunkRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class EmbeddingService {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingService.class);

    // ~500 tokens (~380 words) with ~50-token (~40-word) overlap
    static final int CHUNK_TARGET_WORDS = 380;
    static final int CHUNK_OVERLAP_WORDS = 40;
    private static final int MAX_WORD_LENGTH = 2000;
    private static final Duration API_TIMEOUT = Duration.ofSeconds(20);
    private static final String GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta";

    private final NoteChunkRepository noteChunkRepository;
    private final WebClient webClient;
    private final String geminiApiKey;
    private final String embeddingModel;
    private final int embeddingDimensions;

    public EmbeddingService(
            NoteChunkRepository noteChunkRepository,
            WebClient.Builder webClientBuilder,
            @Value("${ai.gemini.api-key:}") String geminiApiKey,
            @Value("${ai.gemini.embedding-model:models/gemini-embedding-001}") String embeddingModel,
            @Value("${ai.gemini.embedding-dimensions:768}") int embeddingDimensions) {
        this.noteChunkRepository = noteChunkRepository;
        this.webClient = webClientBuilder.baseUrl(GEMINI_BASE_URL).build();
        this.geminiApiKey = geminiApiKey;
        this.embeddingModel = normalizeModelName(embeddingModel);
        this.embeddingDimensions = embeddingDimensions;
    }

    public List<String> chunkText(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }

        List<String> words = tokenizeWords(text);
        if (words.isEmpty()) {
            return List.of();
        }

        if (words.size() <= CHUNK_TARGET_WORDS) {
            return List.of(String.join(" ", words));
        }

        List<String> chunks = new ArrayList<>();
        int step = Math.max(1, CHUNK_TARGET_WORDS - CHUNK_OVERLAP_WORDS);
        for (int start = 0; start < words.size(); start += step) {
            int end = Math.min(start + CHUNK_TARGET_WORDS, words.size());
            chunks.add(String.join(" ", words.subList(start, end)));
            if (end == words.size()) {
                break;
            }
        }
        return chunks;
    }

    public float[] embedText(String text) {
        if (geminiApiKey == null || geminiApiKey.isBlank()) {
            throw new IllegalStateException("Gemini API key (ai.gemini.api-key) is not configured");
        }

        Map<String, Object> requestBody = embeddingDimensions > 0
                ? Map.of(
                        "model", embeddingModel,
                        "content", Map.of("parts", List.of(Map.of("text", text))),
                        "outputDimensionality", embeddingDimensions
                )
                : Map.of(
                        "model", embeddingModel,
                        "content", Map.of("parts", List.of(Map.of("text", text)))
                );

        GeminiEmbedResponse response = webClient.post()
                .uri("/" + embeddingModel + ":embedContent")
                .header("x-goog-api-key", geminiApiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(GeminiEmbedResponse.class)
                .block(API_TIMEOUT);

        if (response == null || response.embedding() == null || response.embedding().values() == null
                || response.embedding().values().length == 0) {
            throw new IllegalStateException("Gemini embedding response was empty");
        }
        return response.embedding().values();
    }

    @Transactional
    public int embedAndStoreChunks(Note note) {
        List<String> chunks = chunkText(note.getContent());
        for (int i = 0; i < chunks.size(); i++) {
            String chunkText = chunks.get(i);
            UUID chunkId = UUID.randomUUID();
            String vectorLiteral = null;

            try {
                float[] embedding = embedText(chunkText);
                vectorLiteral = toVectorLiteral(embedding);
            } catch (Exception ex) {
                log.warn("Failed to generate embedding for note {} chunk {}: {}",
                        note.getId(), i, ex.getMessage());
            }

            if (vectorLiteral != null) {
                noteChunkRepository.insertChunkWithEmbedding(chunkId, note.getId(), i, chunkText, vectorLiteral);
            } else {
                noteChunkRepository.insertChunkWithoutEmbedding(chunkId, note.getId(), i, chunkText);
            }
        }
        return chunks.size();
    }

    public String toVectorLiteral(float[] embedding) {
        StringBuilder sb = new StringBuilder(embedding.length * 10 + 2);
        sb.append('[');
        for (int i = 0; i < embedding.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(embedding[i]);
        }
        sb.append(']');
        return sb.toString();
    }

    private List<String> tokenizeWords(String text) {
        String[] rawWords = text.trim().split("\\s+");
        List<String> words = new ArrayList<>(rawWords.length);
        for (String raw : rawWords) {
            if (raw.isEmpty()) {
                continue;
            }
            if (raw.length() <= MAX_WORD_LENGTH) {
                words.add(raw);
            } else {
                for (int i = 0; i < raw.length(); i += MAX_WORD_LENGTH) {
                    words.add(raw.substring(i, Math.min(i + MAX_WORD_LENGTH, raw.length())));
                }
            }
        }
        return words;
    }

    private static String normalizeModelName(String model) {
        if (model == null || model.isBlank()) {
            return "models/gemini-embedding-001";
        }
        return model.startsWith("models/") ? model : "models/" + model;
    }

    private record GeminiEmbedResponse(GeminiEmbedding embedding) {}

    private record GeminiEmbedding(float[] values) {}
}
