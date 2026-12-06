package {{PACKAGE}}.dto.response;

import lombok.Builder;

/** The id the document was stored under in the vector store. */
@Builder
public record DocumentReply(String id) {}
