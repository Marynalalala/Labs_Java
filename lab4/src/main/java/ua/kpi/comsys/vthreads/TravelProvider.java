package ua.kpi.comsys.vthreads;

import java.util.List;

/** Зовнішній провайдер пропозицій (SkyScanner, Booking, Expedia). */
public interface TravelProvider {

    /** Назва провайдера. */
    String name();

    /**
     * Шукає пропозиції. Метод блокуючий, як і справжній мережевий виклик.
     *
     * @param query пошуковий запит
     * @return список пропозицій
     * @throws RuntimeException якщо провайдер не відповів
     */
    List<TravelOffer> search(SearchQuery query);
}