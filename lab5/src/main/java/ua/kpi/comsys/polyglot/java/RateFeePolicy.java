package ua.kpi.comsys.polyglot.java;

import java.math.BigDecimal;

/**
 * Політика комісії: відсоток та ознака VIP-клієнта.
 */
public record RateFeePolicy(BigDecimal feePercent, boolean isVip) {
}