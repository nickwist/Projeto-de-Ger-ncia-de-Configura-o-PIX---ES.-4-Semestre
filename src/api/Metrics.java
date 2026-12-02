package api;

import io.prometheus.metrics.core.metrics.Counter;
import io.prometheus.metrics.core.metrics.Histogram;

public final class Metrics {

    private Metrics() {
    }

    // Total de requisicoes recebidas pela API
    private static final Counter REQUISICOES = Counter.builder()
            .name("api_requests")
            .help("Total de requisicoes HTTP recebidas pela API.")
            .labelNames("metodo", "rota", "status")
            .register();

    // Total de erros HTTP
    private static final Counter ERROS = Counter.builder()
            .name("api_errors")
            .help("Total de erros HTTP 4xx e 5xx.")
            .labelNames("metodo", "rota", "status")
            .register();

    // Tempo de resposta das requisicoes
    private static final Histogram TEMPO_RESPOSTA = Histogram.builder()
            .name("api_request_duration_seconds")
            .help("Tempo de resposta das requisicoes HTTP em segundos.")
            .labelNames("metodo", "rota")
            .register();

    public static void registrarRequisicao(
            String metodo,
            String rota,
            int status,
            double duracaoSegundos) {

        String codigoStatus = String.valueOf(status);

        REQUISICOES
                .labelValues(metodo, rota, codigoStatus)
                .inc();

        if (status >= 400) {
            ERROS
                    .labelValues(metodo, rota, codigoStatus)
                    .inc();
        }

        TEMPO_RESPOSTA
                .labelValues(metodo, rota)
                .observe(duracaoSegundos);
    }
}