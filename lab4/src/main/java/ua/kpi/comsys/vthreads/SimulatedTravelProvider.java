package ua.kpi.comsys.vthreads;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Провайдер, що імітує мережеве I/O: блокуюча затримка через Thread.sleep()
 * та випадковий збій RuntimeException("Provider timeout").
 */
public class SimulatedTravelProvider implements TravelProvider {

    private static final int DEFAULT_MIN_DELAY_MS = 200;
    private static final int DEFAULT_MAX_DELAY_MS = 800;
    private static final double DEFAULT_FAILURE_PROBABILITY = 0.15;

    private final String name;
    private final int minDelayMs;
    private final int maxDelayMs;
    private final double failureProbability;

    /** Провайдер із параметрами із завдання: затримка 200-800 мс, збій у 15% випадків. */
    public SimulatedTravelProvider(String name) {
        this(name, DEFAULT_MIN_DELAY_MS, DEFAULT_MAX_DELAY_MS, DEFAULT_FAILURE_PROBABILITY);
    }

    public SimulatedTravelProvider(String name, int minDelayMs, int maxDelayMs,
                                   double failureProbability) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name cannot be null or blank");
        }
        if (minDelayMs < 0 || maxDelayMs < minDelayMs) {
            throw new IllegalArgumentException("delay range is invalid");
        }
        if (failureProbability < 0.0 || failureProbability > 1.0) {
            throw new IllegalArgumentException("failureProbability must be in [0, 1]");
        }
        this.name = name;
        this.minDelayMs = minDelayMs;
        this.maxDelayMs = maxDelayMs;
        this.failureProbability = failureProbability;
    }

    /** Три провайдери зі специфікації. */
    public static List<TravelProvider> defaultProviders() {
        return List.of(
                new SimulatedTravelProvider("SkyScanner"),
                new SimulatedTravelProvider("Booking"),
                new SimulatedTravelProvider("Expedia"));
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public List<TravelOffer> search(SearchQuery query) {
        ThreadLocalRandom random = ThreadLocalRandom.current();

        try {
            Thread.sleep(random.nextInt(minDelayMs, maxDelayMs + 1));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Provider interrupted", e);
        }

        if (random.nextDouble() < failureProbability) {
            throw new RuntimeException("Provider timeout");
        }

        int count = random.nextInt(1, 4);
        List<TravelOffer> offers = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            // Ціна [50.00, 2500.00] USD, рейтинг [1.0, 5.0]
            BigDecimal price = BigDecimal.valueOf(random.nextDouble(50.0, 2500.0))
                    .setScale(2, RoundingMode.HALF_UP);
            double rating = Math.round(random.nextDouble(1.0, 5.0) * 10) / 10.0;
            String details = name + ": " + query.origin() + " -> " + query.destination()
                    + " on " + query.date();
            offers.add(new TravelOffer(name, price, rating, details));
        }
        return offers;
    }
}