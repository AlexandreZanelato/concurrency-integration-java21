# Java 21 - Concurrency - Integration

![Java](https://img.shields.io/badge/Java-21-blue)

Benchmark / demonstração de estratégias de concorrência em Java 21 - comparando:

- No-batch (processamento registro a registro)
- Batch estático (tamanho fixo, paralelizando CPU + HTTP por item)
- Batch dinâmico (autotuning do tamanho do batch baseado em carga de CPU)

O objetivo é demonstrar trade-offs entre throughput, latência, escalabilidade e utilização de recursos usando Java moderno (HttpClient, HikariCP, JDBC batch, virtual threads quando aplicável).

---

## Requisitos

- JDK 21+
- Gradle 
- Sistema com múltiplos núcleos para observar diferença entre estratégias
- A execução inicia um servidor HTTP interno e um banco H2 in-memory

---

## Estrutura do projeto

```
├── build.gradle
├── src/main/java/br/com/zanelato/concurrency
├── Main.java
├── Runner.java
├── config
│   └── DataSourceFactory.java
├── examples
│   ├── CpuLoadGenerator.java
│   ├── DatabaseProbe.java
│   ├── HttpServerProbe.java
│   ├── MillionRecordBatchDynamic.java
│   ├── MillionRecordBatchStatic.java
│   └── MillionRecordNoBatch.java
├── model
│   └── Payload.java
├── util
│   ├── StopWatch.java
│   └── ThreadDumpUtil.java
```

## Como executar

### No-batch

```
./gradlew run --args="no-batch" \
  -DTOTAL_RECORDS=10000 \
  -DHTTP_DELAY_MS=1
```

### Batch estático

```
./gradlew run --args="batch-static" \
  -DTOTAL_RECORDS=10000 \
  -DBATCH_SIZE=1000 \
  -DHTTP_DELAY_MS=1
```

### Batch dinâmico

```
./gradlew run --args="batch-dynamic" \
  -DTOTAL_RECORDS=10000 \
  -DINITIAL_BATCH=2000 \
  -DHTTP_DELAY_MS=1
```

A saída mostrará a evolução dos batches e o tempo total:
```
[static batch 3/10] done
STATIC-BATCH finished 10000 records in 28419 ms
```

## Tecnologias e features utilizadas

### StopWatch
Medição precisa de tempo total da operação.

### HttpClient (java.net.http)
Utilizado para enviar requisições HTTP ao servidor interno (`HttpServerProbe`).
Simula cargas I/O-bound.

### JDBC Batch
Uso de `PreparedStatement.addBatch()` + `executeBatch()` para reduzir round-trips ao banco.

### Paralelismo (ForkJoinPool via `.parallel()`)
No batch estático, o processamento de cada item (CPU + HTTP) usa `parallel()` para paralelizar o trabalho.

### Virtual Threads (opcionais em outras versões)
Implementadas em outras classes do projeto.
Permitem lidar com milhares de requisições simultâneas com baixo consumo de memória.

### OperatingSystemMXBean

Utilizado no batch dinâmico para redimensionar o tamanho do lote conforme a carga de CPU.

### HikariCP + H2
Banco em memória para testes rápidos e com alta taxa de escrita.

### ThreadDumpUtil
Ferramenta para diagnóstico de concorrência (estado das threads durante execução).

---
## Parâmetros ajustáveis (system properties)
| Propriedade               | Descrição                                   |
| ------------------------- | ------------------------------------------- |
| `TOTAL_RECORDS`           | Quantidade total de registros               |
| `BATCH_SIZE`              | Tamanho do lote do batch estático           |
| `INITIAL_BATCH`           | Batch inicial do modo dinâmico              |
| `MIN_BATCH` / `MAX_BATCH` | Limites de ajuste do batch dinâmico         |
| `HTTP_DELAY_MS`           | Simula latência artificial no servidor HTTP |
| `HIKARI_MAX_POOL`         | Ajusta conexões disponíveis                 |
| `NO_BATCH_MAX_PARALLEL`   | Limite de paralelismo no modo no-batch      |

---
## Boas práticas aplicadas

- Reuso de objetos pesados (`HttpClient`, `PreparedStatement`).
- Uso de batch JDBC para reduzir round-trips.
- Estrutura limpa segmentando CPU/HTTP/DB.
- Propriedades externas para facilitar tuning sem modificar código.
- Uso de H2 in-memory para repetir testes facilmente.
- Utilitários de diagnóstico incorporados (thread dumps).
- Carga mista CPU + I/O útil para benchmarks realistas.

---

## Tuning & Diagnóstico

### Problemas comuns
- BindException → portas efêmeras esgotadas
➜ reduza paralelismo (`BATCH_SIZE`, `NO_BATCH_MAX_PARALLEL`).
- CPU 100% constante
➜ `doCpuWork` saturou os núcleos; reduza paralelismo ou tamanho do batch.
- Pool Hikari em WAITING
➜ aumente `HIKARI_MAX_POOL`.

### Ferramentas recomendadas
- `ThreadDumpUtil.printThreadDump()`
- Java Flight Recorder (JFR)
- `jstack`, `jstat`, `async-profiler`
- `ss -s` / `netstat -anp` para análise de sockets

---
### Objetivo
Este projeto faz parte de um plano de preparar um portfólio demonstrando domínio de:

Java moderno (21+)
Práticas avançadas de backend
Arquitetura limpa
APIs robustas e testadas
Arquitetura de software
Cloud AWS + Java