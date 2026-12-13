package ua.kpi.comsys.vthreads;

/** Агрегатор тарифів авіаперельотів та готелів. */
public interface FlightHotelAggregator {

    /**
     * Опитує провайдерів паралельно та об'єднує успішні відповіді.
     *
     * @param query пошуковий запит
     * @return підсумковий результат
     * @throws IllegalArgumentException якщо запит не проходить валідацію
     */
    AggregatedResult aggregateOffers(SearchQuery query);
}