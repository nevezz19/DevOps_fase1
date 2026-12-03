package br.edu.pucrs.devops;

import com.sun.net.httpserver.Filter;
import com.sun.net.httpserver.HttpContext;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

public class AppServer {
    private static final String JSON = "application/json; charset=UTF-8";
    private static final String PROMETHEUS = "text/plain; version=0.0.4; charset=UTF-8";

    private final HttpServer server;
    private final PlanoService service = new PlanoService();
    private final Metricas metricas;
    private final String versao;
    private final String ambiente;

    public AppServer(int port) throws IOException {
        this(port, lerVariavel("APP_VERSION", "dev"), lerVariavel("APP_ENV", "local"));
    }

    public AppServer(int port, String versao, String ambiente) throws IOException {
        this.versao = versao;
        this.ambiente = ambiente;
        this.metricas = new Metricas(versao);
        server = HttpServer.create(new InetSocketAddress(port), 0);
        registrar("/health", ex -> handleGet(ex, "/health", JSON, "{\"status\":\"UP\"}"));
        registrar("/planos", ex -> handleGet(ex, "/planos", JSON, service.listarComoJson()));
        registrar("/info", ex -> handleGet(ex, "/info", JSON,
                "{\"app\":\"devops-planos-api\",\"versao\":\"" + this.versao + "\",\"ambiente\":\"" + this.ambiente + "\"}"));
        registrar("/metrics", ex -> handleGet(ex, "/metrics", PROMETHEUS, metricas.comoTextoPrometheus()));
    }

    /** Cria o contexto HTTP e acopla o filtro de log/métricas, comum a todas as rotas. */
    private void registrar(String rota, com.sun.net.httpserver.HttpHandler handler) {
        HttpContext context = server.createContext(rota, handler);
        context.getFilters().add(new LogEMetricasFilter());
    }

    private static void handleGet(HttpExchange exchange, String expectedPath, String contentType, String body) throws IOException {
        if (!exchange.getRequestURI().getPath().equals(expectedPath)) {
            respond(exchange, 404, JSON, "{\"erro\":\"Nao encontrado\"}");
        } else if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
            exchange.getResponseHeaders().set("Allow", "GET");
            respond(exchange, 405, JSON, "{\"erro\":\"Metodo nao permitido\"}");
        } else {
            respond(exchange, 200, contentType, body);
        }
    }

    private static void respond(HttpExchange exchange, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (var output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    /**
     * Registra cada requisição em uma linha JSON no stdout (log estruturado, lido por
     * "docker logs" e "kubectl logs") e alimenta as métricas expostas em /metrics.
     */
    private class LogEMetricasFilter extends Filter {
        @Override
        public void doFilter(HttpExchange exchange, Chain chain) throws IOException {
            long inicio = System.nanoTime();
            try {
                chain.doFilter(exchange);
            } finally {
                long micros = (System.nanoTime() - inicio) / 1_000;
                String metodo = exchange.getRequestMethod().toUpperCase();
                String rota = exchange.getHttpContext().getPath();
                int status = exchange.getResponseCode();
                metricas.registrar(metodo, rota, status, micros);
                if (!rota.equals("/health") && !rota.equals("/metrics")) { // evita ruído das sondas
                    System.out.printf("{\"ts\":\"%s\",\"level\":\"INFO\",\"method\":\"%s\",\"path\":\"%s\",\"status\":%d,\"durationMs\":%.2f,\"version\":\"%s\"}%n",
                            Instant.now(), metodo, rota, status, micros / 1000.0, versao);
                }
            }
        }

        @Override
        public String description() {
            return "Log estruturado e metricas por requisicao";
        }
    }

    /** Lê variável de ambiente aceitando apenas caracteres seguros (evita injeção em JSON/métricas). */
    static String lerVariavel(String nome, String padrao) {
        String valor = System.getenv(nome);
        if (valor == null || !valor.matches("[A-Za-z0-9._-]{1,64}")) {
            return padrao;
        }
        return valor;
    }

    public void start() { server.start(); }
    public void stop() { server.stop(0); }
    public int port() { return server.getAddress().getPort(); }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        var app = new AppServer(port);
        Runtime.getRuntime().addShutdownHook(new Thread(app::stop));
        app.start();
        System.out.printf("{\"ts\":\"%s\",\"level\":\"INFO\",\"msg\":\"API disponivel\",\"port\":%d,\"version\":\"%s\",\"env\":\"%s\"}%n",
                Instant.now(), app.port(), app.versao, app.ambiente);
    }
}
