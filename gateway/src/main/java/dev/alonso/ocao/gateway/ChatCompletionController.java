package dev.alonso.ocao.gateway;

import dev.alonso.ocao.gateway.dto.ChatCompletionRequest;
import dev.alonso.ocao.gateway.dto.ChatCompletionResponse;
import dev.alonso.ocao.ratelimit.BudgetExceededException;
import dev.alonso.ocao.ratelimit.RateLimitExceededException;
import dev.alonso.ocao.ratelimit.RateLimitResult;
import dev.alonso.ocao.ratelimit.RateLimiterService;
import dev.alonso.ocao.ratelimit.RateLimiterUnavailableException;
import dev.alonso.ocao.security.Project;
import dev.alonso.ocao.telemetry.BudgetService;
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
    private final RateLimiterService rateLimiterService;
    private final BudgetService budgetService;
    private final CostCalculatorService costCalculatorService;
    private final RequestLogService requestLogService;

    public ChatCompletionController(LlmRoutingService llmRoutingService,
                                    RateLimiterService rateLimiterService,
                                    BudgetService budgetService,
                                    CostCalculatorService costCalculatorService,
                                    RequestLogService requestLogService) {
        this.llmRoutingService = llmRoutingService;
        this.rateLimiterService = rateLimiterService;
        this.budgetService = budgetService;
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
            RateLimitResult limitResult = rateLimiterService.checkLimit(
                    project.getId(), project.getRateLimitRpm()
            );
            httpResponse.setHeader(RATE_LIMIT_LIMIT_HEADER, String.valueOf(limitResult.limit()));
            httpResponse.setHeader(RATE_LIMIT_REMAINING_HEADER, String.valueOf(limitResult.remaining()));

            if (!limitResult.allowed()) {
                throw new RateLimitExceededException(limitResult.retryAfterSeconds());
            }

            budgetService.checkBudget(project);

            ChatCompletionResponse response = llmRoutingService.ask(request);
            int latencyMs = elapsedMs(startNanos);

            String model = response.model();
            int promptTokens = response.usage().promptTokens();
            int completionTokens = response.usage().completionTokens();
            BigDecimal cost = costCalculatorService.calculateCost(
                    model, promptTokens, completionTokens, CacheStatus.MISS
            );

            saveLogSafely(RequestLog.builder()
                    .traceId(traceId)
                    .project(project)
                    .model(model)
                    .cacheStatus(CacheStatus.MISS)
                    .promptTokens(promptTokens)
                    .completionTokens(completionTokens)
                    .estimatedCostUsd(cost)
                    .latencyMs(latencyMs)
                    .statusCode(200)
                    .build());

            return ResponseEntity.ok()
                    .header(CACHE_STATUS_HEADER, CacheStatus.MISS.name())
                    .body(response);

        } catch (RateLimiterUnavailableException ex) {
            saveBypassLog(traceId, project, request.model(), startNanos, 503);
            throw ex;
        } catch (RateLimitExceededException | BudgetExceededException ex) {
            saveBypassLog(traceId, project, request.model(), startNanos, 429);
            throw ex;
        } catch (NonTransientAiException | RestClientException | IllegalStateException ex) {
            int statusCode = (ex instanceof NonTransientAiException
                    && ex.getMessage() != null
                    && ex.getMessage().contains("HTTP 404"))
                    ? 404
                    : 502;
            saveBypassLog(traceId, project, request.model(), startNanos, statusCode);
            throw ex;
        }
    }

    private void saveBypassLog(UUID traceId, Project project, String model, long startNanos, int statusCode) {
        saveLogSafely(RequestLog.builder()
                .traceId(traceId)
                .project(project)
                .model(model)
                .cacheStatus(CacheStatus.BYPASS)
                .latencyMs(elapsedMs(startNanos))
                .statusCode(statusCode)
                .build());
    }

    private void saveLogSafely(RequestLog requestLog) {
        try {
            requestLogService.save(requestLog);
        } catch (Exception logEx) {
            log.error("Failed to persist request log (traceId={})", requestLog.getTraceId(), logEx);
        }
    }

    private int elapsedMs(long startNanos) {
        return (int) ((System.nanoTime() - startNanos) / 1_000_000);
    }
}
