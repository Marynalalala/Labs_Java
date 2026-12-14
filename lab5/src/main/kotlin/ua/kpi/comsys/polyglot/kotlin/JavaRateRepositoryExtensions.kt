package ua.kpi.comsys.polyglot.kotlin

import ua.kpi.comsys.polyglot.java.JavaRateRepository

/**
 * Extension-функція для Java-класу репозиторію.
 * З Java викликається статично через згенерований клас JavaRateRepositoryExtensionsKt.
 */
fun JavaRateRepository.formattedHeader(): String = "[PROVIDER: ${JavaRateRepository.MODULE_CODE}]"