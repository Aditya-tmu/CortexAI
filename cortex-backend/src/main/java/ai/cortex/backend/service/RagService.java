package ai.cortex.backend.service;

import ai.cortex.backend.dto.AskResponse;
import ai.cortex.backend.dto.ConversationSummary;
import ai.cortex.backend.dto.SearchResult;
import ai.cortex.backend.dto.SourceNoteRef;
import ai.cortex.backend.entity.Conversation;
import ai.cortex.backend.entity.Note;
import ai.cortex.backend.entity.User;
import ai.cortex.backend.repository.ConversationRepository;
import ai.cortex.backend.repository.NoteRepository;
import ai.cortex.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class RagService {

    private static final Logger log = LoggerFactory.getLogger(RagService.class);

    static final int TOP_K = 6;
    static final String SYSTEM_INSTRUCTION =
            "Answer using only the provided context from the user's notes. "
                    + "If the context does not contain the answer, say so honestly.";

    private static final Duration API_TIMEOUT = Duration.ofSeconds(30);
    private static final String GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta";
    private static final String GROQ_BASE_URL = "https://api.groq.com/openai/v1";

    private final SearchService searchService;
    private final ConversationRepository conversationRepository;
    private final NoteRepository noteRepository;
    private final UserRepository userRepository;
    private final WebClient geminiWebClient;
    private final WebClient groqWebClient;
    private final String geminiApiKey;
    private final String geminiChatModel;
    private final String groqApiKey;
    private final String groqChatModel;

    public RagService(
            SearchService searchService,
            ConversationRepository conversationRepository,
            NoteRepository noteRepository,
            UserRepository userRepository,
            WebClient.Builder webClientBuilder,
            @Value("${ai.gemini.api-key:}") String geminiApiKey,
            @Value("${ai.gemini.chat-model:gemini-3.8-flash}") String geminiChatModel,
            @Value("${ai.groq.api-key:}") String groqApiKey,
            @Value("${ai.groq.chat-model:openai/gpt-oss-120b}") String groqChatModel) {
        this.searchService = searchService;
        this.conversationRepository = conversationRepository;
        this.noteRepository = noteRepository;
        this.userRepository = userRepository;
        this.geminiWebClient = webClientBuilder.baseUrl(GEMINI_BASE_URL).build();
        this.groqWebClient = webClientBuilder.baseUrl(GROQ_BASE_URL).build();
        this.geminiApiKey = geminiApiKey;
        this.geminiChatModel = normalizeGeminiModel(geminiChatModel);
        this.groqApiKey = groqApiKey;
        this.groqChatModel = groqChatModel;
    }

    public AskResponse ask(UUID userId, String question) {
        if (question == null || question.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Question must not be blank");
        }

        String trimmedQuestion = question.trim();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        List<SearchResult> chunks = searchService.search(userId, trimmedQuestion, TOP_K);
        if (chunks.isEmpty()) {
            String noContextAnswer = "I could not find any relevant information in your notes to answer that question.";
            Conversation saved = saveConversation(user, trimmedQuestion, noContextAnswer, List.of());
            return new AskResponse(saved.getId(), trimmedQuestion, noContextAnswer, List.of(), "none");
        }

        String userPrompt = buildUserPrompt(trimmedQuestion, chunks);
        LlmResult llmResult = generateAnswerWithFallback(userPrompt);
        List<SourceNoteRef> sources = extractDistinctSources(chunks);

        Conversation saved = saveConversation(user, trimmedQuestion, llmResult.answer(), sources);
        return new AskResponse(
                saved.getId(),
                trimmedQuestion,
                llmResult.answer(),
                sources,
                llmResult.provider()
        );
    }

    @Transactional(readOnly = true)
    public List<ConversationSummary> getHistory(UUID userId, int limit) {
        List<Conversation> all = conversationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<Conversation> slice = limit > 0 && all.size() > limit ? all.subList(0, limit) : all;
        if (slice.isEmpty()) {
            return List.of();
        }

        Set<UUID> noteIds = new HashSet<>();
        for (Conversation c : slice) {
            if (c.getSourceNoteIds() != null) {
                noteIds.addAll(Arrays.asList(c.getSourceNoteIds()));
            }
        }

        Map<UUID, String> titlesById = new HashMap<>();
        if (!noteIds.isEmpty()) {
            for (Note note : noteRepository.findAllById(noteIds)) {
                titlesById.put(note.getId(), note.getTitle());
            }
        }

        return slice.stream()
                .map(c -> {
                    List<SourceNoteRef> refs = c.getSourceNoteIds() == null
                            ? List.of()
                            : Arrays.stream(c.getSourceNoteIds())
                                    .map(id -> new SourceNoteRef(id, titlesById.getOrDefault(id, "Deleted Note")))
                                    .toList();
                    return new ConversationSummary(c.getId(), c.getQuestion(), c.getAnswer(), refs, c.getCreatedAt());
                })
                .toList();
    }

    String buildUserPrompt(String question, List<SearchResult> chunks) {
        StringBuilder sb = new StringBuilder();
        sb.append("Context from the user's notes:\n\n");
        for (int i = 0; i < chunks.size(); i++) {
            SearchResult chunk = chunks.get(i);
            String title = (chunk.noteTitle() != null && !chunk.noteTitle().isBlank())
                    ? chunk.noteTitle()
                    : "Untitled Note";
            sb.append("[Source ").append(i + 1).append(": ").append(title).append("]\n");
            sb.append(chunk.chunkText()).append("\n\n");
        }
        sb.append("Question: ").append(question);
        return sb.toString();
    }

    private LlmResult generateAnswerWithFallback(String userPrompt) {
        try {
            String answer = callGemini(userPrompt);
            return new LlmResult(answer, "gemini");
        } catch (Exception geminiEx) {
            log.warn("Gemini chat call failed ({}), falling back to Groq", geminiEx.getMessage());
            try {
                String answer = callGroq(userPrompt);
                return new LlmResult(answer, "groq");
            } catch (Exception groqEx) {
                log.error("Groq fallback chat call also failed: {}", groqEx.getMessage());
                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Failed to generate answer from both Gemini and Groq");
            }
        }
    }

    private String callGemini(String userPrompt) {
        if (geminiApiKey == null || geminiApiKey.isBlank()) {
            throw new IllegalStateException("Gemini API key is not configured");
        }

        Map<String, Object> body = Map.of(
                "system_instruction", Map.of("parts", List.of(Map.of("text", SYSTEM_INSTRUCTION))),
                "contents", List.of(Map.of(
                        "role", "user",
                        "parts", List.of(Map.of("text", userPrompt))
                ))
        );

        GeminiGenerateResponse response = geminiWebClient.post()
                .uri("/" + geminiChatModel + ":generateContent")
                .header("x-goog-api-key", geminiApiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(GeminiGenerateResponse.class)
                .block(API_TIMEOUT);

        if (response == null || response.candidates() == null || response.candidates().isEmpty()) {
            throw new IllegalStateException("Gemini returned no candidates");
        }
        GeminiContent content = response.candidates().get(0).content();
        if (content == null || content.parts() == null || content.parts().isEmpty()
                || content.parts().get(0).text() == null || content.parts().get(0).text().isBlank()) {
            throw new IllegalStateException("Gemini returned an empty answer");
        }
        return content.parts().get(0).text().trim();
    }

    private String callGroq(String userPrompt) {
        if (groqApiKey == null || groqApiKey.isBlank()) {
            throw new IllegalStateException("Groq API key is not configured");
        }

        Map<String, Object> body = Map.of(
                "model", groqChatModel,
                "messages", List.of(
                        Map.of("role", "system", "content", SYSTEM_INSTRUCTION),
                        Map.of("role", "user", "content", userPrompt)
                )
        );

        GroqChatResponse response = groqWebClient.post()
                .uri("/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + groqApiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(GroqChatResponse.class)
                .block(API_TIMEOUT);

        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            throw new IllegalStateException("Groq returned no choices");
        }
        GroqMessage message = response.choices().get(0).message();
        if (message == null || message.content() == null || message.content().isBlank()) {
            throw new IllegalStateException("Groq returned an empty answer");
        }
        return message.content().trim();
    }

    private List<SourceNoteRef> extractDistinctSources(List<SearchResult> chunks) {
        Map<UUID, String> byId = new LinkedHashMap<>();
        for (SearchResult chunk : chunks) {
            if (chunk.noteId() != null) {
                byId.putIfAbsent(chunk.noteId(), chunk.noteTitle());
            }
        }
        return byId.entrySet().stream()
                .map(entry -> new SourceNoteRef(entry.getKey(), entry.getValue()))
                .toList();
    }

    private Conversation saveConversation(
            User user, String question, String answer, List<SourceNoteRef> sources) {
        Conversation conversation = new Conversation();
        conversation.setUser(user);
        conversation.setQuestion(question);
        conversation.setAnswer(answer);
        conversation.setSourceNoteIds(sources.stream().map(SourceNoteRef::id).toArray(UUID[]::new));
        return conversationRepository.save(conversation);
    }

    private static String normalizeGeminiModel(String model) {
        if (model == null || model.isBlank()) {
            return "models/gemini-3.8-flash";
        }
        return model.startsWith("models/") ? model : "models/" + model;
    }

    private record LlmResult(String answer, String provider) {}

    private record GeminiGenerateResponse(List<GeminiCandidate> candidates) {}

    private record GeminiCandidate(GeminiContent content) {}

    private record GeminiContent(List<GeminiPart> parts) {}

    private record GeminiPart(String text) {}

    private record GroqChatResponse(List<GroqChoice> choices) {}

    private record GroqChoice(GroqMessage message) {}

    private record GroqMessage(String content) {}
}
