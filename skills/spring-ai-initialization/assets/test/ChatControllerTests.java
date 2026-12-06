package {{PACKAGE}}.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import {{PACKAGE}}.config.SecurityConfig;
import {{PACKAGE}}.dto.response.ChatReply;
import {{PACKAGE}}.service.ChatService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ChatController.class)
@Import(SecurityConfig.class)
class ChatControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChatService chatService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void returnsAnswer() throws Exception {
        when(chatService.chat(any()))
                .thenReturn(ChatReply.builder()
                        .conversationId("abc")
                        .answer("The answer")
                        .build());

        mockMvc.perform(post("/chat")
                        .with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Question\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversationId").value("abc"))
                .andExpect(jsonPath("$.answer").value("The answer"));
    }

    @Test
    void rejectsBlankMessage() throws Exception {
        mockMvc.perform(post("/chat")
                        .with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"\"}"))
                .andExpect(status().isBadRequest());
    }
}
