package br.com.zanelato.concurrency.examples;

import br.com.zanelato.concurrency.model.Payload;
import br.com.zanelato.concurrency.util.StopWatch;

import javax.sql.DataSource;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.stream.IntStream;

public class MillionRecordBatchStatic {

    public static void run(int total, int batchSize, DataSource dataSource, int port) throws IOException, InterruptedException, SQLException {
        System.out.println("Processing " + total + " records ( batch static of: " + batchSize + ")" );

        StopWatch stopWatch = new StopWatch();

        HttpClient httpClient = HttpClient.newHttpClient();

//        HttpClient httpClient = HttpClient.newBuilder()
//                .executor(Executors.newVirtualThreadPerTaskExecutor())
//                .version(HttpClient.Version.HTTP_1_1)
//                .build();

        var req = HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + port + "/probe")
        ).GET().build();

        int batches = (total + batchSize -1) / batchSize;

        for (int b = 0; b < batches; b++) {
            int from = b * batchSize;
            int to = Math.min(total, from + batchSize);

            var results = IntStream.range(from, to).parallel()
                    .mapToObj(i -> {
                        // CPU
                        doCpuWork(i);

                        try {
                            httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                        return new Payload(i, "payload-" + i);

                    })
                    .toList();

            try (Connection connection = dataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement(
                        "MERGE INTO probe(id,payload) KEY(id) VALUES(?,?)")
                ) {

                    for (var payload : results) {
                        try {
                            ps.setLong(1, payload.id());
                            ps.setString(2, payload.value());
                            ps.addBatch();
                        } catch (SQLException e) {
                            throw new RuntimeException(e);
                        }

                }
                ps.executeBatch();
                }

            System.out.printf("[static batch %d/%d] done%n", b + 1, batches);
        }
        System.out.printf("STATIC-BATCH finished %d records in %d ms%n", total, stopWatch.elapsedMillil());
    }

    private static void doCpuWork(int value) {
        double r = 0;
        for (int k = 0; k < 50; k++) {
            r += Math.sin(value + k) * Math.cos(value % (k + 1));
        }
    }

}
