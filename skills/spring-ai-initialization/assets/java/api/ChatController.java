package {{PACKAGE}}.api;

import {{PACKAGE}}.dto.request.ChatRequest;
import {{PACKAGE}}.dto.response.ChatReply;
import {{PACKAGE}}.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@RestController
@RequestMapping("/chat")
public class ChatController {

    private final ChatService chatService;

    @PostMapping
    public ChatReply chat(@Valid @RequestBody ChatRequest request) {
        return chatService.chat(request);
    }
}
