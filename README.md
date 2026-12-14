# Технології розробки на платформі Java

**Студентка:** Либа М. В.

**Група:** ІС-43

Репозиторій з лабораторними роботами. Кожна лабораторна знаходиться в окремій папці.

## Лабораторна робота №2: Gradle та Java Collections Framework

Папка: [`lab2`](lab2)

### Опис проєкту

Проєкт зібрано за допомогою Gradle (Kotlin DSL) із каталогом версій `gradle/libs.versions.toml`, через який підключено JUnit 5. Реалізовано клас `LogAnalyzer` (пакет `ua.kpi.comsys.collections`), який аналізує рядки серверного логу у форматі Common Log Format. Рядки, що не відповідають формату, ігноруються. Використовуються лише стандартні колекції `java.util.*`.

- `getUniqueIps(List<String>)`: повертає множину унікальних IP-адрес;
- `getTopIps(List<String>, int)`: повертає `topN` найчастіших IP за спаданням частоти, при однаковій частоті за алфавітом.

Некоректні аргументи (`logLines == null`, `topN <= 0`) викликають `IllegalArgumentException`.

### Розрахунок варіанта

`V = N mod 3`, де N це порядковий номер студента у списку групи (залікової книжки немає).

N = 9, тому V = 9 mod 3 = **0**.

Варіант 0: **Аналізатор логів серверів** (`LogAnalyzer`).

### Структура

- `lab2/src/main/java/ua/kpi/comsys/collections/LogAnalyzer.java`: клас-аналізатор;
- `lab2/src/test/java/ua/kpi/comsys/collections/LogAnalyzerTest.java`: 14 юніт-тестів JUnit 5 (покриття 100%);
- `lab2/build.gradle.kts`: налаштування збірки модуля;
- `gradle/libs.versions.toml`: каталог версій (JUnit 5).

### Запуск тестів

Вимоги: JDK 21 або новіша. Gradle встановлювати не потрібно, використовується Gradle Wrapper.

З кореня репозиторію:

```
./gradlew test
```

Повна збірка разом із тестами:

```
./gradlew build
```

У Windows PowerShell: `.\gradlew test` та `.\gradlew build`.

## Лабораторна робота №3: Нескінченні потоки, Optional та Gatherer

Папка: [`lab3`](lab3)

### Опис проєкту

Модуль `lab3` реалізує сервіс аналітики потоку транзакцій (пакет `ua.kpi.comsys.streams`). Усі методи працюють і зі скінченними, і з нескінченними потоками (`Stream.generate`, `Stream.iterate`), бо використовують лише ледачі операції та короткого замикання.

- `Transaction`: запис `(transactionId, category, amount, timestamp)`;
- `findFirstHighValueTransaction`: перша транзакція із сумою більшою за ліміт (`filter` + `findFirst`), результат у `Optional`;
- `takeTransactionsUntilBudgetExceeded`: збирає транзакції (`takeWhile`), поки сумарна вартість не перевищить бюджет;
- `processBatches`: власний `Gatherer.ofSequential` зі станом, який групує елементи в батчі по `batchSize` і зупиняється після `maxBatches` батчів.

Для `null` та некоректних параметрів (`batchSize <= 0`, `maxBatches <= 0`) кидається `IllegalArgumentException`.

### Розрахунок варіанта

`V = N mod 3`, де N це порядковий номер студента у списку групи (залікової книжки немає).

N = 9, тому V = 9 mod 3 = **0**.

Варіант 0: **Електронна комерція та стрім транзакцій**.

### Структура

- `lab3/src/main/java/ua/kpi/comsys/streams/Transaction.java`: модель даних;
- `lab3/src/main/java/ua/kpi/comsys/streams/TransactionStreamAnalyzer.java`: сервіс аналітики;
- `lab3/src/test/java/ua/kpi/comsys/streams/TransactionStreamAnalyzerTest.java`: 25 юніт-тестів JUnit 5 (тести на нескінченних потоках мають `@Timeout(2)`);
- `lab3/build.gradle.kts`: налаштування збірки модуля (Java 25);
- `gradle/libs.versions.toml`: каталог версій (JUnit 5).

### Запуск тестів

