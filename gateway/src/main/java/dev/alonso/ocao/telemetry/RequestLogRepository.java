package dev.alonso.ocao.telemetry;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public interface RequestLogRepository extends JpaRepository<RequestLog, UUID> {
    @Query("""
        SELECT COALESCE(SUM(r.estimatedCostUsd), 0)
        FROM RequestLog r
        WHERE r.project.id = :projectId
          AND r.createdAt >= :startOfMonth
        """)
    BigDecimal sumEstimatedCostByProjectAndMonth(
            @Param("projectId") UUID projectId,
            @Param("startOfMonth") Instant startOfMonth
    );

}
