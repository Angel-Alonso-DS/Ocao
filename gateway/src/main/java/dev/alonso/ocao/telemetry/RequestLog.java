
package dev.alonso.ocao.telemetry;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import dev.alonso.ocao.security.Project;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "request_logs")
public class RequestLog {

    private static final int COST_SCALE = 6;

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @NotNull
    @Column(name = "trace_id", nullable = false, updatable = false)
    private UUID traceId;

    @Size(max = 255)
    @Column(name = "model", length = 255)
    private String model;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "cache_status", nullable = false, length = 16)
    private CacheStatus cacheStatus;

    @PositiveOrZero
    @Column(name = "pii_redacted_count", nullable = false)
    private int piiRedactedCount;

    @PositiveOrZero
    @Column(name = "prompt_tokens", nullable = false)
    private int promptTokens;

    @PositiveOrZero
    @Column(name = "completion_tokens", nullable = false)
    private int completionTokens;

    @NotNull
    @PositiveOrZero
    @Column(
            name = "estimated_cost_usd",
            nullable = false,
            precision = 12,
            scale = COST_SCALE
    )
    private BigDecimal estimatedCostUsd;

    @NotNull
    @PositiveOrZero
    @Column(name = "latency_ms", nullable = false)
    private Integer latencyMs;

    @NotNull
    @Min(100)
    @Max(599)
    @Column(name = "status_code", nullable = false)
    private Integer statusCode;

    @NotNull
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    protected RequestLog() {
        // Required by JPA
    }

    private RequestLog(Builder builder) {
        this.traceId = Objects.requireNonNull(builder.traceId);
        this.model = builder.model;
        this.cacheStatus = Objects.requireNonNull(builder.cacheStatus);
        this.piiRedactedCount = builder.piiRedactedCount;
        this.promptTokens = builder.promptTokens;
        this.completionTokens = builder.completionTokens;
        this.estimatedCostUsd = normalizeCost(builder.estimatedCostUsd);
        this.latencyMs = Objects.requireNonNull(builder.latencyMs);
        this.statusCode = Objects.requireNonNull(builder.statusCode);
        this.project = Objects.requireNonNull(builder.project);
    }

    public static Builder builder() {
        return new Builder();
    }

    private static BigDecimal normalizeCost(BigDecimal cost) {
        return Objects.requireNonNull(cost)
                .setScale(COST_SCALE, RoundingMode.HALF_UP);
    }

    public static class Builder {

        private UUID traceId;
        private String model;
        private CacheStatus cacheStatus;

        private int piiRedactedCount = 0;
        private int promptTokens = 0;
        private int completionTokens = 0;

        private BigDecimal estimatedCostUsd = BigDecimal.ZERO;

        private Integer latencyMs;
        private Integer statusCode;
        private Project project;

        public Builder traceId(UUID traceId) {
            this.traceId = traceId;
            return this;
        }

        public Builder model(String model) {
            this.model = model;
            return this;
        }

        public Builder cacheStatus(CacheStatus cacheStatus) {
            this.cacheStatus = cacheStatus;
            return this;
        }

        public Builder piiRedactedCount(int count) {
            this.piiRedactedCount = count;
            return this;
        }

        public Builder promptTokens(int tokens) {
            this.promptTokens = tokens;
            return this;
        }

        public Builder completionTokens(int tokens) {
            this.completionTokens = tokens;
            return this;
        }

        public Builder estimatedCostUsd(BigDecimal cost) {
            this.estimatedCostUsd = cost;
            return this;
        }

        public Builder latencyMs(int latencyMs) {
            this.latencyMs = latencyMs;
            return this;
        }

        public Builder statusCode(int statusCode) {
            this.statusCode = statusCode;
            return this;
        }

        public Builder project(Project project) {
            this.project = project;
            return this;
        }

        public RequestLog build() {

            validateNonNegative("piiRedactedCount", piiRedactedCount);
            validateNonNegative("promptTokens", promptTokens);
            validateNonNegative("completionTokens", completionTokens);

            if (latencyMs == null || latencyMs < 0) {
                throw new IllegalArgumentException(
                        "latencyMs debe ser mayor o igual a cero"
                );
            }

            if (statusCode == null || statusCode < 100 || statusCode > 599) {
                throw new IllegalArgumentException(
                        "statusCode debe estar entre 100 y 599"
                );
            }

            if (estimatedCostUsd == null || estimatedCostUsd.signum() < 0) {
                throw new IllegalArgumentException(
                        "estimatedCostUsd debe ser mayor o igual a cero"
                );
            }

            return new RequestLog(this);
        }

        private static void validateNonNegative(String field, int value) {
            if (value < 0) {
                throw new IllegalArgumentException(
                        field + " debe ser mayor o igual a cero"
                );
            }
        }
    }

    @PrePersist
    private void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }

        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getTraceId() {
        return traceId;
    }

    public String getModel() {
        return model;
    }

    public CacheStatus getCacheStatus() {
        return cacheStatus;
    }

    public int getPiiRedactedCount() {
        return piiRedactedCount;
    }

    public int getPromptTokens() {
        return promptTokens;
    }

    public int getCompletionTokens() {
        return completionTokens;
    }

    public BigDecimal getEstimatedCostUsd() {
        return estimatedCostUsd;
    }

    public Integer getLatencyMs() {
        return latencyMs;
    }

    public Integer getStatusCode() {
        return statusCode;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Project getProject() {
        return project;
    }
}
