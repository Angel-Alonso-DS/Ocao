package dev.alonso.ocao.telemetry;

import dev.alonso.ocao.ratelimit.BudgetExceededException;
import dev.alonso.ocao.security.Project;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;

@Service
public class BudgetService {
    private final RequestLogRepository requestLogRepository;

    public BudgetService(RequestLogRepository requestLogRepository) {
        this.requestLogRepository = requestLogRepository;
    }

    public void checkBudget(Project project) {
        BigDecimal budget = project.getMonthlyBudgetUsd();
        if (budget == null) {
            return; // null = sin tope mensual
        }

        Instant startOfMonth = YearMonth.now(ZoneOffset.UTC)
                .atDay(1)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        BigDecimal spent = requestLogRepository.sumEstimatedCostByProjectAndMonth(
                project.getId(),
                startOfMonth
        );

        if (spent.compareTo(budget) >= 0) {
            throw new BudgetExceededException(
                    "Monthly budget exceeded for project " + project.getId()
            );
        }
    }
}
