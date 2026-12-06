package {{PACKAGE}}.service;

import {{PACKAGE}}.dto.request.ChatRequest;
import {{PACKAGE}}.dto.response.ChatReply;

public interface ChatService {

    ChatReply chat(ChatRequest request);
}
