package ai.cortex.backend.service;

import ai.cortex.backend.dto.SearchResult;
import ai.cortex.backend.repository.NoteChunkRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearchServiceTest {

    @Mock
    private EmbeddingService embeddingService;
    @Mock
    private NoteChunkRepository noteChunkRepository;

    @InjectMocks
    private SearchService searchService;

    @Test
    void searchEmbedsQueryAndMapsSimilarityResults() {
        UUID userId = UUID.randomUUID();
        UUID noteId = UUID.randomUUID();
        UUID chunkId = UUID.randomUUID();
        float[] vec = new float[]{0.1f, 0.2f};

        when(embeddingService.embedText("vector database")).thenReturn(vec);
        when(embeddingService.toVectorLiteral(vec)).thenReturn("[0.1,0.2]");
        when(noteChunkRepository.searchSimilarChunks(userId, "[0.1,0.2]", 8))
                .thenReturn(Collections.singletonList(
                        new Object[]{noteId, "Cortex Architecture", chunkId, 0, "Supabase pgvector...", 0.91d}));

        List<SearchResult> results = searchService.search(userId, "  vector database ", 8);

        assertThat(results).hasSize(1);
        SearchResult first = results.get(0);
        assertThat(first.noteId()).isEqualTo(noteId);
        assertThat(first.noteTitle()).isEqualTo("Cortex Architecture");
        assertThat(first.chunkId()).isEqualTo(chunkId);
        assertThat(first.chunkIndex()).isEqualTo(0);
        assertThat(first.chunkText()).isEqualTo("Supabase pgvector...");
        assertThat(first.similarity()).isEqualTo(0.91d);
    }

    @Test
    void searchClampsLimitToMax() {
        UUID userId = UUID.randomUUID();
        float[] vec = new float[]{0.5f};

        when(embeddingService.embedText("notes")).thenReturn(vec);
        when(embeddingService.toVectorLiteral(vec)).thenReturn("[0.5]");
        when(noteChunkRepository.searchSimilarChunks(userId, "[0.5]", 50)).thenReturn(List.of());

        List<SearchResult> results = searchService.search(userId, "notes", 200);

        assertThat(results).isEmpty();
        verify(noteChunkRepository).searchSimilarChunks(userId, "[0.5]", 50);
    }

    @Test
    void searchRejectsBlankQuery() {
        UUID userId = UUID.randomUUID();

        assertThatThrownBy(() -> searchService.search(userId, "   ", 8))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void searchReturnsServiceUnavailableWhenEmbeddingFails() {
        UUID userId = UUID.randomUUID();
        when(embeddingService.embedText("test")).thenThrow(new IllegalStateException("API error"));

        assertThatThrownBy(() -> searchService.search(userId, "test", 8))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }
}
