package ai.cortex.backend.repository;

import ai.cortex.backend.entity.Note;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NoteRepository extends JpaRepository<Note, UUID> {
    List<Note> findByUserIdOrderByCreatedAtDesc(UUID userId);

    @Query("SELECT n FROM Note n LEFT JOIN FETCH n.source WHERE n.user.id = :userId ORDER BY n.createdAt DESC")
    List<Note> findWithSourceByUserIdOrderByCreatedAtDesc(@Param("userId") UUID userId);

    Optional<Note> findByIdAndUserId(UUID id, UUID userId);
    long countByUserId(UUID userId);
}
