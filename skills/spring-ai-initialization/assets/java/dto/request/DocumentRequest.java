package {{PACKAGE}}.dto.request;

import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import lombok.Builder;

/** Text to add to the vector store, so the assistant can answer from it. */
@Builder
public record DocumentRequest(@NotBlank String content, Map<String, Object> metadata) {}
