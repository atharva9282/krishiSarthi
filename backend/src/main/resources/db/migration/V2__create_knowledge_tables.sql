CREATE TABLE IF NOT EXISTS knowledge_documents (
    id                  VARCHAR(128) PRIMARY KEY,
    title               VARCHAR(512) NOT NULL,
    original_filename   VARCHAR(512) NOT NULL,
    source_name         VARCHAR(64)  NOT NULL,
    official_source_url TEXT         NOT NULL,
    category            VARCHAR(128) NOT NULL,
    file_content        BYTEA        NOT NULL,
    checksum            VARCHAR(64)  NOT NULL,
    language            VARCHAR(16)  NOT NULL,
    publication_date    DATE         NOT NULL,
    last_verified_date  DATE         NOT NULL,
    document_version    VARCHAR(64)  NOT NULL,
    chunk_count         INTEGER      NOT NULL DEFAULT 0 CHECK (chunk_count >= 0),
    active              BOOLEAN      NOT NULL DEFAULT TRUE,
    indexing_status     VARCHAR(32)  NOT NULL DEFAULT 'INDEXED',
    indexed_at          TIMESTAMPTZ,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_knowledge_documents_dates CHECK (last_verified_date >= publication_date),
    CONSTRAINT chk_knowledge_documents_status CHECK (indexing_status IN ('PENDING', 'INDEXED', 'FAILED'))
);

CREATE INDEX IF NOT EXISTS idx_knowledge_documents_checksum_active
    ON knowledge_documents (checksum)
    WHERE active = TRUE;

CREATE INDEX IF NOT EXISTS idx_knowledge_documents_source_category
    ON knowledge_documents (source_name, category)
    WHERE active = TRUE;

CREATE TABLE IF NOT EXISTS knowledge_document_chunks (
    id           VARCHAR(192) PRIMARY KEY,
    document_id  VARCHAR(128) NOT NULL REFERENCES knowledge_documents (id) ON DELETE CASCADE,
    chunk_index  INTEGER      NOT NULL CHECK (chunk_index >= 0),
    chunk_text   TEXT         NOT NULL,
    page_number  INTEGER      NOT NULL CHECK (page_number > 0),
    section      VARCHAR(256),
    embedding    VECTOR(768)  NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_knowledge_document_chunks_doc_idx UNIQUE (document_id, chunk_index)
);

CREATE INDEX IF NOT EXISTS idx_knowledge_document_chunks_document_id
    ON knowledge_document_chunks (document_id);
