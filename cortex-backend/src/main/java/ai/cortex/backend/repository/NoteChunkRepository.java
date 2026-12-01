package ai.cortex.backend.repository;

import ai.cortex.backend.entity.NoteChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface NoteChunkRepository extends JpaRepository<NoteChunk, UUID> {
    List<NoteChunk> findByNoteIdOrderByChunkIndexAsc(UUID noteId);

    @Query("SELECT nc.note.id, COUNT(nc) FROM NoteChunk nc WHERE nc.note.id IN :noteIds GROUP BY nc.note.id")
    List<Object[]> countByNoteIds(@Param("noteIds") Collection<UUID> noteIds);

    @Query("SELECT COUNT(nc) FROM NoteChunk nc WHERE nc.note.user.id = :userId")
    long countByUserId(@Param("userId") UUID userId);

    @Query(value = """
            SELECT COUNT(*)
            FROM note_chunks nc
            JOIN notes n ON n.id = nc.note_id
            WHERE n.user_id = :userId
              AND nc.embedding IS NOT NULL
            """, nativeQuery = true)
    long countEmbeddedByUserId(@Param("userId") UUID userId);

    @Modifying
    @Query(value = """
            INSERT INTO note_chunks (id, note_id, chunk_index, chunk_text, embedding, created_at)
            VALUES (:id, :noteId, :chunkIndex, :chunkText, CAST(:embedding AS vector), now())
            """, nativeQuery = true)
    void insertChunkWithEmbedding(
            @Param("id") UUID id,
            @Param("noteId") UUID noteId,
            @Param("chunkIndex") int chunkIndex,
            @Param("chunkText") String chunkText,
            @Param("embedding") String embedding);

    @Modifying
    @Query(value = """
            INSERT INTO note_chunks (id, note_id, chunk_index, chunk_text, embedding, created_at)
            VALUES (:id, :noteId, :chunkIndex, :chunkText, NULL, now())
            """, nativeQuery = true)
    void insertChunkWithoutEmbedding(
            @Param("id") UUID id,
            @Param("noteId") UUID noteId,
            @Param("chunkIndex") int chunkIndex,
            @Param("chunkText") String chunkText);

    @Query(value = """
            SELECT
                n.id AS note_id,
                n.title AS note_title,
                nc.id AS chunk_id,
                nc.chunk_index AS chunk_index,
                nc.chunk_text AS chunk_text,
                (1 - (nc.embedding <=> CAST(:queryVector AS vector))) AS similarity
            FROM note_chunks nc
            JOIN notes n ON n.id = nc.note_id
            WHERE n.user_id = :userId
              AND nc.embedding IS NOT NULL
            ORDER BY nc.embedding <=> CAST(:queryVector AS vector) ASC
            LIMIT :limit
            """, nativeQuery = true)
    List<Object[]> searchSimilarChunks(
            @Param("userId") UUID userId,
            @Param("queryVector") String queryVector,
            @Param("limit") int limit);
}
