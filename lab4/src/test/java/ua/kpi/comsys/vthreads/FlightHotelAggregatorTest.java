package ua.kpi.comsys.vthreads;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class FlightHotelAggregatorTest {

    /** Фабрика, що створює агрегатор з потрібною реалізацією. */
    interface AggregatorFactory {
        AbstractFlightHotelAggregator create(List<TravelProvider> providers);
    }

    /** Провайдер-заглушка: повертає задані пропозиції або кидає виняток. */
    record StubProvider(String name, List<TravelOffer> offers, boolean fails, long delayMs)
            implements TravelProvider {

        @Override
        public List<TravelOffer> search(SearchQuery query) {
            if (delayMs > 0) {
                try {
                    Thread.sleep(delayMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            if (fails) {
                throw new RuntimeException("Provider timeout");
            }
            return offers;
        }
    }

    static Stream<Arguments> factories() {
        return Stream.of(
                Arguments.of(Named.of("ThreadPoolExecutor",
                        (AggregatorFactory) p -> new ThreadPoolFlightHotelAggregator(p, 10))),
                Arguments.of(Named.of("CompletableFuture",
                        (AggregatorFactory) p -> new CompletableFutureFlightHotelAggregator(p, 10))),
                Arguments.of(Named.of("Virtual Threads",
                        (AggregatorFactory) VirtualThreadFlightHotelAggregator::new)));
    }

    private static TravelOffer offer(String provider, String price) {
        return new TravelOffer(provider, new BigDecimal(price), 4.5, provider + " offer");
    }

    private static StubProvider ok(String name, TravelOffer... offers) {
        return new StubProvider(name, List.of(offers), false, 0);
    }

    private static StubProvider failing(String name) {
        return new StubProvider(name, List.of(), true, 0);
    }

    private static SearchQuery validQuery() {
        return new SearchQuery("KBP", "LHR", LocalDate.now().plusDays(10));
    }

    // ---------- Поведінка агрегатора (для всіх трьох реалізацій) ----------

    @ParameterizedTest
    @MethodSource("factories")
    void mergesOffersFromAllProviders(AggregatorFactory factory) throws Exception {
        List<TravelProvider> providers = List.of(
                ok("A", offer("A", "100.00")),
                ok("B", offer("B", "200.00"), offer("B", "300.00")),
                ok("C", offer("C", "400.00")));
        try (var aggregator = factory.create(providers)) {
            AggregatedResult result = aggregator.aggregateOffers(validQuery());
            assertEquals(4, result.offers().size());
        }
    }

    @ParameterizedTest
    @MethodSource("factories")
    void resultContainsTraceIdQueryAndTime(AggregatorFactory factory) throws Exception {
        SearchQuery query = validQuery();
        try (var aggregator = factory.create(List.of(ok("A", offer("A", "100.00"))))) {
            AggregatedResult result = aggregator.aggregateOffers(query);
            assertNotNull(result.traceId());
            assertTrue(result.traceId().startsWith("TRACE-FLIGHT-"));
            assertEquals(query, result.query());
            assertTrue(result.executionTimeMs() >= 0);
        }
    }

    @ParameterizedTest
    @MethodSource("factories")
    void traceIdsAreUnique(AggregatorFactory factory) throws Exception {
        try (var aggregator = factory.create(List.of(ok("A", offer("A", "100.00"))))) {
            String first = aggregator.aggregateOffers(validQuery()).traceId();
            String second = aggregator.aggregateOffers(validQuery()).traceId();
            assertTrue(!first.equals(second));
        }
    }

    @ParameterizedTest
    @MethodSource("factories")
    void failedProvidersAreIgnored(AggregatorFactory factory) throws Exception {
        List<TravelProvider> providers = List.of(
                ok("A", offer("A", "100.00")),
                failing("B"),
                ok("C", offer("C", "300.00")));
        try (var aggregator = factory.create(providers)) {
            AggregatedResult result = aggregator.aggregateOffers(validQuery());
            assertEquals(2, result.offers().size());
        }
    }

    @ParameterizedTest
    @MethodSource("factories")
    void allProvidersFailingGivesEmptyResult(AggregatorFactory factory) throws Exception {
        List<TravelProvider> providers = List.of(failing("A"), failing("B"));
        try (var aggregator = factory.create(providers)) {
            AggregatedResult result = aggregator.aggregateOffers(validQuery());
            assertTrue(result.offers().isEmpty());
        }
    }

    @ParameterizedTest
    @MethodSource("factories")
    void invalidQueryIsRejectedByAggregator(AggregatorFactory factory) throws Exception {
        SearchQuery invalid = new SearchQuery("KBP", "KBP", LocalDate.now().plusDays(1));
        try (var aggregator = factory.create(List.of(ok("A", offer("A", "100.00"))))) {
            assertThrows(IllegalArgumentException.class, () -> aggregator.aggregateOffers(invalid));
        }
    }

    @ParameterizedTest
    @MethodSource("factories")
    void nullQueryIsRejectedByAggregator(AggregatorFactory factory) throws Exception {
        try (var aggregator = factory.create(List.of(ok("A", offer("A", "100.00"))))) {
            assertThrows(IllegalArgumentException.class, () -> aggregator.aggregateOffers(null));
        }
    }

    // ---------- Валідація запиту ----------

    @ParameterizedTest
    @ValueSource(strings = {"kbp", "KB", "KBPX", "K1P", "", "K P"})
    void invalidOriginIsRejected(String origin) {
        SearchQuery query = new SearchQuery(origin, "LHR", LocalDate.now().plusDays(5));
        assertThrows(IllegalArgumentException.class, () -> QueryValidator.validate(query));
    }

    @ParameterizedTest
    @ValueSource(strings = {"lhr", "LH", "LHRX", "L2R", "", "L R"})
    void invalidDestinationIsRejected(String destination) {
        SearchQuery query = new SearchQuery("KBP", destination, LocalDate.now().plusDays(5));
        assertThrows(IllegalArgumentException.class, () -> QueryValidator.validate(query));
    }

    @Test
    void nullOriginIsRejected() {
        SearchQuery query = new SearchQuery(null, "LHR", LocalDate.now().plusDays(5));
        assertThrows(IllegalArgumentException.class, () -> QueryValidator.validate(query));
    }

    @Test
    void nullDestinationIsRejected() {
        SearchQuery query = new SearchQuery("KBP", null, LocalDate.now().plusDays(5));
        assertThrows(IllegalArgumentException.class, () -> QueryValidator.validate(query));
    }

    @Test
    void sameOriginAndDestinationIsRejected() {
        SearchQuery query = new SearchQuery("KBP", "KBP", LocalDate.now().plusDays(5));
        assertThrows(IllegalArgumentException.class, () -> QueryValidator.validate(query));
    }

    @Test
    void nullDateIsRejected() {
        SearchQuery query = new SearchQuery("KBP", "LHR", null);
        assertThrows(IllegalArgumentException.class, () -> QueryValidator.validate(query));
    }

    @Test
    void pastDateIsRejected() {
        SearchQuery query = new SearchQuery("KBP", "LHR", LocalDate.now().minusDays(1));
        assertThrows(IllegalArgumentException.class, () -> QueryValidator.validate(query));
    }

    @Test
    void dateMoreThanOneYearAheadIsRejected() {
        SearchQuery query = new SearchQuery("KBP", "LHR", LocalDate.now().plusYears(1).plusDays(1));
        assertThrows(IllegalArgumentException.class, () -> QueryValidator.validate(query));
    }

    @Test
    void todayAndOneYearAheadAreAccepted() {
        QueryValidator.validate(new SearchQuery("KBP", "LHR", LocalDate.now()));
        QueryValidator.validate(new SearchQuery("KBP", "LHR", LocalDate.now().plusYears(1)));
    }

    @Test
    void nullQueryIsRejectedByValidator() {
        assertThrows(IllegalArgumentException.class, () -> QueryValidator.validate(null));
    }

    // ---------- Симульований провайдер ----------

    @Test
    void simulatedProviderReturnsOffersInAllowedRanges() {
        var provider = new SimulatedTravelProvider("TestProvider", 1, 2, 0.0);
        List<TravelOffer> offers = provider.search(validQuery());
        assertTrue(!offers.isEmpty());
        for (TravelOffer offer : offers) {
            assertEquals("TestProvider", offer.providerName());
            assertTrue(offer.price().compareTo(new BigDecimal("50.00")) >= 0);
            assertTrue(offer.price().compareTo(new BigDecimal("2500.00")) <= 0);
            assertTrue(offer.rating() >= 1.0 && offer.rating() <= 5.0);
        }
    }

    @Test
    void simulatedProviderThrowsProviderTimeoutWhenAlwaysFailing() {
        var provider = new SimulatedTravelProvider("TestProvider", 1, 2, 1.0);
        RuntimeException error = assertThrows(RuntimeException.class,
                () -> provider.search(validQuery()));
        assertEquals("Provider timeout", error.getMessage());
    }

    @Test
    void defaultProvidersAreNotEmpty() {
        assertTrue(SimulatedTravelProvider.defaultProviders().size() >= 3);
    }

    // ---------- Конструктори агрегаторів ----------

    @Test
    void emptyProvidersListIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new ThreadPoolFlightHotelAggregator(List.of(), 10));
        assertThrows(IllegalArgumentException.class,
                () -> new CompletableFutureFlightHotelAggregator(List.of(), 10));
        assertThrows(IllegalArgumentException.class,
                () -> new VirtualThreadFlightHotelAggregator(List.of()));
    }

    @Test
    void nonPositivePoolSizeIsRejected() {
        List<TravelProvider> providers = List.of(ok("A", offer("A", "100.00")));
        assertThrows(IllegalArgumentException.class,
                () -> new ThreadPoolFlightHotelAggregator(providers, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new CompletableFutureFlightHotelAggregator(providers, -1));
    }

    // ---------- Перцентилі бенчмарку ----------

    @Test
    void percentileUsesNearestRank() {
        long[] nanos = new long[100];
        for (int i = 0; i < 100; i++) {
            nanos[i] = (i + 1) * 1_000_000L;
        }
        assertEquals(50.0, PerformanceBenchmarkMain.percentile(nanos, 50), 0.0001);
        assertEquals(95.0, PerformanceBenchmarkMain.percentile(nanos, 95), 0.0001);
        assertEquals(99.0, PerformanceBenchmarkMain.percentile(nanos, 99), 0.0001);
    }

    @Test
    void percentileOfEmptyArrayIsZero() {
        assertEquals(0.0, PerformanceBenchmarkMain.percentile(new long[0], 95), 0.0001);
    }

    // ---------- Конкурентність віртуальних потоків ----------

    @Test
    @Timeout(30)
    void virtualThreadsHandleManyConcurrentRequests() throws Exception {
        List<TravelProvider> providers = List.of(
                new StubProvider("A", List.of(offer("A", "100.00")), false, 50),
                new StubProvider("B", List.of(offer("B", "200.00")), false, 50),
                new StubProvider("C", List.of(offer("C", "300.00")), false, 50));
        int requests = 2_000;
        try (var aggregator = new VirtualThreadFlightHotelAggregator(providers);
             ExecutorService clients = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<AggregatedResult>> futures = new ArrayList<>();
            for (int i = 0; i < requests; i++) {
                futures.add(clients.submit(() -> aggregator.aggregateOffers(validQuery())));
            }
            for (Future<AggregatedResult> future : futures) {
                assertEquals(3, future.get().offers().size());
            }
        }
    }
}