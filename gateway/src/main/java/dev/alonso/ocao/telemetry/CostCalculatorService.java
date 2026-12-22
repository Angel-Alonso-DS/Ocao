package dev.alonso.ocao.telemetry;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

@Service
public class CostCalculatorService {
    private record ModelPricing(BigDecimal inputPerMillion, BigDecimal outputPerMillion) {
    }

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(6, RoundingMode.HALF_UP);
    private static final BigDecimal DIVISOR = new BigDecimal(1_000_000);
    private static final ModelPricing FALLBACK =
            new ModelPricing(new BigDecimal("0.50"), new BigDecimal("1.50"));

    private final Map<String, ModelPricing> pricing = Map.of(
            "llama3.2:1b", new ModelPricing(new BigDecimal("0.50"), new BigDecimal("1.50"))
    );

    public BigDecimal calculateCost(String model,
                                    long promptTokens,
                                    long completionTokens,
                                    CacheStatus cacheStatus) {
        if (cacheStatus == CacheStatus.HIT || (promptTokens == 0 && completionTokens == 0))
            return ZERO;

        ModelPricing p = (model != null) ? pricing.getOrDefault(model, FALLBACK) : FALLBACK;

        BigDecimal inputCost = new BigDecimal(promptTokens).multiply(p.inputPerMillion());
        BigDecimal outputCost = new BigDecimal(completionTokens).multiply(p.outputPerMillion());

        return inputCost.add(outputCost).divide(DIVISOR, 6, RoundingMode.HALF_UP);
    }
}
