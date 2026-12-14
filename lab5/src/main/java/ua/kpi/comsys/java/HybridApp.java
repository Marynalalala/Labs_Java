package ua.kpi.comsys.java;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import ua.kpi.comsys.polyglot.java.ConversionRequest;
import ua.kpi.comsys.polyglot.java.JavaRateRepository;
import ua.kpi.comsys.polyglot.kotlin.CurrencyRiskProcessor;
import ua.kpi.comsys.polyglot.kotlin.JavaRateRepositoryExtensionsKt;

/**
 * Java-клієнт, що демонструє інтероперабельність Java 25 та Kotlin.
 */
public class HybridApp {

    public static void main(String[] args) {
        System.out.println("=== Java 25 - Kotlin Polyglot Interop Application ===");

        // 1. Java repository
        var repo = new JavaRateRepository();

        // 2. Kotlin extension function, called as a static method of the generated *Kt class
        String badge = JavaRateRepositoryExtensionsKt.formattedHeader(repo);
        System.out.println("Extension Result: " + badge);

        // 3. Kotlin service over the Java repository
        var service = new CurrencyRiskProcessor(repo);
        List<ConversionRequest> requests = List.of(
                new ConversionRequest("USD", "EUR", new BigDecimal("100.00")),
                new ConversionRequest("EUR", "UAH", new BigDecimal("250.00")),
                new ConversionRequest("UAH", "USD", new BigDecimal("5000.00")),
                new ConversionRequest("GBP", "JPY", new BigDecimal("40.00")));

        // 4. Async Kotlin facade with default arguments (@JvmOverloads)
        CompletableFuture<List<BigDecimal>> future = service.convertBatchAsync(requests);

        var result = future.join();
        System.out.println("Processed result; " + result);

        // 5. Static facade without .Companion (@JvmStatic), custom fallback rate and VIP tier
        var vipResult = CurrencyRiskProcessor
                .convertAsync(repo, requests, new BigDecimal("0.50"), "VIP")
                .join();
        System.out.println("VIP result (static facade): " + vipResult);

        service.close();
    }
}