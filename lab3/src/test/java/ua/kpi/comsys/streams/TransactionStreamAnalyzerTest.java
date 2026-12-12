package ua.kpi.comsys.streams;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Тести TransactionStreamAnalyzer: скінченні та нескінченні потоки, Gatherer, валідація. */
class TransactionStreamAnalyzerTest {

    private static final LocalDateTime TIME = LocalDateTime.of(2026, 1, 1, 12, 0);

    private TransactionStreamAnalyzer analyzer;

    @BeforeEach
    void setUp() {
        analyzer = new TransactionStreamAnalyzer();
    }

    private static Transaction tx(int id, int amount) {
        return new Transaction("T" + id, "books", BigDecimal.valueOf(amount), TIME);
    }

    /** Нескінченний потік: суми 1, 2, 3, 4, ... */
    private static Stream<Transaction> growingAmounts() {
        return Stream.iterate(1, i -> i + 1).map(i -> tx(i, i));
    }

    /** Нескінченний потік із однаковою сумою 10. */
    private static Stream<Transaction> constantAmounts() {
        AtomicInteger counter = new AtomicInteger();
        return Stream.generate(() -> tx(counter.incrementAndGet(), 10));
    }

    // findFirstHighValueTransaction

    @Test
    @Timeout(2)
    void findFirstHighValueWorksOnInfiniteStream() {
        Optional<Transaction> result =
                analyzer.findFirstHighValueTransaction(growingAmounts(), BigDecimal.valueOf(100));
        assertTrue(result.isPresent());
        assertEquals("T101", result.map(Transaction::transactionId).orElseThrow());
    }

    @Test
    void findFirstHighValueWorksOnFiniteStream() {
        Optional<Transaction> result = analyzer.findFirstHighValueTransaction(
                Stream.of(tx(1, 5), tx(2, 50), tx(3, 500)), BigDecimal.valueOf(10));
        assertEquals("T2", result.map(Transaction::transactionId).orElseThrow());
    }

    @Test
    void findFirstHighValueReturnsEmptyWhenNothingMatches() {
        Optional<Transaction> result = analyzer.findFirstHighValueTransaction(
                Stream.of(tx(1, 5), tx(2, 6)), BigDecimal.valueOf(10));
        assertFalse(result.isPresent());
    }

    @Test
    void findFirstHighValueThresholdIsExclusive() {
        Optional<Transaction> result = analyzer.findFirstHighValueTransaction(
                Stream.of(tx(1, 10)), BigDecimal.valueOf(10));
        assertTrue(result.isEmpty());
    }

    @Test
    void findFirstHighValueSkipsNullElementsAndNullAmounts() {
        Transaction withoutAmount = new Transaction("X", "books", null, TIME);
        Optional<Transaction> result = analyzer.findFirstHighValueTransaction(
                Stream.of(null, withoutAmount, tx(3, 99)), BigDecimal.valueOf(10));
        assertEquals("T3", result.map(Transaction::transactionId).orElseThrow());
    }

