package {{PACKAGE}}.service;

import {{PACKAGE}}.dto.request.ChatRequest;
import {{PACKAGE}}.dto.response.ChatReply;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;

@Slf4j
@RequiredArgsConstructor
@Service
public class ChatServiceImpl implements ChatService {

    private final ChatClient chatClient;

    @Override
    public ChatReply chat(ChatRequest request) {
        String conversationId = request.conversationId() != null
                ? request.conversationId()
                : UUID.randomUUID().toString();
        String answer = chatClient
                .prompt()
                .user(request.message())
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
        log.debug("Answered in conversation {}", conversationId);
        return ChatReply.builder().conversationId(conversationId).answer(answer).build();
    }
}
