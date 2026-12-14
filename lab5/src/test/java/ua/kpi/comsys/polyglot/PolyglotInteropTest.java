package ua.kpi.comsys.polyglot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ua.kpi.comsys.polyglot.java.ConversionRequest;
import ua.kpi.comsys.polyglot.java.JavaRateRepository;
import ua.kpi.comsys.polyglot.java.RateFeePolicy;
import ua.kpi.comsys.polyglot.kotlin.CurrencyRiskProcessor;
import ua.kpi.comsys.polyglot.kotlin.JavaRateRepositoryExtensionsKt;

class PolyglotInteropTest {

    private JavaRateRepository repository;
    private CurrencyRiskProcessor processor;

    @BeforeEach
    void setUp() {
        repository = new JavaRateRepository();
        processor = new CurrencyRiskProcessor(repository);
    }

    @AfterEach
    void tearDown() {
        processor.close();
    }

    private static void assertDecimal(String expected, BigDecimal actual) {
        assertNotNull(actual);
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                "expected " + expected + " but was " + actual);
    }

    private static ConversionRequest request(String from, String to, String amount) {
        return new ConversionRequest(from, to, new BigDecimal(amount));
    }

    // ---------- Java records ----------

    @Test
    void conversionRequestRejectsNullSourceCurrency() {
        assertThrows(NullPointerException.class,
                () -> new ConversionRequest(null, "EUR", BigDecimal.TEN));
    }

    @Test
    void conversionRequestRejectsNullTargetCurrency() {
        assertThrows(NullPointerException.class,
                () -> new ConversionRequest("USD", null, BigDecimal.TEN));
    }

    @Test
    void conversionRequestRejectsNullAmount() {
        assertThrows(IllegalArgumentException.class,
                () -> new ConversionRequest("USD", "EUR", null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "-0.01"})
    void conversionRequestRejectsNonPositiveAmount(String amount) {
        assertThrows(IllegalArgumentException.class,
                () -> new ConversionRequest("USD", "EUR", new BigDecimal(amount)));
    }

    @Test
    void conversionRequestAcceptsPositiveAmount() {
        ConversionRequest request = request("USD", "EUR", "10.50");
        assertEquals("USD", request.sourceCurrency());
        assertEquals("EUR", request.targetCurrency());
        assertDecimal("10.50", request.amount());
    }

    // ---------- Java repository ----------

    @Test
    void repositoryReturnsKnownRate() {
        assertDecimal("0.92", repository.findExchangeRate("USD", "EUR"));
    }

    @Test
    void repositoryReturnsNullForUnknownPair() {
        assertNull(repository.findExchangeRate("GBP", "JPY"));
    }

    @Test
    void repositoryLookupIsCaseInsensitive() {
        assertDecimal("0.92", repository.findExchangeRate("usd", "eur"));
    }

    @Test
    void repositoryImitatesDatabaseLatency() {
        long start = System.nanoTime();
        repository.findExchangeRate("USD", "EUR");
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        assertTrue(elapsedMs >= 140, "latency was " + elapsedMs + " ms");
    }

    @Test
    void feePolicyIsOnePercentAndVipFlagDependsOnTier() {
        RateFeePolicy standard = repository.getFeePolicy("STANDARD");
        assertDecimal("0.01", standard.feePercent());
        assertFalse(standard.isVip());
        assertTrue(repository.getFeePolicy("vip").isVip());
    }

    // ---------- Kotlin extension function ----------

    @Test
    void extensionFunctionIsCallableAsStaticMethodOfKtClass() {
        assertEquals("[PROVIDER: FX-RISK-25]", JavaRateRepositoryExtensionsKt.formattedHeader(repository));
    }

    // ---------- Kotlin service via Java-friendly facade ----------

    @Test
    void convertsWithDefaultArguments() {
        List<BigDecimal> result = processor.convertBatchAsync(List.of(request("USD", "EUR", "100.00"))).join();
        assertEquals(1, result.size());
        assertDecimal("92.92", result.get(0));
    }

    @Test
    void unknownPairUsesDefaultFallbackRateOfOne() {
        List<BigDecimal> result = processor.convertBatchAsync(List.of(request("GBP", "JPY", "40.00"))).join();
        assertDecimal("40.40", result.get(0));
    }

    @Test
    void unknownPairUsesCustomFallbackRate() {
        List<BigDecimal> result = processor
                .convertBatchAsync(List.of(request("GBP", "JPY", "10.00")), new BigDecimal("2"))
                .join();
        assertDecimal("20.20", result.get(0));
    }

    @Test
    void resultsKeepRequestOrder() {
        List<ConversionRequest> requests = List.of(
                request("USD", "EUR", "100.00"),
                request("EUR", "UAH", "250.00"),
                request("UAH", "USD", "5000.00"));
        List<BigDecimal> result = processor.convertBatchAsync(requests).join();
        assertEquals(3, result.size());
        assertDecimal("92.92", result.get(0));
        assertDecimal("11387.75", result.get(1));
        assertDecimal("121.705", result.get(2));
    }

    @Test
    void emptyBatchGivesEmptyResult() {
        assertTrue(processor.convertBatchAsync(List.of()).join().isEmpty());
    }

    @Test
    void nonPositiveFallbackRateIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.convertBatchAsync(List.of(), BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> processor.convertBatchAsync(List.of(), new BigDecimal("-1")));
    }

    // ---------- Static facade (@JvmStatic, no .Companion) ----------

    @Test
    void staticFacadeWorksWithoutCompanion() {
        List<BigDecimal> result = CurrencyRiskProcessor
                .convertAsync(repository, List.of(request("USD", "EUR", "100.00")))
                .join();
        assertDecimal("92.92", result.get(0));
    }

    @Test
    void staticFacadeRejectsInvalidFallbackRate() {
        assertThrows(IllegalArgumentException.class,
                () -> CurrencyRiskProcessor.convertAsync(repository, List.of(), BigDecimal.ZERO));
    }

    // ---------- Parallelism on virtual threads ----------

    @Test
    @Timeout(30)
    void requestsAreProcessedInParallel() {
        List<ConversionRequest> requests = IntStream.range(0, 50)
                .mapToObj(i -> request("USD", "EUR", "10.00"))
                .toList();
        long start = System.nanoTime();
        List<BigDecimal> result = processor.convertBatchAsync(requests).join();
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        assertEquals(50, result.size());
        // sequentially 50 lookups would take at least 50 * 150 ms = 7500 ms
        assertTrue(elapsedMs < 4000, "took " + elapsedMs + " ms");
    }

    @Test
    @Timeout(30)
    void repositoryIsCalledOnVirtualThreads() {
        List<Boolean> virtualFlags = new CopyOnWriteArrayList<>();
        JavaRateRepository spy = new JavaRateRepository() {
            @Override
            public BigDecimal findExchangeRate(String from, String to) {
                virtualFlags.add(Thread.currentThread().isVirtual());
                return super.findExchangeRate(from, to);
            }
        };
        CurrencyRiskProcessor spyProcessor = new CurrencyRiskProcessor(spy);
        try {
            List<ConversionRequest> requests = List.of(
                    request("USD", "EUR", "1.00"),
                    request("EUR", "USD", "1.00"),
                    request("USD", "UAH", "1.00"));
            spyProcessor.convertBatchAsync(requests).join();
        } finally {
            spyProcessor.close();
        }
        assertEquals(3, virtualFlags.size());
        assertTrue(virtualFlags.stream().allMatch(Boolean::booleanValue));
    }
}