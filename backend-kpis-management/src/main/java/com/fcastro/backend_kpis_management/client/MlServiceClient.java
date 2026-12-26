package com.fcastro.backend_kpis_management.client;

import com.fcastro.backend_kpis_management.model.dto.prediction.*;
import com.fcastro.backend_kpis_management.exceptions.MlServiceUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class MlServiceClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    /** Llamadas simultáneas al ML en el dashboard central. */
    private static final int MAX_PARALLEL = 8;
    /** Tope global del dashboard central; no final para que el test lo acorte (mismo paquete). */
    Duration storeClosingsBudget = Duration.ofSeconds(20);

    private final WebClient webClient;

    public MlServiceClient(@Value("${ml.service.url}") String mlServiceUrl) {
        this.webClient = WebClient.builder()
                .baseUrl(mlServiceUrl)
                .build();
    }

    public ClosingPredictionResponse predictClosing(ClosingPredictionRequest request) {
        return post("/predict/closing", request, ClosingPredictionResponse.class);
    }

    public RiskDetectionResponse detectRisk(RiskDetectionRequest request) {
        return post("/predict/risk", request, RiskDetectionResponse.class);
    }

    public StoreClosingResponse predictStoreClosing(StoreClosingRequest request) {
        return post("/predict/store-closing", request, StoreClosingResponse.class);
    }

    /**
     * Cierre de varias tiendas en paralelo (máx. {@value #MAX_PARALLEL} a la vez, 10 s por llamada y 20 s en total).
     * La tienda cuyo ML falla, vence su timeout o no llega antes del tope global queda fuera del mapa: el dashboard
     * central sigue sin su proyección y conserva las ya recibidas.
     */
    public Map<Long, StoreClosingResponse> predictStoreClosings(Map<Long, StoreClosingRequest> requests) {
        Map<Long, StoreClosingResponse> out = Flux.fromIterable(requests.entrySet())
                .flatMap(e -> webClient.post().uri("/predict/store-closing").bodyValue(e.getValue()).retrieve()
                        .bodyToMono(StoreClosingResponse.class)
                        .timeout(TIMEOUT)
                        .map(r -> Map.entry(e.getKey(), r))
                        .onErrorResume(ex -> {
                            log.warn("Proyección de cierre no disponible para la tienda {}: {}", e.getKey(), ex.toString());
                            return Mono.empty();
                        }), MAX_PARALLEL)
                .take(storeClosingsBudget) // corta lo pendiente al vencer el tope y conserva lo recibido
                .collectMap(Map.Entry::getKey, Map.Entry::getValue)
                .block();
        if (out.size() < requests.size()) {
            log.warn("Tiendas sin proyección de cierre: {}",
                    requests.keySet().stream().filter(id -> !out.containsKey(id)).toList());
        }
        return out;
    }

    public PatternResponse analyzePatterns(PatternRequest request) {
        return post("/analyze/patterns", request, PatternResponse.class);
    }

    public AnomalyResponse detectAnomalies(AnomalyRequest request) {
        return post("/analyze/anomalies", request, AnomalyResponse.class);
    }

    public AdviserInsightResponse getAdviserInsight(AdviserInsightRequest request) {
        return post("/insights/adviser-summary", request, AdviserInsightResponse.class);
    }

    /** Cierre, riesgo, patrones y anomalías en paralelo; patrones/anomalías son opcionales (null si fallan o no se piden). */
    public InsightParts fetchInsightParts(ClosingPredictionRequest closing, RiskDetectionRequest risk,
                                          PatternRequest patterns, AnomalyRequest anomalies) {
        Flux<Object> calls = Flux.merge(
                postMono("/predict/closing", closing, ClosingPredictionResponse.class),
                postMono("/predict/risk", risk, RiskDetectionResponse.class),
                optional(patterns, "/analyze/patterns", PatternResponse.class),
                optional(anomalies, "/analyze/anomalies", AnomalyResponse.class));
        List<Object> results = blockOrUnavailable(calls.collectList());
        return new InsightParts(
                pick(results, ClosingPredictionResponse.class), pick(results, RiskDetectionResponse.class),
                pick(results, PatternResponse.class), pick(results, AnomalyResponse.class));
    }

    public record InsightParts(ClosingPredictionResponse closing, RiskDetectionResponse risk,
                               PatternResponse patterns, AnomalyResponse anomalies) {}

    private <T> Mono<Object> optional(Object body, String uri, Class<T> type) {
        if (body == null) return Mono.empty();
        return postMono(uri, body, type).onErrorResume(e -> Mono.empty());
    }

    private static <T> T pick(List<Object> results, Class<T> type) {
        return results.stream().filter(type::isInstance).map(type::cast).findFirst().orElse(null);
    }

    private <T> Mono<Object> postMono(String uri, Object body, Class<T> responseType) {
        return webClient.post().uri(uri).bodyValue(body).retrieve().bodyToMono(responseType).cast(Object.class);
    }

    private <T> T post(String uri, Object body, Class<T> responseType) {
        return blockOrUnavailable(postMono(uri, body, responseType).cast(responseType));
    }

    private static <T> T blockOrUnavailable(Mono<T> mono) {
        try {
            return mono.block(TIMEOUT);
        } catch (IllegalStateException e) {
            // Reactor lanza IllegalStateException("Timeout on blocking read ...") al vencer block(Duration)
            if (e.getMessage() != null && e.getMessage().startsWith("Timeout on blocking read")) {
                throw new MlServiceUnavailableException();
            }
            throw e;
        }
    }
}
