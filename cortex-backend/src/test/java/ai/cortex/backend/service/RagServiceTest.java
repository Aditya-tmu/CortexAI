package ai.cortex.backend.service;

import ai.cortex.backend.dto.AskResponse;
import ai.cortex.backend.dto.SearchResult;
import ai.cortex.backend.entity.Conversation;
import ai.cortex.backend.entity.User;
import ai.cortex.backend.repository.ConversationRepository;
import ai.cortex.backend.repository.NoteRepository;
import ai.cortex.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RagServiceTest {

    @Mock
    private SearchService searchService;
    @Mock
    private ConversationRepository conversationRepository;
    @Mock
    private NoteRepository noteRepository;
    @Mock
    private UserRepository userRepository;

    @Test
    void askUsesGeminiSavesConversationAndDeduplicatesSources() {
        UUID userId = UUID.randomUUID();
        UUID note1 = UUID.randomUUID();
        UUID note2 = UUID.randomUUID();
        UUID convId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        when(searchService.search(userId, "What does Cortex use?", 6)).thenReturn(List.of(
                new SearchResult(note1, "Architecture", UUID.randomUUID(), 0, "Cortex uses Spring Boot.", 0.92),
                new SearchResult(note1, "Architecture", UUID.randomUUID(), 1, "And pgvector on Supabase.", 0.88),
                new SearchResult(note2, "Stack", UUID.randomUUID(), 0, "React frontend.", 0.80)
        ));

        when(conversationRepository.save(any(Conversation.class))).thenAnswer(inv -> {
            Conversation c = inv.getArgument(0);
            c.setId(convId);
            return c;
        });

        ExchangeFunction exchange = request -> {
            assertThat(request.url().toString())
                    .isEqualTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent");
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .body("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Cortex uses Spring Boot, pgvector, and React.\"}]}}]}")
                    .build());
        };

        RagService service = new RagService(
                searchService, conversationRepository, noteRepository, userRepository,
                WebClient.builder().exchangeFunction(exchange),
                "gem-key", "gemini-3.8-flash", "groq-key", "openai/gpt-oss-120b");

        AskResponse response = service.ask(userId, "What does Cortex use?");

        assertThat(response.conversationId()).isEqualTo(convId);
        assertThat(response.provider()).isEqualTo("gemini");
        assertThat(response.answer()).isEqualTo("Cortex uses Spring Boot, pgvector, and React.");
        assertThat(response.sources()).hasSize(2);
        assertThat(response.sources().get(0).id()).isEqualTo(note1);
        assertThat(response.sources().get(1).id()).isEqualTo(note2);

        ArgumentCaptor<Conversation> captor = ArgumentCaptor.forClass(Conversation.class);
        verify(conversationRepository).save(captor.capture());
        assertThat(captor.getValue().getSourceNoteIds()).containsExactly(note1, note2);
    }

    @Test
    void askFallsBackToGroqWhenGeminiFails() {
        UUID userId = UUID.randomUUID();
        UUID noteId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        when(searchService.search(userId, "What is Cortex?", 6)).thenReturn(List.of(
                new SearchResult(noteId, "Intro", UUID.randomUUID(), 0, "A personal semantic knowledge platform.", 0.9)
        ));
        when(conversationRepository.save(any(Conversation.class))).thenAnswer(inv -> {
            Conversation c = inv.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });

        ExchangeFunction exchange = request -> {
            String url = request.url().toString();
            if (url.contains("generativelanguage.googleapis.com")) {
                return Mono.just(ClientResponse.create(HttpStatus.TOO_MANY_REQUESTS).build());
            }
            assertThat(url).isEqualTo("https://api.groq.com/openai/v1/chat/completions");
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .body("{\"choices\":[{\"message\":{\"content\":\"A personal semantic knowledge platform.\"}}]}")
                    .build());
        };

        RagService service = new RagService(
                searchService, conversationRepository, noteRepository, userRepository,
                WebClient.builder().exchangeFunction(exchange),
                "gem-key", "gemini-3.8-flash", "groq-key", "openai/gpt-oss-120b");

        AskResponse response = service.ask(userId, "What is Cortex?");

        assertThat(response.provider()).isEqualTo("groq");
        assertThat(response.answer()).isEqualTo("A personal semantic knowledge platform.");
    }

    @Test
    void askHandlesEmptyRetrievalWithoutCallingLlm() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(searchService.search(userId, "Unknown topic?", 6)).thenReturn(List.of());
        when(conversationRepository.save(any(Conversation.class))).thenAnswer(inv -> {
            Conversation c = inv.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });

        ExchangeFunction exchange = request -> {
            throw new AssertionError("LLM should not be called when no chunks exist");
        };

        RagService service = new RagService(
                searchService, conversationRepository, noteRepository, userRepository,
                WebClient.builder().exchangeFunction(exchange),
                "gem-key", "gemini-3.8-flash", "groq-key", "openai/gpt-oss-120b");

        AskResponse response = service.ask(userId, "Unknown topic?");

        assertThat(response.provider()).isEqualTo("none");
        assertThat(response.sources()).isEmpty();
        assertThat(response.answer()).contains("could not find");
    }

    @Test
    void askThrowsServiceUnavailableWhenBothProvidersFail() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(searchService.search(userId, "Question?", 6)).thenReturn(List.of(
                new SearchResult(UUID.randomUUID(), "Note", UUID.randomUUID(), 0, "Some text", 0.85)
        ));

        ExchangeFunction exchange = request ->
                Mono.just(ClientResponse.create(HttpStatus.SERVICE_UNAVAILABLE).build());

        RagService service = new RagService(
                searchService, conversationRepository, noteRepository, userRepository,
                WebClient.builder().exchangeFunction(exchange),
                "gem-key", "gemini-3.8-flash", "groq-key", "openai/gpt-oss-120b");

        assertThatThrownBy(() -> service.ask(userId, "Question?"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
        verifyNoInteractions(conversationRepository);
    }
}
