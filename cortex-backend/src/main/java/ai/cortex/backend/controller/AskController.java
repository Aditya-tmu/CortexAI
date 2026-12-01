package ai.cortex.backend.controller;

import ai.cortex.backend.dto.AskRequest;
import ai.cortex.backend.dto.AskResponse;
import ai.cortex.backend.dto.ConversationSummary;
import ai.cortex.backend.security.SecurityUtils;
import ai.cortex.backend.service.RagService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/ask")
public class AskController {

    private final RagService ragService;

    public AskController(RagService ragService) {
        this.ragService = ragService;
    }

    @PostMapping
    public ResponseEntity<AskResponse> ask(@Valid @RequestBody AskRequest request) {
        UUID userId = SecurityUtils.currentUserId();
        return ResponseEntity.ok(ragService.ask(userId, request.question()));
    }

    @GetMapping("/history")
    public ResponseEntity<List<ConversationSummary>> history(
            @RequestParam(name = "limit", defaultValue = "20") int limit) {
        UUID userId = SecurityUtils.currentUserId();
        return ResponseEntity.ok(ragService.getHistory(userId, Math.max(1, Math.min(limit, 50))));
    }
}
