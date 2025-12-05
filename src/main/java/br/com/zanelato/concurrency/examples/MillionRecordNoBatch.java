package br.com.zanelato.concurrency.examples;

import br.com.zanelato.concurrency.util.StopWatch;

import javax.sql.DataSource;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.StructuredTaskScope;
import java.util.stream.IntStream;

public class MillionRecordNoBatch {

    public static void run(int total, DataSource dataSource, int port) throws InterruptedException, ExecutionException {
        System.out.println("Processing " + total + " records (no-batch)");

        StopWatch stopWatch = new StopWatch();

//        HttpClient httpClient = HttpClient.newHttpClient();

        // Client com executor de virtual thread  (melhor para envio bloqueante)
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .executor(Executors.newVirtualThreadPerTaskExecutor())
                .build();
        var request = HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + port + "/probe")
        ).GET().build();

        int maxParallel = Integer.getInteger("NO_BATCH_MAX_PARALLEL", Math.max(2000, Runtime.getRuntime().availableProcessors() * 200));

        Semaphore semaphore = new Semaphore(maxParallel);

        try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {

            IntStream.range(0, total).forEach(i -> {
                scope.fork(() -> {

                    // Adiquire permissao ou bloqueio (back
                    semaphore.acquireUninterruptibly();

                    try {
                        // CPU
                        doCpuWork(i);

                        // HTTP
                        httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                        //BD Insert
                        DatabaseProbe.insert(dataSource, i, "payload-" + i);
                    } finally {
                        semaphore.release();
                    }
                    return null;
                });

            });

            scope.join();
            scope.throwIfFailed();
        } catch (ExecutionException e) {
            throw new RuntimeException(e);
        }

        System.out.printf("Finished processing %d records in %d ms", total, stopWatch.elapsedMillil());
    }

    private static void doCpuWork(int value) {
        double r = 0;
        for (int k = 0; k < 50; k++) {
            r += Math.sin(value + k) * Math.cos(value % (k + 1));
        }
        if (r == Double.NaN) {
            System.out.println("Impossible");
        }
    }

}
