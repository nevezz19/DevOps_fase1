package br.edu.pucrs.devops;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class PlanoService {
    private final List<Plano> planos = List.of(
            new Plano(1, "Basico", 100, 79.90),
            new Plano(2, "Fibra", 300, 109.90),
            new Plano(3, "Premium", 600, 149.90)
    );

    public List<Plano> listar() {
        return planos;
    }

    // Os valores exibidos são fixos e definidos pelo código, sem entrada de usuário.
    public String listarComoJson() {
        return planos.stream()
                .map(plano -> String.format(Locale.US,
                        "{\"id\":%d,\"nome\":\"%s\",\"velocidadeMbps\":%d,\"precoMensal\":%.2f}",
                        plano.id(), plano.nome(), plano.velocidadeMbps(), plano.precoMensal()))
                .collect(Collectors.joining(",", "[", "]"));
    }
}
