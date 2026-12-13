package ua.kpi.comsys.vthreads;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Класична модель: пул ThreadPoolExecutor з обмеженою кількістю платформних потоків. */
public class ThreadPoolFlightHotelAggregator extends AbstractFlightHotelAggregator {

    private static final int DEFAULT_POOL_SIZE = 10;

    private final ExecutorService pool;

    public ThreadPoolFlightHotelAggregator() {
        this(SimulatedTravelProvider.defaultProviders(), DEFAULT_POOL_SIZE);
    }

    public ThreadPoolFlightHotelAggregator(List<TravelProvider> providers, int poolSize) {
        super(providers);
        if (poolSize <= 0) {
            throw new IllegalArgumentException("poolSize must be greater than 0");
        }
        this.pool = new ThreadPoolExecutor(poolSize, poolSize, 0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>());
    }

    @Override
    protected List<TravelOffer> fetchOffers(SearchQuery query) {
        List<Future<List<TravelOffer>>> futures = new ArrayList<>();
        for (TravelProvider provider : providers) {
            futures.add(pool.submit(() -> provider.search(query)));
        }

        List<TravelOffer> offers = new ArrayList<>();
        for (Future<List<TravelOffer>> future : futures) {
            try {
                offers.addAll(future.get());
            } catch (ExecutionException e) {
                // Провайдер повернув помилку: його результат ігнорується.
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return offers;
    }

    @Override
    public void close() {
        pool.shutdown();
    }
}