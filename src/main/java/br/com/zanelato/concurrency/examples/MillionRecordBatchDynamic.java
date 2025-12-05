package br.com.zanelato.concurrency.examples;

import br.com.zanelato.concurrency.model.Payload;
import br.com.zanelato.concurrency.util.StopWatch;
import com.sun.management.OperatingSystemMXBean;

import javax.sql.DataSource;
import java.lang.management.ManagementFactory;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

public class MillionRecordBatchDynamic {

    public static void run(int total, DataSource dataSource, int port) {
        System.out.println("Processing " + total + " record ( batch dymamic )");

        StopWatch stopWatch = new StopWatch();

        // Virtual threads para CPU + HTTP
        ExecutorService virtualThread = Executors.newVirtualThreadPerTaskExecutor();

        HttpClient httpClient = HttpClient.newBuilder()
                .executor(virtualThread)
                .version(HttpClient.Version.HTTP_1_1)
                .build();


        var req = HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + port + "/probe")
        ).GET().build();

        OperatingSystemMXBean os = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();

        int minBatch = Integer.getInteger("MIN_BATCH", 500);
        int maxBatch = Integer.getInteger("MAX_BATCH", 20_000);
        int batch = Integer.getInteger("INITIAL_BATCH", 2000);

        int processed = 0;

        while (processed < total) {

            double cpu = os.getSystemCpuLoad();

            if (cpu >= 0) {
                if (cpu > 0.70 && batch > minBatch)
                    batch = Math.max(minBatch, batch / 2);
                else if (cpu < 0.30 && batch < maxBatch)
                    batch = Math.min(maxBatch, batch * 2);
            }

            int count = Math.min(batch, total - processed);

            // ====== PROCESSO PARALELO (CPU + HTTP) ======
            List<Future<Payload>> futures = IntStream.range(processed, processed + count)
                    .mapToObj(i -> virtualThread.submit(() -> {
                        // CPU
                        doCpuWork(i);

                        // HTTP
                        httpClient.send(req, HttpResponse.BodyHandlers.ofString());

                        return new Payload(i, "payload-" + i);
                    }))
                    .toList();

            try (Connection connection = dataSource.getConnection();
                 PreparedStatement ps = connection.prepareStatement(
                         "MERGE INTO probe(id,payload) KEY(id) VALUES(?,?)")
            ) {

                for (Future<Payload> future : futures) {

                    Payload payload = future.get();

                    ps.setLong(1, payload.id());
                    ps.setString(2, payload.value());
                    ps.addBatch();
                }
                ps.executeBatch();
            } catch (SQLException | InterruptedException e) {
                throw new RuntimeException(e);
            } catch (ExecutionException e) {
                throw new RuntimeException(e);
            }
            processed += count;

            System.out.printf("[Dynamic batch size=%d processed=%d/%d]%n", batch, processed, total);
        }

        virtualThread.shutdown();

        System.out.printf("DYNAMIC-BATCH finished %d records in %d ms%n", total, stopWatch.elapsedMillil());

    }

    private static void doCpuWork(int value) {
        double r = 0;
        for (int k = 0; k < 50; k++) r += Math.sin(value + k) * Math.cos(value % (k + 1));
    }

}
