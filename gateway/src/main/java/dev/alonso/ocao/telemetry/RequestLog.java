package dev.alonso.ocao.telemetry;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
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
import jakarta.validation.constraints.PositiveOrZero;

@Entity
@Table(name = "request_logs")
public class RequestLog {
    @Id
    private UUID id;
    @Column(name = "trace_id", nullable = false)
    private UUID traceId;
    @Column(name = "model", length = 255)
    private String model;
    @Enumerated(EnumType.STRING)
    @Column(name = "cache_status", nullable = false, length = 16)
    private CacheStatus cacheStatus;
    @Column(name = "pii_redacted_count", nullable = false)
    private Integer piiRedactedCount = 0;
    @Column(name = "prompt_tokens", nullable = false)
    private Integer promptTokens = 0;
    @Column(name = "completion_tokens", nullable = false)
    private Integer completionTokens = 0;
    @Column(name = "estimated_cost_usd", nullable = false, precision = 12, scale = 6)
    @PositiveOrZero
    private BigDecimal estimatedCostUsd;
    @Column(name = "latency_ms", nullable = false)
    private Integer latencyMs;
    @Column(name = "status_code", nullable = false)
    private Integer statusCode;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    protected RequestLog() {}

    private RequestLog(BuilderRequestLog builder) {
        this.traceId = builder.traceId;
        this.model = builder.model;
        this.cacheStatus = builder.cacheStatus;
        this.piiRedactedCount = builder.piiRedactedCount;
        this.promptTokens = builder.promptTokens;
        this.completionTokens = builder.completionTokens;
        this.estimatedCostUsd = builder.estimatedCostUsd;
        this.latencyMs = builder.latencyMs;
        this.statusCode = builder.statusCode;
        this.project = builder.project;
    }

    public static BuilderRequestLog builder() {
        return new BuilderRequestLog();
    }

    public static class BuilderRequestLog {
        private UUID traceId;
        private String model;
        private CacheStatus cacheStatus;
        private Integer piiRedactedCount;
        private Integer promptTokens;
        private Integer completionTokens;
        private BigDecimal estimatedCostUsd;
        private Integer latencyMs;
        private Integer statusCode;
        private Project project;


        public BuilderRequestLog traceId(UUID traceId) {
            this.traceId = traceId;
            return this;
        }

        public BuilderRequestLog model(String model) {
            this.model = model;
            return this;
        }

        public BuilderRequestLog cacheStatus(CacheStatus cacheStatus) {
            this.cacheStatus = cacheStatus;
            return this;
        }

        public BuilderRequestLog piiRedactedCount(Integer piiRedactedCount) {
            this.piiRedactedCount = piiRedactedCount;
            return this;
        }

        public BuilderRequestLog promptTokens(Integer promptTokens) {
            this.promptTokens = promptTokens;
            return this;
        }

        public BuilderRequestLog completionTokens(Integer completionTokens) {
            this.completionTokens = completionTokens;
            return this;
        }

        public BuilderRequestLog estimatedCostUsd(BigDecimal estimatedCostUsd) {
            this.estimatedCostUsd = estimatedCostUsd;
            return this;
        }

        public BuilderRequestLog latencyMs(Integer latencyMs) {
            this.latencyMs = latencyMs;
            return this;
        }

        public BuilderRequestLog statusCode(Integer statusCode) {
            this.statusCode = statusCode;
            return this;
        }

        public BuilderRequestLog project(Project project) {
            this.project = project;
            return this;
        }

        public RequestLog build() {
            if (this.traceId == null) throw new IllegalArgumentException("'traceId' debe de tener un valor valido");
            if (this.cacheStatus == null) throw new IllegalArgumentException("'cacheStatus' debe de tener un valor valido");
            if (this.latencyMs == null) throw new IllegalArgumentException("'latencyMs' debe de tener un valor valido");
            if (this.statusCode == null) throw new IllegalArgumentException("'statusCode' debe de tener un valor valido");
            if (this.project == null) throw new IllegalArgumentException("'project' debe de tener un valor valido");


            if (this.estimatedCostUsd == null) this.estimatedCostUsd = BigDecimal.ZERO.setScale(6, RoundingMode.HALF_UP);
            if (this.piiRedactedCount == null) this.piiRedactedCount = 0;
            if (this.promptTokens == null) this.promptTokens = 0;
            if (this.completionTokens == null) this.completionTokens = 0;

            return new RequestLog(this);
        }

    }

    @PrePersist
    void prePersist() {
        if (id == null)
            id = UUID.randomUUID();
        if (createdAt == null)
            createdAt = Instant.now();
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

    public Integer getPiiRedactedCount() {
        return piiRedactedCount;
    }

    public Integer getPromptTokens() {
        return promptTokens;
    }

    public Integer getCompletionTokens() {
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
