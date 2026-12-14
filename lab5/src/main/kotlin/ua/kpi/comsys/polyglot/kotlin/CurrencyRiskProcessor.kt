package ua.kpi.comsys.polyglot.kotlin

import java.math.BigDecimal
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.future.future
import ua.kpi.comsys.polyglot.java.ConversionRequest
import ua.kpi.comsys.polyglot.java.JavaRateRepository

/**
 * Сервіс паралельної конвертації валют на корутинах поверх віртуальних потоків Java 25.
 */
class CurrencyRiskProcessor(
        private val repository: JavaRateRepository
) {

    // Dispatcher over virtual threads: every coroutine task gets its own virtual thread
    private val LoomDispatcher: ExecutorCoroutineDispatcher =
            Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher()

    suspend fun processBatchConversions(
            requests: List<ConversionRequest>,
            fallbackRate: BigDecimal,
            clientTier: String = "STANDARD"
    ): List<BigDecimal> = coroutineScope {
        val feePolicy = repository.getFeePolicy(clientTier)
        val feeMultiplier = BigDecimal.ONE.add(feePolicy.feePercent())

        requests
                .map { req ->
                    async(LoomDispatcher) {
                        // findExchangeRate may return null (unknown pair): use the fallback rate
                        val rate = repository.findExchangeRate(req.sourceCurrency(), req.targetCurrency())
                                ?: fallbackRate
                        val baseAmount = req.amount().multiply(rate)
                        baseAmount.multiply(feeMultiplier)
                    }
                }
                .awaitAll()
    }

    /**
     * Java-friendly фасад: повертає CompletableFuture, має перевантаження для значень за замовчуванням.
     */
    @JvmOverloads
    @Throws(IllegalArgumentException::class)
    fun convertBatchAsync(
            requests: List<ConversionRequest>,
            fallbackRate: BigDecimal = BigDecimal.ONE,
            clientTier: String = "STANDARD"
    ): CompletableFuture<List<BigDecimal>> {
        require(fallbackRate.signum() > 0) { "Fallback rate must be positive" }
        return CoroutineScope(LoomDispatcher).future {
            processBatchConversions(requests, fallbackRate, clientTier)
        }
    }

    /** Звільняє диспетчер віртуальних потоків. */
    fun close() {
        LoomDispatcher.close()
    }

    companion object {
        /**
         * Статичний фасад: з Java викликається як CurrencyRiskProcessor.convertAsync(...), без .Companion.
         */
        @JvmStatic
        @JvmOverloads
        @Throws(IllegalArgumentException::class)
        fun convertAsync(
                repository: JavaRateRepository,
                requests: List<ConversionRequest>,
                fallbackRate: BigDecimal = BigDecimal.ONE,
                clientTier: String = "STANDARD"
        ): CompletableFuture<List<BigDecimal>> {
            val processor = CurrencyRiskProcessor(repository)
            val future = try {
                processor.convertBatchAsync(requests, fallbackRate, clientTier)
            } catch (e: IllegalArgumentException) {
                processor.close()
                throw e
            }
            future.whenComplete { _, _ -> processor.close() }
            return future
        }
    }
}