Вимоги: JDK 25 (`Gatherer` доступний, починаючи з Java 24). Gradle встановлювати не потрібно, використовується Gradle Wrapper.

З кореня репозиторію:

```
./gradlew :lab3:test
```

Повна збірка модуля разом із тестами:

```
./gradlew :lab3:build
```

У Windows PowerShell: `.\gradlew :lab3:test` та `.\gradlew :lab3:build`.

## Лабораторна робота №4: Virtual Threads та порівняння продуктивності

Папка: [`lab4`](lab4)

### Опис проєкту

Модуль `lab4` реалізує агрегатор тарифів авіаперельотів та готелів (пакет `ua.kpi.comsys.vthreads`). Один запит паралельно опитує кількох провайдерів, а результати об'єднуються в `AggregatedResult`. Провайдери симулюються (`SimulatedTravelProvider`): затримка 200-800 мс (`Thread.sleep`), 15% запитів завершуються `RuntimeException("Provider timeout")`. Результати провайдерів, що завершилися помилкою, ігноруються. Кожен результат має `traceId` у форматі `TRACE-FLIGHT-<UUID>`.

Реалізовано три незалежні підходи до інтерфейсу `FlightHotelAggregator`:

- `ThreadPoolFlightHotelAggregator`: `ThreadPoolExecutor` із фіксованим пулом із 10 потоків;
- `CompletableFutureFlightHotelAggregator`: `CompletableFuture.supplyAsync` та `CompletableFuture.allOf`;
- `VirtualThreadFlightHotelAggregator`: `Executors.newVirtualThreadPerTaskExecutor()`.

Клас `PerformanceBenchmarkMain` виконує 1 000 прогрівальних запитів, потім по 10 000 паралельних запитів для кожного підходу і формує порівняльний звіт: загальний час та пропускна здатність (ops/s), затримки p50/p95/p99 (мс), пікова кількість платформних потоків (`ThreadMXBean.getPeakThreadCount()`) та використана купа (МБ). Звіт друкується в консоль і зберігається у `lab4/benchmark-report.md`.

Валідація запиту (`QueryValidator`) кидає `IllegalArgumentException`, якщо:

- `origin` або `destination` не є кодом IATA (рівно 3 великі латинські літери);
- `destination` збігається з `origin`;
- дата вильоту поза діапазоном від сьогодні до сьогодні + 1 рік.

Ціна пропозиції генерується в межах 50.00-2500.00, рейтинг у межах 1.0-5.0.

### Розрахунок варіанта

`V = N mod 3`, де N це порядковий номер студента у списку групи (залікової книжки немає).

N = 9, тому V = 9 mod 3 = **0**.

Варіант 0: **Агрегатор тарифів авіаперельотів та готелів**.

### Структура

- `lab4/src/main/java/ua/kpi/comsys/vthreads/`: модель (`SearchQuery`, `TravelOffer`, `AggregatedResult`), інтерфейси (`FlightHotelAggregator`, `TravelProvider`), `SimulatedTravelProvider`, `QueryValidator`, `AbstractFlightHotelAggregator` та три реалізації агрегатора;
- `lab4/src/main/java/ua/kpi/comsys/vthreads/PerformanceBenchmarkMain.java`: навантажувальний бенчмарк;
- `lab4/src/test/java/ua/kpi/comsys/vthreads/FlightHotelAggregatorTest.java`: 58 юніт-тестів JUnit 5;
- `lab4/build.gradle.kts`: налаштування збірки модуля (Java 25);
- `gradle/libs.versions.toml`: каталог версій (JUnit 5).

### Запуск тестів

Вимоги: JDK 25. Gradle встановлювати не потрібно, використовується Gradle Wrapper.

З кореня репозиторію:

```
./gradlew :lab4:test
```

Повна збірка модуля разом із тестами:

```
./gradlew :lab4:build
```

У Windows PowerShell: `.\gradlew :lab4:test` та `.\gradlew :lab4:build`.

### Запуск бенчмарку

```
./gradlew :lab4:run
```

За замовчуванням виконується 1 000 прогрівальних і 10 000 основних запитів на підхід (повний запуск триває близько години, бо два підходи з платформними потоками обмежені пулом із 10 потоків). Для швидкої перевірки можна зменшити навантаження:

