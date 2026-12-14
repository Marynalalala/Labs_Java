# Benchmark report (lab 4)

Requests: 10000, warm-up: 1000, platform pool size: 10, JDK: 25.0.5.1+2-LTS, CPU cores: 6

| Approach | Total time, s | Throughput, ops/s | p50, ms | p95, ms | p99, ms | Peak threads | Heap, MB |
|---|---|---|---|---|---|---|---|
| ThreadPoolExecutor | 1503.2 | 6.7 | 758070 | 1444349 | 1491621 | 24 | 54 |
| CompletableFuture | 1494.7 | 6.7 | 757917 | 1419855 | 1479502 | 24 | 47 |
| Virtual Threads | 0.9 | 10886.8 | 685 | 799 | 814 | 15 | 84 |

Peak threads are JVM platform (OS) threads; virtual threads are not counted. The load generator uses virtual threads for all approaches.
