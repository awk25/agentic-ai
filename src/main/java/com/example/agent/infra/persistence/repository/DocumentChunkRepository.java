package com.example.agent.infra.persistence.repository;

import com.example.agent.infra.persistence.entity.DocumentChunkEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DocumentChunkRepository extends JpaRepository<DocumentChunkEntity, String> {

    List<DocumentChunkEntity> findByDocumentIdOrderByChunkIndex(String documentId);

    @Query(value = """
        SELECT id, document_id, content, chunk_index, embedding, source_type, source_id, created_at,
               embedding <=> CAST(:embedding AS vector) AS distance
        FROM document_chunks
        ORDER BY embedding <=> CAST(:embedding AS vector)
        LIMIT :limit
        """, nativeQuery = true)
    List<DocumentChunkEntity> findSimilar(
        @Param("embedding") String embedding,
        @Param("limit") int limit
    );

    void deleteByDocumentId(String documentId);
}