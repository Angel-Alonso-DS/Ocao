package dev.alonso.ocao.exception;

import dev.alonso.ocao.gateway.dto.ApiError;
import dev.alonso.ocao.ratelimit.BudgetExceededException;
import dev.alonso.ocao.ratelimit.RateLimitExceededException;
import dev.alonso.ocao.ratelimit.RateLimiterUnavailableException;
import org.jspecify.annotations.NonNull;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static dev.alonso.ocao.utils.Constants.RETRY_AFTER_HEADER;


@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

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
        log.warn("Malformed request body: {}", ex.getMessage());
        return build(HttpStatus.BAD_REQUEST,
                "El cuerpo de la petición no es un JSON válido o contiene un 'role' no permitido " +
                        "(debe ser system, user o assistant).",
                "invalid_request_error", "malformed_body");
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiError> handleIllegalState(IllegalStateException ex) {
        log.error("Ollama returned an error response: {}", ex.getMessage(), ex);
        return build(HttpStatus.BAD_GATEWAY,
                "Error interno del servicio. Inténtalo de nuevo.",
                "server_error", "internal_state");
    }

    @ExceptionHandler(RestClientException.class)
    public ResponseEntity<ApiError> handleRestClient(RestClientException ex) {
        log.error("Upstream call to Ollama failed", ex);
        return build(HttpStatus.BAD_GATEWAY,
                "No se pudo conectar con el servicio de inferencia (Ollama). Verifica que esté en ejecución.",
                "server_error", "upstream_unavailable");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> handleHttpRequestMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        return build(HttpStatus.METHOD_NOT_ALLOWED,
                "Método HTTP no permitido.", "invalid_request_error", "method_not_allowed");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> handleNoResourceFoundException(NoResourceFoundException ex) {
        return build(HttpStatus.NOT_FOUND,
                "Recurso no encontrado.", "invalid_request_error", "not_found");
    }

    @ExceptionHandler(RateLimiterUnavailableException.class)
    public ResponseEntity<ApiError> handleRateLimiterUnavailableException(RateLimiterUnavailableException ex) {
        log.error("Rate limiter unavailable (fail-closed)", ex);
        return build(HttpStatus.SERVICE_UNAVAILABLE,
                "El servicio de control de límites no está disponible temporalmente. Inténtalo de nuevo.",
                "server_error",
                "rate_limiter_unavailable");
    }

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<ApiError> handleRateLimitExceededException(RateLimitExceededException ex) {
        log.warn("Rate limit exceeded: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(RETRY_AFTER_HEADER, String.valueOf(ex.getRetryAfterSeconds()))
                .body(new ApiError(new ApiError.ErrorDetail(
                        "Se ha excedido el límite de peticiones por minuto.",
                        "rate_limit_error",
                        "rate_limit_exceeded"
                )));
    }

    @ExceptionHandler(BudgetExceededException.class)
    public ResponseEntity<ApiError> handleBudgetExceededException(BudgetExceededException ex) {
        log.warn("Budget exceeded: {}", ex.getMessage());
        return build(HttpStatus.TOO_MANY_REQUESTS,
                "Se ha agotado el presupuesto mensual asignado a este proyecto.",
                "insufficient_quota",
                "budget_exceeded");
    }

    @ExceptionHandler(NonTransientAiException.class)
    public ResponseEntity<ApiError> handleNonTransientAi(NonTransientAiException ex) {
        String msg = ex.getMessage() != null ? ex.getMessage() : "";
        if (msg.contains("HTTP 404")) {
            log.warn("Requested model not found in upstream: {}", msg);
            return build(HttpStatus.NOT_FOUND,
                    "El modelo solicitado no existe en el proveedor de inferencia.",
                    "invalid_request_error", "model_not_found");
        }
        log.error("Non-transient AI upstream error: {}", msg, ex);
        return build(HttpStatus.BAD_GATEWAY,
                "El proveedor de inferencia rechazó la petición.",
                "server_error", "upstream_error");
    }


    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGeneric(Exception ex) {
        log.error("Unexpected error processing request", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno inesperado.", "server_error", "unexpected");
    }
}
