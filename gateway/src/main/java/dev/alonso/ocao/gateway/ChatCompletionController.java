package dev.alonso.ocao.gateway;

import dev.alonso.ocao.gateway.dto.ChatCompletionRequest;
import dev.alonso.ocao.gateway.dto.ChatCompletionResponse;
import dev.alonso.ocao.security.Project;
import dev.alonso.ocao.telemetry.CacheStatus;
import dev.alonso.ocao.telemetry.CostCalculatorService;
import dev.alonso.ocao.telemetry.RequestLog;
import dev.alonso.ocao.telemetry.RequestLogService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.UUID;

import static dev.alonso.ocao.utils.Constants.*;

@RestController
public class ChatCompletionController {
    private static final Logger log = LoggerFactory.getLogger(ChatCompletionController.class);
    private final LlmRoutingService llmRoutingService;
    private final CostCalculatorService costCalculatorService;
    private final RequestLogService requestLogService;

    public ChatCompletionController(LlmRoutingService llmRoutingService,
                                    CostCalculatorService costCalculatorService,
                                    RequestLogService requestLogService) {
        this.llmRoutingService = llmRoutingService;
        this.costCalculatorService = costCalculatorService;
        this.requestLogService = requestLogService;
    }

    @PostMapping("/v1/chat/completions")
    public ResponseEntity<ChatCompletionResponse> completions(
            @Valid @RequestBody ChatCompletionRequest request,
            @RequestAttribute(PROJECT_ATTR) Project project,
            HttpServletResponse httpResponse) {
        UUID traceId = UUID.randomUUID();
        long startNanos = System.nanoTime();

        httpResponse.setHeader(TRACE_ID_HEADER, traceId.toString());

        try {
            ChatCompletionResponse response = llmRoutingService.ask(request);
            final int latencyMs = (int) ((System.nanoTime() - startNanos) / 1_000_000);
            final String model = response.model();
            final Integer promptTokens = response.usage().promptTokens();
            final Integer completionTokens = response.usage().completionTokens();

            final BigDecimal cost = costCalculatorService.calculateCost(
                    model,
                    promptTokens,
                    completionTokens,
                    CacheStatus.MISS
            );

            final RequestLog requestLog = RequestLog.builder()
                    .traceId(traceId)
                    .project(project)
                    .model(model)
                    .cacheStatus(CacheStatus.MISS)
                    .promptTokens(promptTokens)
                    .completionTokens(completionTokens)
                    .estimatedCostUsd(cost)
                    .latencyMs(latencyMs)
                    .statusCode(200)
                    .build();
            try {
                requestLogService.save(requestLog);
            } catch (Exception logEx) {
                log.error("Failed to persist request log (traceId={})", traceId, logEx);
            }

            return ResponseEntity.ok()
                    .header(CACHE_STATUS_HEADER, CacheStatus.MISS.name())
                    .body(response);
        } catch (NonTransientAiException | RestClientException | IllegalStateException ex) {
            int statusCode = (ex instanceof NonTransientAiException
                    && ex.getMessage() != null
                    && ex.getMessage().contains("HTTP 404"))
                    ? 404
                    : 502;

            int latencyMs = (int) ((System.nanoTime() - startNanos) / 1_000_000);

            RequestLog requestLog = RequestLog.builder()
                    .traceId(traceId)
                    .project(project)
                    .model(request.model())
                    .cacheStatus(CacheStatus.BYPASS)
                    .latencyMs(latencyMs)
                    .statusCode(statusCode)
                    .build();

            try {
                requestLogService.save(requestLog);
            } catch (Exception logEx) {
                log.error("Failed to persist request log (traceId={})", traceId, logEx);
            }

            throw ex;
        }

    }
}
