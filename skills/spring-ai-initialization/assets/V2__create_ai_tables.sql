-- Tables for Spring AI. Spring AI's own schema initialization is switched off in application.yml, so Flyway owns them.
-- The extension goes in the service schema, which is the connection's search_path, so the vector type resolves.
-- Creating it needs a superuser or a pre-installed extension: ask the DBA to run this line on shared databases.
CREATE EXTENSION IF NOT EXISTS vector SCHEMA {{SCHEMA}};

-- PgVectorStore: matches spring.ai.vectorstore.pgvector.* (id-type uuid, 1536 dimensions, HNSW, cosine distance).
-- Changing the embedding model's dimensions needs a new migration that recreates this table and its index.
CREATE TABLE {{SCHEMA}}.vector_store (
    id        UUID PRIMARY KEY,
    content   TEXT,
    metadata  JSON,
    embedding {{SCHEMA}}.vector(1536)
);

CREATE INDEX spring_ai_vector_index ON {{SCHEMA}}.vector_store USING hnsw (embedding {{SCHEMA}}.vector_cosine_ops);

-- JdbcChatMemoryRepository: same columns as Spring AI's schema-postgresql.sql. It queries the table without a schema,
-- so it relies on spring.datasource.hikari.schema.
CREATE TABLE {{SCHEMA}}.spring_ai_chat_memory (
    conversation_id VARCHAR(36) NOT NULL,
    content         TEXT        NOT NULL,
    type            VARCHAR(10) NOT NULL CHECK (type IN ('USER', 'ASSISTANT', 'SYSTEM', 'TOOL')),
    "timestamp"     TIMESTAMP   NOT NULL,
    sequence_id     BIGINT      NOT NULL
);

CREATE INDEX spring_ai_chat_memory_conversation_id_timestamp_idx
    ON {{SCHEMA}}.spring_ai_chat_memory (conversation_id, "timestamp");
CREATE INDEX spring_ai_chat_memory_conversation_id_sequence_id_idx
    ON {{SCHEMA}}.spring_ai_chat_memory (conversation_id, sequence_id);
