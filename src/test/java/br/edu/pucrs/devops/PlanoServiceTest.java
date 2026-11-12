package br.edu.pucrs.devops;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PlanoServiceTest {
    private final PlanoService service = new PlanoService();

    @Test
    void deveRetornarTresPlanos() {
        assertEquals(3, service.listar().size());
    }

    @Test
    void deveApresentarPrecoDoPlanoFibra() {
        Plano plano = service.listar().get(1);
        assertEquals("Fibra", plano.nome());
        assertEquals(109.90, plano.precoMensal(), 0.001);
    }

    @Test
    void deveGerarJsonComPlanos() {
        String json = service.listarComoJson();
        assertTrue(json.startsWith("["));
        assertTrue(json.contains("\"velocidadeMbps\":600"));
    }
}
