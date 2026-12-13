package ua.kpi.comsys.vthreads;

import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Навантажувальний бенчмарк трьох підходів: ThreadPoolExecutor, CompletableFuture, Virtual Threads.
 * Параметри (необов'язкові): -Prequests, -Pwarmup, -Ppool у Gradle.
 */
public final class PerformanceBenchmarkMain {

    private static final String REPORT_FILE = "benchmark-report.md";

    private PerformanceBenchmarkMain() {
    }

    /** Метрики одного підходу. */
    record BenchmarkResult(String approach, double totalSeconds, double throughput,
                           double p50, double p95, double p99, int peakThreads, long heapMb) {
    }

    public static void main(String[] args) throws Exception {
        int requests = Integer.getInteger("bench.requests", 10_000);
        int warmup = Integer.getInteger("bench.warmup", 1_000);
        int poolSize = Integer.getInteger("bench.pool", 10);
        if (requests <= 0 || warmup < 0 || poolSize <= 0) {
            throw new IllegalArgumentException("requests and pool must be > 0, warmup must be >= 0");
        }

        SearchQuery query = new SearchQuery("KBP", "LHR", LocalDate.now().plusDays(30));
        List<BenchmarkResult> results = new ArrayList<>();

        try (var aggregator = new ThreadPoolFlightHotelAggregator(
                SimulatedTravelProvider.defaultProviders(), poolSize)) {
            results.add(run("ThreadPoolExecutor", aggregator, query, warmup, requests));
        }
        try (var aggregator = new CompletableFutureFlightHotelAggregator(
                SimulatedTravelProvider.defaultProviders(), poolSize)) {
            results.add(run("CompletableFuture", aggregator, query, warmup, requests));
        }
        try (var aggregator = new VirtualThreadFlightHotelAggregator(
                SimulatedTravelProvider.defaultProviders())) {
            results.add(run("Virtual Threads", aggregator, query, warmup, requests));
        }

        String report = buildReport(results, requests, warmup, poolSize);
        System.out.println();
        System.out.println(report);
        Path file = Path.of(REPORT_FILE);
        Files.writeString(file, report);
        System.out.println("Report saved to " + file.toAbsolutePath());
    }

    private static BenchmarkResult run(String approach, FlightHotelAggregator aggregator,
                                       SearchQuery query, int warmup, int requests)
            throws InterruptedException, ExecutionException {
        System.out.printf("[%s] warm-up: %d requests...%n", approach, warmup);
        runLoad(aggregator, query, warmup);

        System.gc();
        var threadBean = ManagementFactory.getThreadMXBean();
        threadBean.resetPeakThreadCount();

        System.out.printf("[%s] execution: %d requests...%n", approach, requests);
        long start = System.nanoTime();
        long[] latencies = runLoad(aggregator, query, requests);
        double totalSeconds = (System.nanoTime() - start) / 1_000_000_000.0;

        int peakThreads = threadBean.getPeakThreadCount();
        Runtime runtime = Runtime.getRuntime();
        long heapMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);

        Arrays.sort(latencies);
        BenchmarkResult result = new BenchmarkResult(approach, totalSeconds, requests / totalSeconds,
                percentile(latencies, 50), percentile(latencies, 95), percentile(latencies, 99),
                peakThreads, heapMb);
        System.out.printf(Locale.ROOT, "[%s] done in %.1f s%n", approach, totalSeconds);
        return result;
    }

    /**
     * Запускає count одночасних запитів. Генератор навантаження однаковий для всіх підходів
     * (віртуальні потоки), тож різниця в метриках залежить лише від досліджуваної реалізації.
     *
     * @return затримки кожного запиту в наносекундах
     */
    private static long[] runLoad(FlightHotelAggregator aggregator, SearchQuery query, int count)
            throws InterruptedException, ExecutionException {
        long[] latencies = new long[count];
        try (ExecutorService loadGenerator = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<?>> futures = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                final int index = i;
                futures.add(loadGenerator.submit(() -> {
                    long start = System.nanoTime();
                    aggregator.aggregateOffers(query);
                    latencies[index] = System.nanoTime() - start;
                }));
            }
            for (Future<?> future : futures) {
                future.get();
            }
        }
        return latencies;
    }

    /**
     * Перцентиль за методом найближчого рангу.
     *
     * @param sortedNanos відсортовані затримки в наносекундах
     * @param percent     перцентиль (0-100)
     * @return значення в мілісекундах
     */
    static double percentile(long[] sortedNanos, double percent) {
        if (sortedNanos.length == 0) {
            return 0.0;
        }
        int rank = (int) Math.ceil(percent / 100.0 * sortedNanos.length);
        int index = Math.max(0, Math.min(sortedNanos.length - 1, rank - 1));
        return sortedNanos[index] / 1_000_000.0;
    }

    private static String buildReport(List<BenchmarkResult> results, int requests,
                                      int warmup, int poolSize) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Benchmark report (lab 4)\n\n");
        sb.append(String.format(Locale.ROOT,
                "Requests: %d, warm-up: %d, platform pool size: %d, JDK: %s, CPU cores: %d%n%n",
                requests, warmup, poolSize, Runtime.version(),
                Runtime.getRuntime().availableProcessors()));
        sb.append("| Approach | Total time, s | Throughput, ops/s | p50, ms | p95, ms | p99, ms "
                + "| Peak threads | Heap, MB |\n");
        sb.append("|---|---|---|---|---|---|---|---|\n");
        for (BenchmarkResult r : results) {
            sb.append(String.format(Locale.ROOT, "| %s | %.1f | %.1f | %.0f | %.0f | %.0f | %d | %d |%n",
                    r.approach(), r.totalSeconds(), r.throughput(), r.p50(), r.p95(), r.p99(),
                    r.peakThreads(), r.heapMb()));
        }
        sb.append("\nPeak threads are JVM platform (OS) threads; virtual threads are not counted. ");
        sb.append("The load generator uses virtual threads for all approaches.\n");
        return sb.toString();
    }
}