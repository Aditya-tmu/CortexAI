package ai.cortex.backend.controller;

import ai.cortex.backend.dto.CreateNoteRequest;
import ai.cortex.backend.dto.NoteResponse;
import ai.cortex.backend.security.SecurityUtils;
import ai.cortex.backend.service.IngestionService;
import ai.cortex.backend.service.NoteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private final NoteService noteService;
    private final IngestionService ingestionService;

    public NoteController(NoteService noteService, IngestionService ingestionService) {
        this.noteService = noteService;
        this.ingestionService = ingestionService;
    }

    @PostMapping
    public ResponseEntity<NoteResponse> createNote(@Valid @RequestBody CreateNoteRequest request) {
        UUID userId = SecurityUtils.currentUserId();
        return ResponseEntity.status(HttpStatus.CREATED).body(noteService.createNote(userId, request));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<NoteResponse> uploadNote(
            @RequestParam("file") MultipartFile file,
            @RequestParam("type") String type,
            @RequestParam(value = "title", required = false) String title) {
        UUID userId = SecurityUtils.currentUserId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ingestionService.ingest(userId, file, type, title));
    }

    @GetMapping
    public ResponseEntity<List<NoteResponse>> listNotes() {
        UUID userId = SecurityUtils.currentUserId();
        return ResponseEntity.ok(noteService.listNotes(userId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<NoteResponse> getNote(@PathVariable UUID id) {
        UUID userId = SecurityUtils.currentUserId();
        return ResponseEntity.ok(noteService.getNote(userId, id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteNote(@PathVariable UUID id) {
        UUID userId = SecurityUtils.currentUserId();
        noteService.deleteNote(userId, id);
        return ResponseEntity.noContent().build();
    }
}
