package dev.alonso.ocao.gateway.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ChatMessage(
    @NotNull MessageRole role,
    @NotBlank(message = "Debe de contener contenido el mensaje") String content) {
}
