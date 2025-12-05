package br.com.zanelato.concurrency;

import br.com.zanelato.concurrency.config.DataSourceFactory;
import br.com.zanelato.concurrency.examples.*;
import br.com.zanelato.concurrency.util.ThreadDumpUtil;

import javax.sql.DataSource;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Runner {

    public static void run(final String mode) throws Exception {
        int total = Integer.getInteger("TOTAL_RECORDS", 20_000);
        int staticBatch = Integer.getInteger("BATCH_SIZE", 1_000);
        int cpuLoad = Integer.getInteger("CPU_LOAD", 70);

        var server = HttpServerProbe.start(0, Integer.getInteger("HTTP_DELAY_MS", 1));
        int port = server.getAddress().getPort();

        DataSource dataSource = DataSourceFactory.createH2InMemory();
        DatabaseProbe.init(dataSource);

        ExecutorService executorService = Executors.newSingleThreadExecutor();
        if (cpuLoad > 0) {
            executorService.submit(() -> CpuLoadGenerator.spin(cpuLoad));
        }

        long start = System.currentTimeMillis();

        switch (mode) {
            case "no-batch" -> MillionRecordNoBatch.run(total, dataSource, port);
            case "batch-static" -> BatchStatic.run(total, staticBatch, dataSource, port);
            case "batch-dynamic" -> MillionRecordBatchDynamic.run(total, dataSource, port);
            default -> throw new IllegalArgumentException("Unknown mode: " + mode);
        }

        long end = System.currentTimeMillis();

        System.out.printf("MODE=%s TOTAL=%d Elapsed=%d ms", mode, total, (end - start));

        //dump threads
        ThreadDumpUtil.printThreadDump();

        //teardown
        server.stop(0);
        executorService.shutdownNow();

    }

}
