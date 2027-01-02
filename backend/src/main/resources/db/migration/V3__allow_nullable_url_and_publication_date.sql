ALTER TABLE knowledge_documents
    ALTER COLUMN official_source_url DROP NOT NULL,
    ALTER COLUMN publication_date DROP NOT NULL;

ALTER TABLE knowledge_documents
    DROP CONSTRAINT IF EXISTS chk_knowledge_documents_dates;

ALTER TABLE knowledge_documents
    ADD CONSTRAINT chk_knowledge_documents_dates
        CHECK (publication_date IS NULL OR last_verified_date >= publication_date);
