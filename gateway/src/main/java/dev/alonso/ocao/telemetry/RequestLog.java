package dev.alonso.ocao.telemetry;

import java.math.BigDecimal;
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
  private BigDecimal estimatedCostUSD;

  @Column(name = "latency_ms", nullable = false)
  private Integer latencyMs;

  @Column(name = "status_code", nullable = false)
  private Integer statusCode;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "project_id", nullable = false)
  private Project project;

  @PrePersist
  void prePersist() {
    if (id == null)
      id = UUID.randomUUID();
    if (createdAt == null)
      createdAt = Instant.now();
  }
}
