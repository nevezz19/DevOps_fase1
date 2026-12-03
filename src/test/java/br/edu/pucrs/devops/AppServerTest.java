package br.edu.pucrs.devops;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import static org.junit.jupiter.api.Assertions.*;

class AppServerTest {
    static AppServer server;
    static final HttpClient client = HttpClient.newHttpClient();

    @BeforeAll
    static void iniciarServidor() throws Exception {
        server = new AppServer(0, "teste-1.0", "ci"); // porta efêmera, sem depender da 8080
        server.start();
    }

    @AfterAll
    static void encerrarServidor() {
        server.stop();
    }

    private HttpResponse<String> chamar(String path, String method) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + server.port() + path))
                .method(method, HttpRequest.BodyPublishers.noBody())
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void healthDeveRetornarStatusUp() throws Exception {
        var response = chamar("/health", "GET");
        assertEquals(200, response.statusCode());
        assertEquals("{\"status\":\"UP\"}", response.body());
    }

    @Test
    void planosDeveRetornarJson() throws Exception {
        var response = chamar("/planos", "GET");
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"nome\":\"Premium\""));
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("application/json"));
    }

    @Test
    void metodoInvalidoDeveRetornar405() throws Exception {
        var response = chamar("/health", "POST");
        assertEquals(405, response.statusCode());
    }

    // ---- Fase 2: observabilidade e rastreabilidade do deploy ----

    @Test
    void infoDeveInformarVersaoEAmbiente() throws Exception {
        var response = chamar("/info", "GET");
        assertEquals(200, response.statusCode());
        assertEquals("{\"app\":\"devops-planos-api\",\"versao\":\"teste-1.0\",\"ambiente\":\"ci\"}", response.body());
    }

    @Test
    void metricsDeveExporContadoresNoFormatoPrometheus() throws Exception {
        chamar("/planos", "GET");
        var response = chamar("/metrics", "GET");
        assertEquals(200, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("text/plain"));
        assertTrue(response.body().contains("planos_http_requests_total{method=\"GET\",path=\"/planos\",status=\"200\"}"));
        assertTrue(response.body().contains("planos_app_info{version=\"teste-1.0\"} 1"));
    }

    @Test
    void metricsDeveContarRespostasDeErro() throws Exception {
        chamar("/info", "DELETE");
        var response = chamar("/metrics", "GET");
        assertTrue(response.body().contains("planos_http_requests_total{method=\"DELETE\",path=\"/info\",status=\"405\"}"));
    }

    @Test
    void variavelDeAmbienteInseguraDeveSerIgnorada() {
        // variável inexistente → usa o padrão; o filtro de caracteres evita injeção nos JSON/métricas
        assertEquals("padrao", AppServer.lerVariavel("VARIAVEL_QUE_NAO_EXISTE_123", "padrao"));
    }
}
