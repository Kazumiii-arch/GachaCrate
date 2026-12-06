package com.kazumiii.gachacrate.pack;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

/** A tiny web server that hands out the resource pack, for servers without other hosting. */
public class PackServer {

    private HttpServer server;
    private volatile byte[] zip;
    private volatile String hash;

    public void start(String bind, int port) throws IOException {
        stop();
        server = HttpServer.create(new InetSocketAddress(bind == null || bind.isBlank() ? "0.0.0.0" : bind, port), 0);
        server.setExecutor(Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "GachaCrate-pack");
            t.setDaemon(true);
            return t;
        }));
        server.createContext("/", exchange -> {
            try (exchange) {
                byte[] body = zip;
                String path = exchange.getRequestURI().getPath();
                if (body == null || hash == null || !path.endsWith(".zip")) {
                    exchange.sendResponseHeaders(404, -1);
                    return;
                }
                exchange.getResponseHeaders().add("Content-Type", "application/zip");
                exchange.sendResponseHeaders(200, body.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(body);
                }
            }
        });
        server.start();
    }

    public void serve(byte[] zip, String hash) {
        this.zip = zip;
        this.hash = hash;
    }

    public boolean running() {
        return server != null;
    }

    public void stop() {
        if (server != null) server.stop(0);
        server = null;
    }
}
