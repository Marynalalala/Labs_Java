package ua.kpi.comsys.polyglot.java;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.jspecify.annotations.Nullable;

/**
 * Базовий репозиторій курсів валют, що імітує блокуючий запит до бази даних.
 */
public class JavaRateRepository {

    public static final String MODULE_CODE = "FX-RISK-25";

    private final Map<String, BigDecimal> rates = Map.ofEntries(
            Map.entry("USD->EUR", new BigDecimal("0.92")),
            Map.entry("EUR->USD", new BigDecimal("1.09")),
            Map.entry("USD->UAH", new BigDecimal("41.50")),
            Map.entry("UAH->USD", new BigDecimal("0.0241")),
            Map.entry("EUR->UAH", new BigDecimal("45.10")),
            Map.entry("UAH->EUR", new BigDecimal("0.0222")),
            Map.entry("USD->GBP", new BigDecimal("0.79")),
            Map.entry("GBP->USD", new BigDecimal("1.27")));

    /**
     * Шукає курс обміну. Затримка запиту 150-250 мс.
     *
     * @return курс або {@code null}, якщо пара валют невідома
     */
    public @Nullable BigDecimal findExchangeRate(String from, String to) {
        imitateDatabaseLatency();
        return rates.get(key(from, to));
    }

    /**
     * Повертає політику комісії. Ніколи не повертає null.
     */
    public RateFeePolicy getFeePolicy(String clientTier) {
        return new RateFeePolicy(new BigDecimal("0.01"), "VIP".equalsIgnoreCase(clientTier));
    }

    private static String key(String from, String to) {
        return (from + "->" + to).toUpperCase(Locale.ROOT);
    }

    private static void imitateDatabaseLatency() {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextLong(150, 251));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while querying exchange rate", e);
        }
    }
}