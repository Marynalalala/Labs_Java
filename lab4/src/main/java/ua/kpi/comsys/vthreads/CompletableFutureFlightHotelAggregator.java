package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Асинхронна модель: ланцюжки CompletableFuture, об'єднані через allOf(). */
public class CompletableFutureFlightHotelAggregator extends AbstractFlightHotelAggregator {

    private static final int DEFAULT_POOL_SIZE = 10;

    private final ExecutorService executor;

    public CompletableFutureFlightHotelAggregator() {
        this(SimulatedTravelProvider.defaultProviders(), DEFAULT_POOL_SIZE);
    }

    public CompletableFutureFlightHotelAggregator(List<TravelProvider> providers, int poolSize) {
        super(providers);
        if (poolSize <= 0) {
            throw new IllegalArgumentException("poolSize must be greater than 0");
        }
        this.executor = new ThreadPoolExecutor(poolSize, poolSize, 0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>());
    }

    @Override
    protected List<TravelOffer> fetchOffers(SearchQuery query) {
        List<CompletableFuture<List<TravelOffer>>> futures = providers.stream()
                .map(provider -> CompletableFuture
                        .supplyAsync(() -> provider.search(query), executor)
                        // Збій провайдера перетворюється на порожній список.
                        .exceptionally(error -> List.<TravelOffer>of()))
                .toList();

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        return futures.stream()
                .map(CompletableFuture::join)
                .flatMap(List::stream)
                .toList();
    }

    @Override
    public void close() {
        executor.shutdown();
    }
}