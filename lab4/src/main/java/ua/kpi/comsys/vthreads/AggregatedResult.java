package ua.kpi.comsys.vthreads;

import java.util.List;

/** Підсумок агрегації: ідентифікатор, запит, об'єднані пропозиції та час виконання. */
public record AggregatedResult(String traceId, SearchQuery query,
                               List<TravelOffer> offers, long executionTimeMs) {
}