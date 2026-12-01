package ai.cortex.backend.service;

import ai.cortex.backend.dto.SearchResult;
import ai.cortex.backend.repository.NoteChunkRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class SearchService {

    private static final int DEFAULT_LIMIT = 8;
    private static final int MAX_LIMIT = 50;

    private final EmbeddingService embeddingService;
    private final NoteChunkRepository noteChunkRepository;

    public SearchService(EmbeddingService embeddingService, NoteChunkRepository noteChunkRepository) {
        this.embeddingService = embeddingService;
        this.noteChunkRepository = noteChunkRepository;
    }

    @Transactional(readOnly = true)
    public List<SearchResult> search(UUID userId, String query, int limit) {
        if (query == null || query.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'q' must not be blank");
        }

        int effectiveLimit = limit <= 0 ? DEFAULT_LIMIT : Math.min(limit, MAX_LIMIT);

        float[] queryEmbedding;
        try {
            queryEmbedding = embeddingService.embedText(query.trim());
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Failed to generate embedding for search query: " + ex.getMessage(),
                    ex);
        }

        String vectorLiteral = embeddingService.toVectorLiteral(queryEmbedding);
        List<Object[]> rows = noteChunkRepository.searchSimilarChunks(userId, vectorLiteral, effectiveLimit);

        return rows.stream()
                .map(this::mapRow)
                .toList();
    }

    private SearchResult mapRow(Object[] row) {
        UUID noteId = toUuid(row[0]);
        String noteTitle = row[1] != null ? row[1].toString() : null;
        UUID chunkId = toUuid(row[2]);
        int chunkIndex = row[3] != null ? ((Number) row[3]).intValue() : 0;
        String chunkText = row[4] != null ? row[4].toString() : "";
        double similarity = row[5] != null ? ((Number) row[5]).doubleValue() : 0.0;
        return new SearchResult(noteId, noteTitle, chunkId, chunkIndex, chunkText, similarity);
    }

    private static UUID toUuid(Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        return UUID.fromString(value.toString());
    }
}
