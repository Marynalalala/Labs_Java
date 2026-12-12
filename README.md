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