    @Test
    void findFirstHighValueNullStreamThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> analyzer.findFirstHighValueTransaction(null, BigDecimal.TEN));
    }

    @Test
    void findFirstHighValueNullThresholdThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> analyzer.findFirstHighValueTransaction(Stream.of(tx(1, 1)), null));
    }

    // takeTransactionsUntilBudgetExceeded

    @Test
    @Timeout(2)
    void takeUntilBudgetWorksOnInfiniteStream() {
        // 1+2+3+4 = 10 (у межах), +5 = 15 (перевищує)
        List<Transaction> result =
                analyzer.takeTransactionsUntilBudgetExceeded(growingAmounts(), BigDecimal.TEN);
        assertEquals(4, result.size());
        assertEquals("T4", result.get(3).transactionId());
    }

    @Test
    @Timeout(2)
    void takeUntilBudgetStopsBeforeExceedingOnConstantStream() {
        List<Transaction> result =
                analyzer.takeTransactionsUntilBudgetExceeded(constantAmounts(), BigDecimal.valueOf(35));
        assertEquals(3, result.size());
    }

    @Test
    void takeUntilBudgetReturnsAllWhenFiniteStreamFitsBudget() {
        List<Transaction> result = analyzer.takeTransactionsUntilBudgetExceeded(
                Stream.of(tx(1, 1), tx(2, 2)), BigDecimal.valueOf(100));
        assertEquals(2, result.size());
    }

    @Test
    void takeUntilBudgetReturnsEmptyWhenFirstExceeds() {
        List<Transaction> result = analyzer.takeTransactionsUntilBudgetExceeded(
                Stream.of(tx(1, 500)), BigDecimal.valueOf(100));
        assertTrue(result.isEmpty());
    }

    @Test
    void takeUntilBudgetSkipsNullElements() {
        List<Transaction> result = analyzer.takeTransactionsUntilBudgetExceeded(
                Stream.of(tx(1, 1), null, tx(2, 2)), BigDecimal.valueOf(100));
        assertEquals(2, result.size());
    }

    @Test
    void takeUntilBudgetNullStreamThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> analyzer.takeTransactionsUntilBudgetExceeded(null, BigDecimal.TEN));
    }

    @Test
    void takeUntilBudgetNullBudgetThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> analyzer.takeTransactionsUntilBudgetExceeded(Stream.of(tx(1, 1)), null));
    }

    // processBatches (власний Gatherer)

    @Test
    @Timeout(2)
    void processBatchesStopsAfterMaxBatchesOnInfiniteStream() {
        List<List<Transaction>> result = analyzer.processBatches(constantAmounts(), 3, 4);
        assertEquals(4, result.size());
        result.forEach(batch -> assertEquals(3, batch.size()));
    }

    @Test
    @Timeout(2)
    void processBatchesKeepsOrderOfElements() {
        List<List<Transaction>> result = analyzer.processBatches(growingAmounts(), 2, 2);
        assertEquals("T1", result.get(0).get(0).transactionId());
        assertEquals("T2", result.get(0).get(1).transactionId());
        assertEquals("T3", result.get(1).get(0).transactionId());
        assertEquals("T4", result.get(1).get(1).transactionId());
    }

    @Test
    @Timeout(2)
    void processBatchesWithSingleBatch() {
        List<List<Transaction>> result = analyzer.processBatches(growingAmounts(), 5, 1);
        assertEquals(1, result.size());
        assertEquals(5, result.get(0).size());
    }

    @Test
    void processBatchesIncludesIncompleteLastBatchOfFiniteStream() {
        List<List<Transaction>> result = analyzer.processBatches(
                Stream.of(tx(1, 1), tx(2, 2), tx(3, 3), tx(4, 4), tx(5, 5)), 2, 10);
        assertEquals(3, result.size());
        assertEquals(1, result.get(2).size());
    }

    @Test
    void processBatchesFiniteStreamWithExactMultiple() {
        List<List<Transaction>> result = analyzer.processBatches(
                Stream.of(tx(1, 1), tx(2, 2), tx(3, 3), tx(4, 4)), 2, 10);
        assertEquals(2, result.size());
    }

    @Test
    void processBatchesEmptyStreamReturnsEmptyList() {
        assertTrue(analyzer.processBatches(Stream.empty(), 3, 3).isEmpty());
    }

    @Test
    void processBatchesNullStreamThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> analyzer.processBatches(null, 2, 2));
    }

    @Test
    void processBatchesZeroBatchSizeThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> analyzer.processBatches(Stream.of(tx(1, 1)), 0, 2));
    }

    @Test
    void processBatchesNegativeBatchSizeThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> analyzer.processBatches(Stream.of(tx(1, 1)), -1, 2));
    }

    @Test
    void processBatchesZeroMaxBatchesThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> analyzer.processBatches(Stream.of(tx(1, 1)), 2, 0));
    }

    @Test
    void processBatchesNegativeMaxBatchesThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> analyzer.processBatches(Stream.of(tx(1, 1)), 2, -1));
    }
}