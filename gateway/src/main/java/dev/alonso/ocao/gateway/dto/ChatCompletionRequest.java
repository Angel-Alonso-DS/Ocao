package dev.alonso.ocao.gateway.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record ChatCompletionRequest(
    String model,
    @NotEmpty(message = "Debe de contener mensajes la petición")
    List<@Valid ChatMessage> messages,
    @DecimalMin("0.0") @DecimalMax("2.0") Double temperature,
    @JsonProperty("max_tokens") @Positive Integer maxTokens) {
}
