package dev.alonso.ocao.exception;

import dev.alonso.ocao.gateway.dto.ApiError;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientException;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private @NonNull ResponseEntity<ApiError> build(HttpStatus status, String message, String type, String code) {
        return ResponseEntity.status(status).body(
                new ApiError(new ApiError.ErrorDetail(message, type, code)));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(@NonNull MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return build(HttpStatus.BAD_REQUEST, msg, "invalid_request_error", "validation_failed");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleNotReadable(HttpMessageNotReadableException ex) {
        return build(HttpStatus.BAD_REQUEST,
                "El cuerpo de la petición no es un JSON válido o contiene un 'role' no permitido " +
                        "(debe ser system, user o assistant).",
                "invalid_request_error", "malformed_body");
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiError> handleIllegalState(IllegalStateException ex) {
        return build(HttpStatus.BAD_GATEWAY,
                "Error interno del servicio. Inténtalo de nuevo.",
                "server_error", "internal_state");
    }

    @ExceptionHandler(RestClientException.class)
    public ResponseEntity<ApiError> handleRestClient(RestClientException ex) {
        return build(HttpStatus.BAD_GATEWAY,
                "No se pudo conectar con el servicio de inferencia (Ollama). Verifica que esté en ejecución.",
                "server_error", "upstream_unavailable");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGeneric(Exception ex) {
        return build(HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno inesperado.", "server_error", "unexpected");
    }
}
