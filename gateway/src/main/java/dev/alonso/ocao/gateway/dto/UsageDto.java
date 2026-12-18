package dev.alonso.ocao.gateway.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record UsageDto(
        @JsonProperty("prompt_tokens")
        Integer promptTokens,
        @JsonProperty("completion_tokens")
        Integer completionTokens,
        @JsonProperty("total_tokens")
        Integer totalTokens
) {
}
