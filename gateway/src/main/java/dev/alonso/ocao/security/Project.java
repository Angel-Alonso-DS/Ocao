package dev.alonso.ocao.security;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Positive;

@Entity
@Table(name = "projects")
public class Project {

  @Id
  private UUID id;

  @Column(nullable = false)
  private String name;

  @Column(name = "api_key_hash", nullable = false, unique = true, length = 64)
  private String apiKeyHash;

  @Column(name = "key_prefix", nullable = false, length = 12)
  private String keyPrefix;

  @Column(name = "rate_limit_rpm", nullable = false)
  @Positive
  private Integer rateLimitRpm;

  @Column(name = "monthly_budget_usd", precision = 10, scale = 4)
  private BigDecimal monthlyBudgetUsd;

  @Column(name = "is_active", nullable = false)
  private boolean isActive = true;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @PrePersist
  void prePersist() {
    if (id == null)
      id = UUID.randomUUID();
    if (createdAt == null)
      createdAt = Instant.now();
  }

  public UUID getId(){
    return id;
  }
  public String getName(){
    return name;
  }
  public String getApiKeyHash(){
    return apiKeyHash;
  }
  public String getKeyPrefix(){
    return keyPrefix;
  }
  public Integer getRateLimitRpm(){
    return rateLimitRpm;
  }
  public BigDecimal getMonthlyBudgetUsd(){
    return monthlyBudgetUsd;
  }
  public boolean isActive(){
    return isActive;
  }
  public Instant getCreatedAt(){
    return createdAt;
  }
}
