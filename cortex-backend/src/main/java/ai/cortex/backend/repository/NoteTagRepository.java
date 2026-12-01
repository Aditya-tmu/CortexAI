package ai.cortex.backend.repository;

import ai.cortex.backend.entity.NoteTag;
import ai.cortex.backend.entity.NoteTagId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface NoteTagRepository extends JpaRepository<NoteTag, NoteTagId> {
    List<NoteTag> findByIdNoteId(UUID noteId);
}
