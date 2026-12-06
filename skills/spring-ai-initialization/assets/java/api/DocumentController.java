package {{PACKAGE}}.api;

import {{PACKAGE}}.dto.request.DocumentRequest;
import {{PACKAGE}}.dto.response.DocumentReply;
import {{PACKAGE}}.service.DocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@RestController
@RequestMapping("/documents")
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentReply add(@Valid @RequestBody DocumentRequest request) {
        return documentService.add(request);
    }
}
