package {{PACKAGE}}.dto.response;

import lombok.Builder;

/** The assistant's answer, with the id to send back to continue the conversation. */
@Builder
public record ChatReply(String conversationId, String answer) {}
