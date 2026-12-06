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