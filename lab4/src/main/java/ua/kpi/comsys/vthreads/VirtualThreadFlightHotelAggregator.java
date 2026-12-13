package ua.kpi.comsys.vthreads;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Сучасна модель: кожен виклик провайдера виконується у власному віртуальному потоці. */
public class VirtualThreadFlightHotelAggregator extends AbstractFlightHotelAggregator {

    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public VirtualThreadFlightHotelAggregator() {
        this(SimulatedTravelProvider.defaultProviders());
    }

    public VirtualThreadFlightHotelAggregator(List<TravelProvider> providers) {
        super(providers);
    }

    @Override
    protected List<TravelOffer> fetchOffers(SearchQuery query) {
        List<Future<List<TravelOffer>>> futures = new ArrayList<>();
        for (TravelProvider provider : providers) {
            futures.add(executor.submit(() -> provider.search(query)));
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
        executor.close();
    }
}