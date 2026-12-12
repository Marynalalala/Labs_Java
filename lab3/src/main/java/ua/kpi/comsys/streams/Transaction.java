package ua.kpi.comsys.streams;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Транзакція електронної комерції. */
public record Transaction(String transactionId, String category,
                          BigDecimal amount, LocalDateTime timestamp) {
}