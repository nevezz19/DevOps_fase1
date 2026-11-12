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
        server = new AppServer(0); // porta efêmera, sem depender da 8080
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
}
