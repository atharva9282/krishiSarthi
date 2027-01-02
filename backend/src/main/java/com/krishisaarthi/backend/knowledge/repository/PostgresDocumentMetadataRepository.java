package com.krishisaarthi.backend.knowledge.repository;

import com.krishisaarthi.backend.knowledge.model.DocumentMetadata;
import com.krishisaarthi.backend.knowledge.model.KnowledgeSource;
import com.krishisaarthi.backend.knowledge.model.Language;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.SqlParameterValue;

/**
 * PostgreSQL-backed {@link DocumentMetadataRepository} using {@link JdbcTemplate}.
 *
 * <p>Metadata queries intentionally omit {@code file_content} to avoid loading raw PDF
 * bytes into memory or transferring them over the network on list/lookup operations.
 */
@Repository
@Profile("!in-memory")
public class PostgresDocumentMetadataRepository implements DocumentMetadataRepository {

    private static final String SELECT_COLUMNS = """
            id, title, source_name, official_source_url, category, language,
            publication_date, last_verified_date, document_version, active,
            checksum, chunk_count, indexed_at
            """;

    private static final RowMapper<DocumentMetadata> METADATA_ROW_MAPPER = (rs, rowNum) -> {
        Timestamp indexedAtTs = rs.getTimestamp("indexed_at");
        Instant indexedAt = indexedAtTs != null ? indexedAtTs.toInstant() : null;
        Date pubDate = rs.getDate("publication_date");
        LocalDate publicationDate = pubDate != null ? pubDate.toLocalDate() : null;
        return new DocumentMetadata(
                rs.getString("id"),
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
    };

    private final JdbcTemplate jdbcTemplate;

    public PostgresDocumentMetadataRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public DocumentMetadata save(DocumentMetadata metadata) {
        return saveWithContent(metadata, metadata.title() + ".pdf", new byte[0]);
    }

    @Override
    public DocumentMetadata saveWithContent(DocumentMetadata metadata, String originalFilename, byte[] fileContent) {
        if (metadata == null) {
            throw new IllegalArgumentException("Document metadata must not be null");
        }
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException("Original filename must not be null or blank");
        }
        byte[] content = fileContent != null ? fileContent : new byte[0];
        Timestamp indexedAt = metadata.indexedAt() != null ? Timestamp.from(metadata.indexedAt()) : null;

        jdbcTemplate.update(
                """
                INSERT INTO knowledge_documents (
                    id, title, original_filename, source_name, official_source_url, category,
                    file_content, checksum, language, publication_date, last_verified_date,
                    document_version, chunk_count, active, indexing_status, indexed_at,
                    created_at, updated_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'INDEXED', ?, NOW(), NOW())
                ON CONFLICT (id) DO UPDATE SET
                    title               = EXCLUDED.title,
                    original_filename   = EXCLUDED.original_filename,
                    source_name         = EXCLUDED.source_name,
                    official_source_url = EXCLUDED.official_source_url,
                    category            = EXCLUDED.category,
                    file_content        = EXCLUDED.file_content,
                    checksum            = EXCLUDED.checksum,
                    language            = EXCLUDED.language,
                    publication_date    = EXCLUDED.publication_date,
                    last_verified_date  = EXCLUDED.last_verified_date,
                    document_version    = EXCLUDED.document_version,
                    chunk_count         = EXCLUDED.chunk_count,
                    active              = EXCLUDED.active,
                    indexing_status     = EXCLUDED.indexing_status,
                    indexed_at          = EXCLUDED.indexed_at,
                    updated_at          = NOW()
                """,
                metadata.documentId(),
                metadata.title(),
                originalFilename.strip(),
                metadata.sourceName(),
                new SqlParameterValue(Types.VARCHAR, metadata.officialSourceUrl()),
                metadata.category(),
                content,
                metadata.contentChecksum(),
                metadata.language().code(),
                new SqlParameterValue(Types.DATE,
                        metadata.publicationDate() != null ? Date.valueOf(metadata.publicationDate()) : null),
                Date.valueOf(metadata.lastVerifiedDate()),
                metadata.documentVersion(),
                metadata.chunkCount(),
                metadata.active(),
                indexedAt
        );
        return metadata;
    }

    @Override
    public Optional<DocumentMetadata> findById(String documentId) {
        if (documentId == null || documentId.isBlank()) {
            return Optional.empty();
        }
        List<DocumentMetadata> rows = jdbcTemplate.query(
                "SELECT " + SELECT_COLUMNS + " FROM knowledge_documents WHERE id = ?",
                METADATA_ROW_MAPPER,
                documentId.strip()
        );
        return rows.stream().findFirst();
    }

    @Override
    public Optional<DocumentMetadata> findActiveByChecksum(String checksum) {
        if (checksum == null || checksum.isBlank()) {
            return Optional.empty();
        }
        List<DocumentMetadata> rows = jdbcTemplate.query(
                "SELECT " + SELECT_COLUMNS
                        + " FROM knowledge_documents WHERE active = TRUE AND indexing_status = 'INDEXED' AND checksum = ? LIMIT 1",
                METADATA_ROW_MAPPER,
                checksum.strip()
        );
        return rows.stream().findFirst();
    }

    @Override
    public Optional<byte[]> findFileContentById(String documentId) {
        if (documentId == null || documentId.isBlank()) {
            return Optional.empty();
        }
        List<byte[]> rows = jdbcTemplate.query(
                "SELECT file_content FROM knowledge_documents WHERE id = ?",
                (rs, rowNum) -> rs.getBytes("file_content"),
                documentId.strip()
        );
        return rows.stream().findFirst();
    }

    @Override
    public List<DocumentMetadata> findAll() {
        return jdbcTemplate.query(
                "SELECT " + SELECT_COLUMNS + " FROM knowledge_documents ORDER BY LOWER(title) ASC, id ASC",
                METADATA_ROW_MAPPER
        );
    }

    @Override
    public List<DocumentMetadata> findAllActive() {
        return jdbcTemplate.query(
                "SELECT " + SELECT_COLUMNS + " FROM knowledge_documents WHERE active = TRUE ORDER BY LOWER(title) ASC, id ASC",
                METADATA_ROW_MAPPER
        );
    }

    @Override
    public boolean deleteById(String documentId) {
        if (documentId == null || documentId.isBlank()) {
            return false;
        }
        int deleted = jdbcTemplate.update("DELETE FROM knowledge_documents WHERE id = ?", documentId.strip());
        return deleted > 0;
    }
}
