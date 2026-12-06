package {{PACKAGE}}.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;

/**
 * A message to the assistant. Leave {@code conversationId} out to start a new conversation; send the one from the
 * reply to continue it. At most 36 characters, the size of the chat memory column.
 */
@Builder
public record ChatRequest(
        @Size(max = 36) String conversationId,
        @NotBlank @Size(max = 10_000) String message) {}
