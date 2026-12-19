package dev.alonso.ocao.gateway;

import dev.alonso.ocao.gateway.dto.ChatCompletionRequest;
import dev.alonso.ocao.gateway.dto.ChatCompletionResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ChatCompletionController {
    private final LlmRoutingService llmRoutingService;
    public ChatCompletionController(LlmRoutingService llmRoutingService) {
        this.llmRoutingService = llmRoutingService;
    }

    @PostMapping("/v1/chat/completions")
    public ChatCompletionResponse completions(@Valid @RequestBody ChatCompletionRequest request) {
        return llmRoutingService.ask(request);
    }
}