```
./gradlew :lab4:run -Prequests=200 -Pwarmup=20 -Ppool=10
```

### Результати бенчмарку

Повний запуск: 10 000 запитів на підхід після 1 000 прогрівальних, пул платформних потоків = 10, JDK 25, 6 ядер CPU. Генератор навантаження однаковий для всіх підходів (віртуальні потоки), тож різниця залежить лише від досліджуваної реалізації. Повний звіт: [`lab4/benchmark-report.md`](lab4/benchmark-report.md).

| Approach | Total time, s | Throughput, ops/s | p50, ms | p95, ms | p99, ms | Peak threads | Heap, MB |
|---|---|---|---|---|---|---|---|
| ThreadPoolExecutor | 1503.2 | 6.7 | 758070 | 1444349 | 1491621 | 24 | 54 |
| CompletableFuture | 1494.7 | 6.7 | 757917 | 1419855 | 1479502 | 24 | 47 |
| Virtual Threads | 0.9 | 10886.8 | 685 | 799 | 814 | 15 | 84 |

Висновки:

- **Пропускна здатність**: Virtual Threads обробили 10 000 запитів менш ніж за секунду (близько 10 900 ops/s), а `ThreadPoolExecutor` і `CompletableFuture` приблизно за 25 хвилин (близько 6,7 ops/s). Для пулу це очікувана межа: 10 потоків / (3 провайдери x ~0,5 с) = ~6,7 запитів/с, бо потік пулу блокується на `Thread.sleep`.
- **Затримки**: у пулових підходах запити стоять у черзі, тому p50/p95/p99 вимірюються хвилинами. У Virtual Threads затримка (p50 ~685 мс, p99 ~814 мс) майже збігається з часом найповільнішого провайдера (до 800 мс).
- **Потоки**: платформних потоків (пікове значення за `ThreadMXBean`) у пулових підходів 24, у Virtual Threads 15; віртуальні потоки в цей лічильник не входять, 10 000 одночасних запитів виконуються на невеликій кількості потоків-носіїв.
- **Пам'ять**: використання купи в усіх підходів одного порядку (десятки МБ), значення залежить від моменту роботи збирача сміття.
- **Висновок**: для блокуючого вводу-виводу (запити до зовнішніх сервісів) Virtual Threads дають таку ж просту синхронну модель коду, як `ThreadPoolExecutor`, але масштабуються на тисячі одночасних запитів без збільшення пулу.

## Лабораторна робота №5: Інтероперабельність Java 25 та Kotlin

Папка: [`lab5`](lab5)

### Опис проєкту

Модуль `lab5` це двошаровий мультимовний модуль: низькорівневий Java-репозиторій даних і високорівневий Kotlin-сервіс паралельної обробки на корутинах поверх віртуальних потоків Java 25. Тема варіанта: мультивалютний банківський агрегатор та оцінка ризиків.

Java-частина (`ua.kpi.comsys.polyglot.java`):

