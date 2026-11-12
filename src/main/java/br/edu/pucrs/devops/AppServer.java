package br.edu.pucrs.devops;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public class AppServer {
    private final HttpServer server;
    private final PlanoService service = new PlanoService();

    public AppServer(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/health", ex -> handleGet(ex, "/health", "{\"status\":\"UP\"}"));
        server.createContext("/planos", ex -> handleGet(ex, "/planos", service.listarComoJson()));
    }

    private static void handleGet(HttpExchange exchange, String expectedPath, String json) throws IOException {
        if (!exchange.getRequestURI().getPath().equals(expectedPath)) {
            respond(exchange, 404, "{\"erro\":\"Nao encontrado\"}");
        } else if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
            exchange.getResponseHeaders().set("Allow", "GET");
            respond(exchange, 405, "{\"erro\":\"Metodo nao permitido\"}");
        } else {
            respond(exchange, 200, json);
        }
    }

    private static void respond(HttpExchange exchange, int status, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, body.length);
        try (var output = exchange.getResponseBody()) {
            output.write(body);
        }
    }

    public void start() { server.start(); }
    public void stop() { server.stop(0); }
    public int port() { return server.getAddress().getPort(); }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        var app = new AppServer(port);
        Runtime.getRuntime().addShutdownHook(new Thread(app::stop));
        app.start();
        System.out.println("API disponível na porta " + app.port());
    }
}
