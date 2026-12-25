# KrishiSaarthi RAG Module — Architecture & PostgreSQL/pgvector Integration Plan

> **Milestone status:** End-to-end **in-memory** RAG pipeline is implemented and verified with unit and MockMvc tests (61/61 passing). **PostgreSQL/pgvector persistence is NOT yet active**; all registered documents and vectors live in RAM and are **lost when the application restarts**.

## 1. Current Architecture (In-Memory Milestone)

```text
Ingestion (POST /api/v1/knowledge/documents)
  PDF Upload (Multipart, <= 20 MB, %PDF- check)
    -> KnowledgeController
    -> KnowledgeDocumentService (metadata validation + SHA-256 deduplication)
    -> DocumentIngestionService -> PdfTextExtractorService (PDFBox 3.0.8) -> ChunkingService (3000/400)
    -> EmbeddingService (Spring AI EmbeddingModel -> gemini-embedding-001, 768 dims)
    -> VectorStoreRepository (InMemoryVectorStoreRepository)
    -> DocumentMetadataRepository (InMemoryDocumentMetadataRepository)

Q&A (POST /api/v1/assistant/chat)
  ChatRequest { question, language? }
    -> AssistantController (@Valid)
    -> AssistantService
    -> LanguageDetectionService (en / hi / mr without translating question)
    -> UncertaintyEvaluator (clarification & case-specific escalation checks)
    -> RagRetrievalService (topK=5, minSimilarity=0.65, active & citation-eligible only)
    -> [If 0 valid chunks: deterministic localized fallback, Gemini is NOT called]
    -> CitationValidator (indexes EVIDENCE_1..EVIDENCE_K)
    -> Spring AI ChatClient (Gemini gemini-2.5-flash, structured RagModelOutput)
    -> CitationValidator (drops fabricated IDs; builds CitationDto strictly from backend metadata)
    -> ApiResponse<ChatResponse>
```

## 2. Swapping In-Memory Storage for PostgreSQL + `pgvector`

The storage and registry boundaries are already isolated behind two interfaces:

1. **`com.krishisaarthi.backend.knowledge.storage.VectorStoreRepository`**
   - `upsertDocumentChunks(String documentId, List<VectorChunkRecord> chunks)`
   - `deleteByDocumentId(String documentId)`
   - `similaritySearch(VectorSearchQuery query)`
   - `countByDocumentId(String documentId)`
   - `countAll()`
   - `getConfiguredDimension()`
2. **`com.krishisaarthi.backend.knowledge.repository.DocumentMetadataRepository`**
   - `save(DocumentMetadata metadata)`
   - `findById(String documentId)`
   - `findActiveByChecksum(String checksum)`
   - `findAll()` / `findAllActive()`
   - `deleteById(String documentId)`

### Required Database Schema (`V2__create_rag_knowledge_tables.sql`)

Member 1 already owns `V1__enable_pgvector_extension.sql` (`CREATE EXTENSION IF NOT EXISTS vector;`). Coordinate migration version numbering with Member 3 before adding `V2__...`:

```sql
CREATE TABLE knowledge_documents (
    document_id         VARCHAR(100) PRIMARY KEY,
    title               VARCHAR(500) NOT NULL,
    source_name         VARCHAR(50)  NOT NULL,
    official_source_url TEXT         NOT NULL,
    category            VARCHAR(150) NOT NULL,
    language            VARCHAR(10)  NOT NULL,
    publication_date    DATE         NOT NULL,
    last_verified_date  DATE         NOT NULL,
    document_version    VARCHAR(100) NOT NULL,
    active              BOOLEAN      NOT NULL DEFAULT TRUE,
    content_checksum    VARCHAR(64)  NOT NULL,
    chunk_count         INTEGER      NOT NULL DEFAULT 0,
    indexed_at          TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_knowledge_documents_checksum_active
    ON knowledge_documents (content_checksum)
    WHERE active = TRUE;

CREATE TABLE knowledge_document_chunks (
    chunk_id     VARCHAR(128) PRIMARY KEY,
    document_id  VARCHAR(100) NOT NULL REFERENCES knowledge_documents(document_id) ON DELETE CASCADE,
    chunk_index  INTEGER      NOT NULL,
    page_number  INTEGER      NOT NULL,
    section      VARCHAR(300),
    content      TEXT         NOT NULL,
    embedding    vector(768)  NOT NULL
);

CREATE INDEX idx_knowledge_chunks_document_id
    ON knowledge_document_chunks (document_id);

CREATE INDEX idx_knowledge_chunks_embedding_hnsw
    ON knowledge_document_chunks
    USING hnsw (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);
```

### Vector Dimensions & Indexing Strategy

- **Embedding model**: `gemini-embedding-001` configured with `spring.ai.google.genai.embedding.text.dimensions=768`.
- **Why `768` dimensions?** `gemini-embedding-001` defaults to `3072` dimensions, which exceeds `pgvector`'s **2000-dimension limit for `HNSW` indexes** on standard `vector` columns. Using `768` (supported via Matryoshka Representation Learning) enables fast HNSW indexing with lower memory and storage cost.
- **Distance metric**: Cosine distance (`<=>` operator with `vector_cosine_ops`). Convert distance to cosine similarity as `1.0 - (embedding <=> CAST(:query AS vector))`.

### Replacement Steps

1. Start PostgreSQL + `pgvector` (`docker compose up -d db`) with `DB_NAME`, `DB_USER`, `DB_PASSWORD` set.
2. Add `V2__create_rag_knowledge_tables.sql` (coordinated with Member 3).
3. Add JPA entity + Spring Data repository implementing `DocumentMetadataRepository` (`PostgresDocumentMetadataRepository`).
4. Add `PgVectorStoreRepository` implementing `VectorStoreRepository` using `JdbcTemplate` (or Spring AI's `spring-ai-starter-vector-store-pgvector` with `initialize-schema=false` so Flyway owns DDL).
5. Mark PostgreSQL implementations `@Primary` (or gate in-memory beans with `@Profile("inmemory")`).
6. Zero changes are needed in `KnowledgeDocumentService`, `RagRetrievalService`, `AssistantService`, `CitationValidator`, `KnowledgeController`, or `AssistantController`.

## 3. Multilingual Retrieval Limitations & Fallback Recommendation

- `gemini-embedding-001` supports 100+ languages including English, Hindi, and Marathi.
- All automated tests currently use **mocked embeddings**; real cross-language retrieval accuracy (Marathi/Hindi queries against English ICAR/IMD/PM-KISAN/PMFBY PDFs) has **not yet been benchmarked against the live Gemini API**.
- If live testing shows low cosine similarity on regional-language queries against English-only PDFs, add an explicit, transparent **query-translation fallback** (preserving the original farmer question unaltered in logs/response and requesting the final answer strictly in the farmer's original language).
