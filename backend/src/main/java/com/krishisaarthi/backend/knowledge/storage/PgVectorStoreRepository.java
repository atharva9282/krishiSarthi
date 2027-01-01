package com.krishisaarthi.backend.knowledge.storage;

import com.krishisaarthi.backend.knowledge.dto.RetrievedChunk;
import com.krishisaarthi.backend.knowledge.dto.VectorChunkRecord;
import com.krishisaarthi.backend.knowledge.dto.VectorSearchQuery;
import com.krishisaarthi.backend.knowledge.model.DocumentMetadata;
import com.krishisaarthi.backend.knowledge.model.KnowledgeSource;
import com.krishisaarthi.backend.knowledge.model.Language;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * PostgreSQL + pgvector implementation of {@link VectorStoreRepository}.
 *
 * <p>Uses exact cosine distance ({@code <=>}) via {@link JdbcTemplate} without requiring an
 * additional pgvector client dependency. Embeddings are serialized as PostgreSQL vector
 * literals (e.g. {@code [0.1,0.2,...]}) and cast with {@code ?::vector}.
 */
@Repository
@Profile("!in-memory")
public class PgVectorStoreRepository implements VectorStoreRepository {

    private static final int BATCH_SIZE = 100;

    private final JdbcTemplate jdbcTemplate;
    private final int expectedDimension;

    public PgVectorStoreRepository(
            JdbcTemplate jdbcTemplate,
            @Value("${spring.ai.google.genai.embedding.text.dimensions:768}") int expectedDimension
    ) {
        if (expectedDimension <= 0) {
            throw new IllegalArgumentException("Embedding dimension must be positive");
        }
        this.jdbcTemplate = jdbcTemplate;
        this.expectedDimension = expectedDimension;
    }

    @Override
    @Transactional
    public void upsertDocumentChunks(String documentId, List<VectorChunkRecord> chunks) {
        if (documentId == null || documentId.isBlank()) {
            throw new IllegalArgumentException("Document ID must not be null or blank");
        }
        if (chunks == null || chunks.isEmpty()) {
            throw new IllegalArgumentException("Chunks list must not be null or empty");
        }

        String normalizedDocumentId = documentId.strip();
        Set<String> seenChunkIds = new HashSet<>();
        for (VectorChunkRecord record : chunks) {
            if (record == null) {
                throw new IllegalArgumentException("Chunk record must not be null");
            }
            if (!normalizedDocumentId.equals(record.metadata().documentId())) {
                throw new IllegalArgumentException(
                        "Chunk record document ID does not match target document ID: " + normalizedDocumentId
                );
            }
            if (record.dimension() != expectedDimension) {
                throw new IllegalArgumentException(
                        "Vector dimension mismatch: expected " + expectedDimension
                                + " but got " + record.dimension()
                );
            }
            if (!seenChunkIds.add(record.chunkId())) {
                throw new IllegalArgumentException("Duplicate chunk ID in batch: " + record.chunkId());
            }
        }

        jdbcTemplate.update("DELETE FROM knowledge_document_chunks WHERE document_id = ?", normalizedDocumentId);

        String sql = """
                INSERT INTO knowledge_document_chunks (
                    id, document_id, chunk_index, chunk_text, page_number, section, embedding, created_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?::vector, NOW())
                """;

        jdbcTemplate.batchUpdate(sql, chunks, BATCH_SIZE, (PreparedStatement ps, VectorChunkRecord record) -> {
            ps.setString(1, record.chunkId());
            ps.setString(2, normalizedDocumentId);
            ps.setInt(3, record.chunkIndex());
            ps.setString(4, record.content());
            ps.setInt(5, record.pageNumber());
            if (record.section() != null) {
                ps.setString(6, record.section());
            } else {
                ps.setNull(6, Types.VARCHAR);
            }
            ps.setString(7, toVectorLiteral(record.embedding()));
        });
    }

    @Override
    public int deleteByDocumentId(String documentId) {
        if (documentId == null || documentId.isBlank()) {
            return 0;
        }
        return jdbcTemplate.update(
                "DELETE FROM knowledge_document_chunks WHERE document_id = ?",
                documentId.strip()
        );
    }

