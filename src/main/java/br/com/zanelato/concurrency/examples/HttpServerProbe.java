package br.com.zanelato.concurrency.examples;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Objects;
import java.util.concurrent.Executors;

public class HttpServerProbe {

    private final HttpServer httpServer;

    private HttpServerProbe(HttpServer httpServer) {
        this.httpServer = Objects.requireNonNull(httpServer);
    }

    public static HttpServerProbe start(int port, int delayMs) throws IOException {
        var server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/probe", new ProbeHandler(delayMs));
//        server.setExecutor(Executors.newCachedThreadPool());
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        return new HttpServerProbe(server);
    }

    static record ProbeHandler(int delay) implements HttpHandler {

        @Override
        public void handle(final HttpExchange exchange) throws IOException {
            try {
                Thread.sleep(Math.max(0, delay));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            var resp = "ok".getBytes();
            exchange.sendResponseHeaders(200, resp.length);
            exchange.getResponseBody().write(resp);
            exchange.close();
        }

    }

    public InetSocketAddress getAddress() {
        return httpServer.getAddress();
    }

    public void stop(int delay) {
        httpServer.stop(delay);
    }

}
