package ai.cortex.backend.repository;

import ai.cortex.backend.entity.Tag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TagRepository extends JpaRepository<Tag, UUID> {
    List<Tag> findByUserIdOrderByNameAsc(UUID userId);
}
