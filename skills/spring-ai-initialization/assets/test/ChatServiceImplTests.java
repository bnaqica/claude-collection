package {{PACKAGE}}.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import {{PACKAGE}}.dto.request.ChatRequest;
import {{PACKAGE}}.dto.response.ChatReply;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.mockito.ArgumentMatchers;
import org.springframework.ai.chat.client.ChatClient;

class ChatServiceImplTests {

    private final ChatClient chatClient = mock(ChatClient.class, Answers.RETURNS_DEEP_STUBS);
    private final ChatServiceImpl chatService = new ChatServiceImpl(chatClient);

    @BeforeEach
    void answer() {
        when(chatClient
                        .prompt()
                        .user(anyString())
                        .advisors(ArgumentMatchers.<Consumer<ChatClient.AdvisorSpec>>any())
                        .call()
                        .content())
                .thenReturn("The answer");
    }

    @Test
    void startsNewConversationWhenNoIdIsGiven() {
        ChatReply reply =
                chatService.chat(ChatRequest.builder().message("Question").build());

        assertThat(reply.answer()).isEqualTo("The answer");
        assertThat(reply.conversationId()).hasSize(36);
    }

    @Test
    void continuesGivenConversation() {
        ChatReply reply = chatService.chat(
                ChatRequest.builder().conversationId("abc").message("Question").build());

        assertThat(reply.conversationId()).isEqualTo("abc");
    }
}
