package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Спільний каркас: валідація, вимірювання часу та формування результату.
 * Сама стратегія паралельного опитування провайдерів реалізована в підкласах.
 */
public abstract class AbstractFlightHotelAggregator implements FlightHotelAggregator, AutoCloseable {

    protected final List<TravelProvider> providers;

    protected AbstractFlightHotelAggregator(List<TravelProvider> providers) {
        if (providers == null || providers.isEmpty()) {
            throw new IllegalArgumentException("providers cannot be null or empty");
        }
        this.providers = List.copyOf(providers);
    }

    @Override
    public final AggregatedResult aggregateOffers(SearchQuery query) {
        QueryValidator.validate(query);

        long start = System.nanoTime();
        List<TravelOffer> offers = fetchOffers(query);
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

        return new AggregatedResult("TRACE-FLIGHT-" + UUID.randomUUID(), query, offers, elapsedMs);
    }

    /** Паралельно опитує провайдерів і повертає пропозиції лише від успішних. */
    protected abstract List<TravelOffer> fetchOffers(SearchQuery query);

    /** Звільняє ресурси (пули потоків). */
    @Override
    public abstract void close();
}