    @Override
    public List<RetrievedChunk> similaritySearch(VectorSearchQuery query) {
        if (query == null) {
            throw new IllegalArgumentException("Vector search query must not be null");
        }
        float[] queryVector = query.queryEmbedding();
        if (queryVector.length != expectedDimension) {
            throw new IllegalArgumentException(
                    "Query vector dimension mismatch: expected " + expectedDimension
                            + " but got " + queryVector.length
            );
        }

        String vectorLiteral = toVectorLiteral(queryVector);
        String sourceFilter = query.sourceFilter() != null ? query.sourceFilter().displayName() : null;
        String categoryFilter = query.categoryFilter();

        String sql = """
                WITH q AS (SELECT ?::vector AS emb)
                SELECT c.id, c.document_id, c.chunk_index, c.chunk_text, c.page_number, c.section,
                       c.embedding::text AS embedding_text,
                       d.title, d.source_name, d.official_source_url, d.category, d.language,
                       d.publication_date, d.last_verified_date, d.document_version, d.active,
                       d.checksum, d.chunk_count, d.indexed_at,
                       (1.0 - (c.embedding <=> q.emb)) AS similarity_score
                FROM knowledge_document_chunks c
                JOIN knowledge_documents d ON d.id = c.document_id
                CROSS JOIN q
                WHERE (? = FALSE OR d.active = TRUE)
                  AND d.indexing_status = 'INDEXED'
                  AND (? IS NULL OR d.source_name = ?)
                  AND (? IS NULL OR LOWER(d.category) = LOWER(?))
                  AND (1.0 - (c.embedding <=> q.emb)) >= ?
                ORDER BY c.embedding <=> q.emb ASC
                LIMIT ?
                """;

        return jdbcTemplate.query(
                sql,
                ps -> {
                    ps.setString(1, vectorLiteral);
                    ps.setBoolean(2, query.activeOnly());
                    if (sourceFilter != null) {
                        ps.setString(3, sourceFilter);
                        ps.setString(4, sourceFilter);
                    } else {
                        ps.setNull(3, Types.VARCHAR);
                        ps.setNull(4, Types.VARCHAR);
                    }
                    if (categoryFilter != null) {
                        ps.setString(5, categoryFilter);
                        ps.setString(6, categoryFilter);
                    } else {
                        ps.setNull(5, Types.VARCHAR);
                        ps.setNull(6, Types.VARCHAR);
                    }
                    ps.setDouble(7, query.minSimilarityThreshold());
                    ps.setInt(8, query.topK());
                },
                (rs, rowNum) -> {
                    Timestamp indexedAtTs = rs.getTimestamp("indexed_at");
                    Instant indexedAt = indexedAtTs != null ? indexedAtTs.toInstant() : null;
                    Date pubDate = rs.getDate("publication_date");
                    LocalDate publicationDate = pubDate != null ? pubDate.toLocalDate() : null;
                    DocumentMetadata metadata = new DocumentMetadata(
                            rs.getString("document_id"),
                            rs.getString("title"),
                            KnowledgeSource.fromValue(rs.getString("source_name")),
                            rs.getString("official_source_url"),
                            rs.getString("category"),
                            Language.fromCodeOrName(rs.getString("language")),
                            publicationDate,
                            rs.getDate("last_verified_date").toLocalDate(),
                            rs.getString("document_version"),
                            rs.getBoolean("active"),
                            rs.getString("checksum"),
                            rs.getInt("chunk_count"),
                            indexedAt
                    );
                    VectorChunkRecord record = new VectorChunkRecord(
                            rs.getString("id"),
                            metadata,
                            rs.getInt("chunk_index"),
                            rs.getInt("page_number"),
                            rs.getString("section"),
                            rs.getString("chunk_text"),
                            parseVectorLiteral(rs.getString("embedding_text"))
                    );
                    double rawScore = rs.getDouble("similarity_score");
                    double clampedScore = Math.max(-1.0, Math.min(1.0, rawScore));
                    return new RetrievedChunk(record, clampedScore);
                }
        );
    }

    @Override
    public int countByDocumentId(String documentId) {
        if (documentId == null || documentId.isBlank()) {
            return 0;
        }
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM knowledge_document_chunks WHERE document_id = ?",
                Integer.class,
                documentId.strip()
        );
        return count != null ? count : 0;
    }

    @Override
    public long countAll() {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM knowledge_document_chunks",
                Long.class
        );
        return count != null ? count : 0L;
    }

    @Override
    public Optional<Integer> getConfiguredDimension() {
        return Optional.of(expectedDimension);
    }

    static String toVectorLiteral(float[] vector) {
        StringBuilder sb = new StringBuilder(vector.length * 10 + 2);
        sb.append('[');
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            if (!Float.isFinite(vector[i])) {
                throw new IllegalArgumentException("Embedding vector must contain only finite numbers");
            }
            sb.append(vector[i]);
        }
        sb.append(']');
        return sb.toString();
    }

    static float[] parseVectorLiteral(String literal) {
        if (literal == null || literal.isBlank()) {
            throw new IllegalStateException("Stored embedding vector literal is null or blank");
        }
        String trimmed = literal.strip();
        if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
            trimmed = trimmed.substring(1, trimmed.length() - 1);
        }
        if (trimmed.isEmpty()) {
            throw new IllegalStateException("Stored embedding vector is empty");
        }
        String[] parts = trimmed.split(",");
        float[] vector = new float[parts.length];
        for (int i = 0; i < parts.length; i++) {
            vector[i] = Float.parseFloat(parts[i].strip());
        }
        return vector;
    }
}
