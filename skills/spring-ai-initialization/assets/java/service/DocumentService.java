package {{PACKAGE}}.service;

import {{PACKAGE}}.dto.request.DocumentRequest;
import {{PACKAGE}}.dto.response.DocumentReply;

public interface DocumentService {

    DocumentReply add(DocumentRequest request);
}
