package dev.alonso.ocao.security;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "projects")
public class Project {

    private static final int API_KEY_HASH_LENGTH = 64;
    private static final int KEY_PREFIX_LENGTH = 12;
    private static final int BUDGET_SCALE = 4;

    private static final Pattern SHA256_PATTERN =
            Pattern.compile("^[a-f0-9]{64}$");

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false, length = 255)
    private String name;

    @NotBlank
    @Size(min = API_KEY_HASH_LENGTH, max = API_KEY_HASH_LENGTH)
    @Column(
            name = "api_key_hash",
            nullable = false,
            unique = true,
            length = API_KEY_HASH_LENGTH
    )
    private String apiKeyHash;

    @NotBlank
    @Size(max = KEY_PREFIX_LENGTH)
    @Column(
            name = "key_prefix",
            nullable = false,
            length = KEY_PREFIX_LENGTH
    )
    private String keyPrefix;

    @Positive
    @Column(name = "rate_limit_rpm", nullable = false)
    private int rateLimitRpm;

    @PositiveOrZero
    @Digits(integer = 6, fraction = BUDGET_SCALE)
    @Column(
            name = "monthly_budget_usd",
            precision = 10,
            scale = BUDGET_SCALE
    )
    private BigDecimal monthlyBudgetUsd;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Project() {
        // Required by JPA
    }

    public Project(
            String name,
            String apiKeyHash,
            String keyPrefix,
            int rateLimitRpm,
            BigDecimal monthlyBudgetUsd,
            boolean active
    ) {
        this.name = requireText(name, "name");
        this.apiKeyHash = validateApiKeyHash(apiKeyHash);
        this.keyPrefix = requireText(keyPrefix, "keyPrefix");

        this.rateLimitRpm = validateRateLimit(rateLimitRpm);
        this.monthlyBudgetUsd = validateBudget(monthlyBudgetUsd);
        this.active = active;
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " no puede ser null");

        if (value.isBlank()) {
            throw new IllegalArgumentException(
                    field + " no puede estar vacío"
            );
        }

        return value;
    }

    private static String validateApiKeyHash(String hash) {
        requireText(hash, "apiKeyHash");

        if (!SHA256_PATTERN.matcher(hash).matches()) {
            throw new IllegalArgumentException(
                    "apiKeyHash debe contener un hash SHA-256 hexadecimal de 64 caracteres"
            );
        }

        return hash;
    }

    private static int validateRateLimit(int rateLimitRpm) {
        if (rateLimitRpm <= 0) {
            throw new IllegalArgumentException(
                    "rateLimitRpm debe ser mayor que cero"
            );
        }

        return rateLimitRpm;
    }

    private static BigDecimal validateBudget(BigDecimal budget) {
        if (budget != null && budget.signum() < 0) {
            throw new IllegalArgumentException(
                    "monthlyBudgetUsd no puede ser negativo"
            );
        }

        return budget;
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

    public String getName() {
        return name;
    }

    // Acceso restringido al paquete de seguridad.
    String getApiKeyHash() {
        return apiKeyHash;
    }

    public String getKeyPrefix() {
        return keyPrefix;
    }

    public int getRateLimitRpm() {
        return rateLimitRpm;
    }

    public BigDecimal getMonthlyBudgetUsd() {
        return monthlyBudgetUsd;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}