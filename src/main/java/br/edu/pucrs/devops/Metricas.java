package br.edu.pucrs.devops;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * Métricas da aplicação no formato texto do Prometheus (exposition format 0.0.4).
 * Implementação própria e sem dependências, suficiente para o escopo didático:
 * contador de requisições por método/rota/status, latência acumulada e uptime.
 */
public class Metricas {
    private final long inicioMillis = System.currentTimeMillis();
    private final String versao;
    private final Map<String, LongAdder> requisicoes = new ConcurrentHashMap<>();
    private final Map<String, LongAdder> duracaoMicros = new ConcurrentHashMap<>();

    public Metricas(String versao) {
        this.versao = versao;
    }

    public void registrar(String metodo, String rota, int status, long duracaoMicrosegundos) {
        String chave = "method=\"" + metodo + "\",path=\"" + rota + "\",status=\"" + status + "\"";
        requisicoes.computeIfAbsent(chave, k -> new LongAdder()).increment();
        duracaoMicros.computeIfAbsent(chave, k -> new LongAdder()).add(duracaoMicrosegundos);
    }

    public long totalRequisicoes() {
        return requisicoes.values().stream().mapToLong(LongAdder::sum).sum();
    }

    public String comoTextoPrometheus() {
        var sb = new StringBuilder();
        sb.append("# HELP planos_http_requests_total Total de requisicoes HTTP atendidas.\n");
        sb.append("# TYPE planos_http_requests_total counter\n");
        new TreeMap<>(requisicoes).forEach((labels, valor) ->
                sb.append("planos_http_requests_total{").append(labels).append("} ").append(valor.sum()).append('\n'));

        sb.append("# HELP planos_http_request_duration_seconds_sum Tempo total gasto nas requisicoes, em segundos.\n");
        sb.append("# TYPE planos_http_request_duration_seconds_sum counter\n");
        new TreeMap<>(duracaoMicros).forEach((labels, valor) ->
                sb.append("planos_http_request_duration_seconds_sum{").append(labels).append("} ")
                        .append(String.format(java.util.Locale.US, "%.6f", valor.sum() / 1_000_000.0)).append('\n'));

        sb.append("# HELP planos_app_uptime_seconds Tempo desde a inicializacao da aplicacao.\n");
        sb.append("# TYPE planos_app_uptime_seconds gauge\n");
        sb.append("planos_app_uptime_seconds ").append((System.currentTimeMillis() - inicioMillis) / 1000).append('\n');

        sb.append("# HELP planos_app_info Versao implantada (valor sempre 1).\n");
        sb.append("# TYPE planos_app_info gauge\n");
        sb.append("planos_app_info{version=\"").append(versao).append("\"} 1\n");
        return sb.toString();
    }
}
