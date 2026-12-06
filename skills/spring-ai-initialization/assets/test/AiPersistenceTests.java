package {{PACKAGE}};

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Checks the Flyway tables against the real Spring AI stores in PostgreSQL with pgvector. The embedding model is
 * mocked, so no OpenAI call is made.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class AiPersistenceTests {

    @MockitoBean
    private EmbeddingModel embeddingModel;

    @Autowired
    private VectorStore vectorStore;

    @Autowired
    private ChatMemoryRepository chatMemoryRepository;

    @Test
    void storesAndFindsDocuments() {
        float[] embedding = new float[1536];
        embedding[0] = 1f;
        when(embeddingModel.embed(anyList(), any(), any())).thenReturn(List.of(embedding));
        when(embeddingModel.embed(anyString())).thenReturn(embedding);

        vectorStore.add(List.of(new Document("Spring AI keeps documents in pgvector", Map.of("source", "test"))));

        List<Document> found = vectorStore.similaritySearch(
                SearchRequest.builder().query("documents").topK(1).build());
        assertThat(found).extracting(Document::getText).containsExactly("Spring AI keeps documents in pgvector");
    }

    @Test
    void storesChatMemory() {
        chatMemoryRepository.saveAll(
                "conversation-1", List.of(new UserMessage("Hello"), new AssistantMessage("Hi, how can I help?")));

        assertThat(chatMemoryRepository.findByConversationId("conversation-1"))
                .extracting(Message::getText)
                .containsExactly("Hello", "Hi, how can I help?");
    }
}
