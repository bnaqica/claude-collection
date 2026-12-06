---
paths:
  - "src/**"
  - "build.gradle"
---

# Spring AI 2

This service uses Spring AI {{SPRING_AI_VERSION}} with OpenAI, pgvector and JDBC chat memory. Spring AI 1.x material (most blog
posts and the `spring-boot-ai` plugin) targets Spring Boot 3; check every snippet against these notes.

## Versions

- Spring AI 2.0.x is the line for Spring Boot 4.1; 2.1.x needs Boot 4.2. Upgrade both together.
- The BOM is imported in `build.gradle` (`spring-ai-bom`). Never put a version on an individual Spring AI dependency.
- Starters: `spring-ai-starter-model-openai`, `spring-ai-starter-vector-store-pgvector`,
  `spring-ai-starter-model-chat-memory-repository-jdbc`. `QuestionAnswerAdvisor` comes from `spring-ai-vector-store-advisor`
  (1.x called it `spring-ai-advisors-vector-store`).

## Configuration

- OpenAI keys moved up a level in 2.0: `spring.ai.openai.chat.model`, not `spring.ai.openai.chat.options.model`
  (deprecated). The same goes for `spring.ai.openai.embedding.model`.
- The embedding model is pinned to `text-embedding-3-small` (1536 dimensions) because the `vector_store.embedding`
  column is `vector(1536)`. Changing the model's dimensions needs a migration that recreates the table and index.
- Spring AI never creates tables here: `spring.ai.vectorstore.pgvector.initialize-schema` is false and
  `spring.ai.chat.memory.repository.jdbc.initialize-schema` is `never`. Flyway owns both tables (`V2__create_ai_tables.sql`).
- `spring.datasource.hikari.schema` puts the service schema on the search path. The chat memory repository queries
  `spring_ai_chat_memory` without a schema, and the `vector` type lives in the service schema.

## Code

- Inject the `ChatClient` bean from `config/ChatClientConfig`; don't build clients in services. With more than one
  chat model, set `spring.ai.chat.client.enabled=false` and build one `ChatClient` per model there.
- Register advisors once with `defaultAdvisors(...)`. Per call, pass only parameters, such as
  `advisor.param(ChatMemory.CONVERSATION_ID, id)`. Without a conversation id, every request shares one memory.
- `conversation_id` is `VARCHAR(36)`: use UUIDs and validate `@Size(max = 36)` on client-supplied ids.
- Tools: annotate methods with `@Tool` on a Spring bean and pass it with `.tools(bean)` or `defaultTools(bean)`.
  Tool beans go in `service` (or a `processors` class), never in `api`.
- Structured output: `.call().entity(MyRecord.class)` maps the answer into a record in `dto`.
- Streaming (`.stream()`) needs `spring-boot-starter-webflux` for `Flux`; this service is MVC, so add it only when
  a streaming endpoint is actually needed.
- Retrieval filters: `SearchRequest.builder().query(q).topK(5).filterExpression("source == 'manual'")`.
- `vector_store` and `spring_ai_chat_memory` are Spring AI's own tables. Like the audit table, they don't get CRUD
  controllers. Documents are added through `DocumentService`.

## Tests

- Never call OpenAI in tests. Mock `ChatClient` with `RETURNS_DEEP_STUBS` in service unit tests, and replace
  `EmbeddingModel` with `@MockitoBean` in integration tests (see `AiPersistenceTests`).
- The test profile sets a dummy `spring.ai.openai.api-key`, because the OpenAI auto-configuration needs one to start.
- Testcontainers and `compose.yaml` use `pgvector/pgvector:pg18`, which is PostgreSQL 18 with the extension installed.