- `ConversionRequest`: record із компактним конструктором валідації (`NullPointerException` для валют, `IllegalArgumentException` для невід'ємної суми);
- `RateFeePolicy`: record `(feePercent, isVip)`;
- `JavaRateRepository`: `findExchangeRate` повертає `@Nullable BigDecimal` (імітація блокуючого запиту 150-250 мс, невідома пара дає `null`), `getFeePolicy` ніколи не повертає `null`;
- `package-info.java`: пакет позначено `@NullMarked` (стандарт JSpecify), усі типи без `@Nullable` не можуть бути `null`.

Kotlin-частина (`ua.kpi.comsys.polyglot.kotlin`):

- `CurrencyRiskProcessor.processBatchConversions`: `coroutineScope` + `async` на `LoomDispatcher` (`Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher()`) + `awaitAll()`. `null` від репозиторію обробляється оператором Елвіса (`?: fallbackRate`);
- `CurrencyRiskProcessor.convertBatchAsync`: Java-friendly фасад, що повертає `CompletableFuture`, з анотаціями `@JvmOverloads` (значення за замовчуванням) та `@Throws(IllegalArgumentException::class)`;
- `CurrencyRiskProcessor.convertAsync`: статичний фасад у `companion object` з `@JvmStatic`, `@JvmOverloads`, `@Throws`, тож з Java викликається без `.Companion`;
- `JavaRateRepositoryExtensions.kt`: extension-функція `JavaRateRepository.formattedHeader()`, з Java викликається як `JavaRateRepositoryExtensionsKt.formattedHeader(repo)`.

Java-клієнт `ua.kpi.comsys.java.HybridApp` демонструє весь ланцюжок: Java-репозиторій, Kotlin extension, Kotlin-сервіс, асинхронний фасад зі значеннями за замовчуванням і статичний фасад.

### Розрахунок варіанта

`V = N mod 3`, де N це порядковий номер студента у списку групи (залікової книжки немає).

N = 9, тому V = 9 mod 3 = **0**.

Варіант 0: **Мультивалютний банківський агрегатор та оцінка ризиків**.

### Структура

- `lab5/src/main/java/ua/kpi/comsys/polyglot/java/`: `package-info.java`, `ConversionRequest`, `RateFeePolicy`, `JavaRateRepository`;
- `lab5/src/main/kotlin/ua/kpi/comsys/polyglot/kotlin/`: `CurrencyRiskProcessor.kt`, `JavaRateRepositoryExtensions.kt`;
- `lab5/src/main/java/ua/kpi/comsys/java/HybridApp.java`: головний клас клієнта;
- `lab5/src/test/java/ua/kpi/comsys/polyglot/PolyglotInteropTest.java`: 23 юніт-тести JUnit 5;
- `lab5/build.gradle.kts`: мультимовна збірка (плагіни `java`, `application`, Kotlin JVM);
- `gradle/libs.versions.toml`: каталог версій (JUnit 5, Kotlin, kotlinx-coroutines, JSpecify).

### Конфігурація Gradle

- плагіни `java`, `application` та Kotlin JVM (через каталог версій: `alias(libs.plugins.kotlin.jvm)`);
- JDK Toolchain 25 (`java { toolchain { languageVersion = JavaLanguageVersion.of(25) } }`), Kotlin компілюється під той самий JDK;
- залежності: `org.jspecify:jspecify`, `kotlinx-coroutines-core` та `kotlinx-coroutines-jdk8` (міст до `CompletableFuture`);
- `mainClass = "ua.kpi.comsys.java.HybridApp"`;
- прапорець компілятора `-Xnullability-annotations=@org.jspecify.annotations:strict`: порушення контракту JSpecify (наприклад, присвоєння `@Nullable` значення типу без `?`) є помилкою компіляції, а не попередженням.

### Запуск тестів

Вимоги: JDK 25. Gradle встановлювати не потрібно, використовується Gradle Wrapper.

З кореня репозиторію:

```
./gradlew :lab5:test
```

Повна збірка модуля разом із тестами:

```
./gradlew :lab5:build
```

У Windows PowerShell: `.\gradlew :lab5:test` та `.\gradlew :lab5:build`.

### Запуск Java-клієнта

```
./gradlew :lab5:run
```

Приклад виводу:

```
=== Java 25 - Kotlin Polyglot Interop Application ===
Extension Result: [PROVIDER: FX-RISK-25]
Processed result; [92.920000, 11387.750000, 121.70500000, 40.4000]
VIP result (static facade): [92.920000, 11387.750000, 121.70500000, 20.200000]
```

### Перевірка версії байткоду (javap)

Після `./gradlew :lab5:build`:

```
javap -v lab5/build/classes/kotlin/main/ua/kpi/comsys/polyglot/kotlin/*.class | grep "major version"
```

У PowerShell:

```
Get-ChildItem lab5\build\classes\kotlin\main\ua\kpi\comsys\polyglot\kotlin\*.class | ForEach-Object { javap -v $_.FullName | Select-String "major version" }
```

Результат для всіх згенерованих класів: `major version: 69` (байткод Java 25).

### Перевірка null-safety

Якщо в `CurrencyRiskProcessor.kt` замінити обробку `findExchangeRate(...) ?: fallbackRate` на присвоєння типу `BigDecimal` без обробки `null`, компіляція Kotlin завершується помилкою (`Type mismatch: inferred type is BigDecimal? but BigDecimal was expected`).