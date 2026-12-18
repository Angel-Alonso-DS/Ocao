package dev.alonso.ocao.gateway;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;

import dev.alonso.ocao.gateway.dto.ChatMessage;
import dev.alonso.ocao.gateway.dto.MessageRole;

public class LlmRoutingService {
  public Object translate(ChatMessage chatMessage) {
    switch (chatMessage.role()) {
      case MessageRole.SYSTEM:
        return new SystemMessage(chatMessage.content());
      case MessageRole.USER:
        return new UserMessage(chatMessage.content());
      case MessageRole.ASSISTANT:
        return new AssistantMessage(chatMessage.content());
      default:
        return null;
    }
  }

}
