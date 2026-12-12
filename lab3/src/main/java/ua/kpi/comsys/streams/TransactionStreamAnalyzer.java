package ua.kpi.comsys.streams;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Gatherer;
import java.util.stream.Stream;

/**
 * Аналітика потоку транзакцій. Усі методи працюють і з нескінченними потоками,
 * бо використовують лише ледачі операції та короткого замикання.
 */
public class TransactionStreamAnalyzer {

    /**
     * Знаходить першу транзакцію, сума якої перевищує ліміт.
     *
     * @param stream    потік транзакцій (може бути нескінченним)
     * @param threshold ліміт
     * @return перша підходяща транзакція або Optional.empty()
     * @throws IllegalArgumentException якщо stream або threshold дорівнює null
     */
    public Optional<Transaction> findFirstHighValueTransaction(Stream<Transaction> stream,
                                                               BigDecimal threshold) {
        if (stream == null) {
            throw new IllegalArgumentException("stream cannot be null");
        }
        if (threshold == null) {
            throw new IllegalArgumentException("threshold cannot be null");
        }

        return stream
                .filter(Objects::nonNull)
                .filter(t -> Optional.ofNullable(t.amount())
                        .map(amount -> amount.compareTo(threshold) > 0)
                        .orElse(false))
                .findFirst();
    }

    /**
     * Збирає транзакції, поки їхня сумарна вартість не перевищує maxBudget.
     * Транзакція, яка б перевищила бюджет, до результату не потрапляє.
     *
     * @param stream    потік транзакцій (може бути нескінченним)
     * @param maxBudget максимальний сумарний бюджет
     * @return список транзакцій у межах бюджету
     * @throws IllegalArgumentException якщо stream або maxBudget дорівнює null
     */
    public List<Transaction> takeTransactionsUntilBudgetExceeded(Stream<Transaction> stream,
                                                                 BigDecimal maxBudget) {
        if (stream == null) {
            throw new IllegalArgumentException("stream cannot be null");
        }
        if (maxBudget == null) {
            throw new IllegalArgumentException("maxBudget cannot be null");
        }

        // Накопичувач суми (масив, бо лямбда може змінювати лише вміст, а не змінну).
        BigDecimal[] total = {BigDecimal.ZERO};

        return stream
                .filter(t -> t != null && t.amount() != null)
                .takeWhile(t -> {
                    total[0] = total[0].add(t.amount());
                    return total[0].compareTo(maxBudget) <= 0;
                })
                .toList();
    }

    /**
     * Ділить потік на батчі по batchSize елементів за допомогою власного Gatherer
     * і зупиняється після maxBatches батчів. Якщо скінченний потік закінчився раніше,
     * останній неповний батч також повертається.
     *
     * @param stream     потік транзакцій (може бути нескінченним)
     * @param batchSize  розмір батча (більше нуля)
     * @param maxBatches максимальна кількість батчів (більше нуля)
     * @return список батчів
     * @throws IllegalArgumentException якщо stream дорівнює null або параметри не більші за нуль
     */
    public List<List<Transaction>> processBatches(Stream<Transaction> stream,
                                                  int batchSize, int maxBatches) {
        if (stream == null) {
            throw new IllegalArgumentException("stream cannot be null");
        }
        if (batchSize <= 0) {
            throw new IllegalArgumentException("batchSize must be greater than 0");
        }
        if (maxBatches <= 0) {
            throw new IllegalArgumentException("maxBatches must be greater than 0");
        }

        return stream.gather(batchGatherer(batchSize, maxBatches)).toList();
    }

    /** Стан Gatherer: поточний батч і кількість уже виданих батчів. */
    private static final class BatchState {
        private final List<Transaction> current = new ArrayList<>();
        private int emitted = 0;
    }

    /** Послідовний Gatherer зі станом, який групує елементи в батчі й обмежує їх кількість. */
    private static Gatherer<Transaction, ?, List<Transaction>> batchGatherer(int batchSize,
                                                                             int maxBatches) {
        return Gatherer.<Transaction, BatchState, List<Transaction>>ofSequential(
                BatchState::new,
                (state, element, downstream) -> {
                    state.current.add(element);
                    if (state.current.size() < batchSize) {
                        return true;
                    }
                    boolean accepted = downstream.push(new ArrayList<>(state.current));
                    state.current.clear();
                    state.emitted++;
                    // false зупиняє обробку, тож нескінченний потік не зависає
                    return accepted && state.emitted < maxBatches;
                },
                (state, downstream) -> {
                    if (!state.current.isEmpty() && state.emitted < maxBatches) {
                        downstream.push(new ArrayList<>(state.current));
                    }
                });
    }
}