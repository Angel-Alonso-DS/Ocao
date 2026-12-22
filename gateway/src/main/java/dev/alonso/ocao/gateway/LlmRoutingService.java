package dev.alonso.ocao.gateway;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import dev.alonso.ocao.gateway.dto.*;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.*;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class LlmRoutingService {
  private final ChatClient chatClient;
  private final String defaultModel;

  public LlmRoutingService(
          ChatClient chatClient,
          @Value("${spring.ai.ollama.chat.options.model}") String defaultModel) {
    this.chatClient = chatClient;
    this.defaultModel = defaultModel;
  }

  public ChatCompletionResponse ask(ChatCompletionRequest request) {
    final List<Message> messages = toSpringMessages(request.messages());
    final String model = resolveModel(request.model());

    var options = OllamaChatOptions.builder().model(model);

    if (request.temperature() != null) {
      options.temperature(request.temperature());
    }

    if (request.maxTokens() != null) {
      options.maxTokens(request.maxTokens());
    }


    final ChatResponse response = chatClient
            .prompt()
            .messages(messages)
            .options(options)
            .call()
            .chatResponse();
    if (response == null) throw new IllegalStateException("LLM unset");

    final ChatResponseMetadata metadata = response.getMetadata();

    String resolvedModel = StringUtils.hasText(metadata.getModel())
            ? metadata.getModel()
            : model;

    var result = response.getResult();

    if (result == null) throw new IllegalStateException("LLM unset");

    Usage usage = metadata.getUsage();

    int promptTokens = (usage != null && usage.getPromptTokens() != null) ? usage.getPromptTokens() : 0;
    int completionTokens = (usage != null && usage.getCompletionTokens() != null) ? usage.getCompletionTokens() : 0;
    int totalTokens = (usage != null && usage.getTotalTokens() != null)
            ? usage.getTotalTokens()
            : promptTokens + completionTokens;


    return new ChatCompletionResponse(
      "chatcmpl-" + UUID.randomUUID(),
      "chat.completion",
      Instant.now().getEpochSecond(),
      resolvedModel,
      List.of(new Choice(
              0,
              new ChatMessage(MessageRole.ASSISTANT, result.getOutput().getText()),
              result.getMetadata().getFinishReason()
      )),
      new UsageDto(
              promptTokens,
              completionTokens,
              totalTokens
      )
    );
  }

  private String resolveModel(String model) {
    return StringUtils.hasText(model) ? model : defaultModel;
  }

  private List<Message> toSpringMessages(List<ChatMessage> messages) {
    return messages.stream()
            .map(msg -> switch (msg.role()) {
              case SYSTEM -> (Message) new SystemMessage(msg.content());
              case USER -> new UserMessage(msg.content());
              case ASSISTANT -> new AssistantMessage(msg.content());
            })
            .toList();
  }
}
