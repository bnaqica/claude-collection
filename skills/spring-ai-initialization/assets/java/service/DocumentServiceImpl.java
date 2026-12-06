package {{PACKAGE}}.service;

import {{PACKAGE}}.dto.request.DocumentRequest;
import {{PACKAGE}}.dto.response.DocumentReply;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

@Slf4j
@RequiredArgsConstructor
@Service
public class DocumentServiceImpl implements DocumentService {

    private final VectorStore vectorStore;

    @Override
    public DocumentReply add(DocumentRequest request) {
        Map<String, Object> metadata = request.metadata() != null ? request.metadata() : Map.of();
        Document document = new Document(request.content(), metadata);
        vectorStore.add(List.of(document));
        log.info("Added document {} to the vector store", document.getId());
        return DocumentReply.builder().id(document.getId()).build();
    }
}
