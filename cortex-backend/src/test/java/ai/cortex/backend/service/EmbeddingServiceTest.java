package ai.cortex.backend.service;

import ai.cortex.backend.entity.Note;
import ai.cortex.backend.repository.NoteChunkRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class EmbeddingServiceTest {

    @Mock
    private NoteChunkRepository noteChunkRepository;

    @Test
    void chunkTextSplitsLongTextWithOverlap() {
        EmbeddingService service = new EmbeddingService(
                noteChunkRepository, WebClient.builder(), "test-key", "models/gemini-embedding-001", 768);

        String text = IntStream.range(0, 800)
                .mapToObj(i -> "w" + i)
                .collect(Collectors.joining(" "));

        List<String> chunks = service.chunkText(text);

        // 800 words: [0..380), [340..720), [680..800)
        assertThat(chunks).hasSize(3);
        assertThat(chunks.get(0)).startsWith("w0 ").endsWith(" w379");
        assertThat(chunks.get(1)).startsWith("w340 ").endsWith(" w719");
        assertThat(chunks.get(2)).startsWith("w680 ").endsWith(" w799");
    }

    @Test
    void chunkTextHandlesBlankAndShortText() {
        EmbeddingService service = new EmbeddingService(
                noteChunkRepository, WebClient.builder(), "test-key", "models/gemini-embedding-001", 768);

        assertThat(service.chunkText("   ")).isEmpty();
        assertThat(service.chunkText("Hello   world\nfrom Cortex")).containsExactly("Hello world from Cortex");
    }

    @Test
    void embedAndStoreChunksContinuesWhenOneChunkFails() {
        AtomicInteger callCount = new AtomicInteger();
        ExchangeFunction exchangeFunction = request -> {
            assertThat(request.url().toString())
                    .isEqualTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-embedding-001:embedContent");
            assertThat(request.headers().getFirst("x-goog-api-key")).isEqualTo("test-key");

            int call = callCount.incrementAndGet();
            if (call == 1) {
                return Mono.just(ClientResponse.create(HttpStatus.TOO_MANY_REQUESTS).build());
            }
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .body("{\"embedding\":{\"values\":[0.25,-0.5,0.75]}}")
                    .build());
        };

        EmbeddingService service = new EmbeddingService(
                noteChunkRepository,
                WebClient.builder().exchangeFunction(exchangeFunction),
                "test-key",
                "models/gemini-embedding-001",
                768);

        Note note = new Note();
        note.setId(UUID.randomUUID());
        note.setContent(IntStream.range(0, 420)
                .mapToObj(i -> "word" + i)
                .collect(Collectors.joining(" ")));

        int savedChunks = service.embedAndStoreChunks(note);

        assertThat(savedChunks).isEqualTo(2);
        verify(noteChunkRepository, times(1))
                .insertChunkWithoutEmbedding(any(UUID.class), eq(note.getId()), eq(0), anyString());
        verify(noteChunkRepository, times(1))
                .insertChunkWithEmbedding(any(UUID.class), eq(note.getId()), eq(1), anyString(), eq("[0.25,-0.5,0.75]"));
    }

    @Test
    void toVectorLiteralFormatsFloats() {
        EmbeddingService service = new EmbeddingService(
                noteChunkRepository, WebClient.builder(), "", "gemini-embedding-001", 768);

        assertThat(service.toVectorLiteral(new float[]{0.1f, -0.2f, 0.0f}))
                .isEqualTo("[0.1,-0.2,0.0]");
    }
}
