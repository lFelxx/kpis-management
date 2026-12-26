package com.fcastro.backend_kpis_management.client;

import com.fcastro.backend_kpis_management.model.dto.prediction.PatternRequest;
import com.fcastro.backend_kpis_management.model.dto.prediction.StoreClosingRequest;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.RecordedRequest;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MlServiceClientTest {

    @Test
    void timeout_del_ml_responde_503_en_menos_de_12_segundos() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.enqueue(new MockResponse().setBody("{}").setHeadersDelay(11, TimeUnit.SECONDS));
            server.start();
            var client = new MlServiceClient(server.url("/").toString().replaceAll("/$", ""));

            long start = System.nanoTime();
            assertThatThrownBy(() -> client.analyzePatterns(new PatternRequest(1L, List.of())))
                    .isInstanceOfSatisfying(ResponseStatusException.class, e -> {
                        assertThat(e.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                        assertThat(e.getReason()).isEqualTo("El servicio de proyección no respondió");
                    });
            assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(12));
        }
    }

    /** T24: la tienda cuyo ML falla queda fuera del mapa; las demás llegan igual. */
    @Test
    void cierreDeVariasTiendas_omiteLaQueFalla() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.setDispatcher(new Dispatcher() {
                @Override public MockResponse dispatch(RecordedRequest r) {
                    if (r.getBody().readUtf8().contains("\"store_goal\":2.0")) return new MockResponse().setResponseCode(500);
                    return new MockResponse().setHeader("Content-Type", "application/json")
                            .setBody("{\"projected_store_sales\":10,\"confidence\":\"high\",\"risk_level\":\"low\"}");
                }
            });
            server.start();
            var client = new MlServiceClient(server.url("/").toString().replaceAll("/$", ""));
            var out = client.predictStoreClosings(Map.of(
                    1L, new StoreClosingRequest(2026, 11, 20, 30, 1.0, List.of()),
                    2L, new StoreClosingRequest(2026, 11, 20, 30, 2.0, List.of())));
            assertThat(out).containsOnlyKeys(1L);
            assertThat(out.get(1L).projectedStoreSales()).isEqualTo(10.0);
        }
    }

    /** Fix T24: con tiendas colgadas, el tope global corta y conserva las proyecciones ya recibidas. */
    @Test
    void cierreDeVariasTiendas_topeGlobal_conservaLoRecibido() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.setDispatcher(new Dispatcher() {
                @Override public MockResponse dispatch(RecordedRequest r) {
                    var ok = new MockResponse().setHeader("Content-Type", "application/json")
                            .setBody("{\"projected_store_sales\":10,\"confidence\":\"high\",\"risk_level\":\"low\"}");
                    // tiendas con meta 2.0: lentas (más que el tope del test, menos que el timeout por llamada)
                    return r.getBody().readUtf8().contains("\"store_goal\":2.0") ? ok.setHeadersDelay(5, TimeUnit.SECONDS) : ok;
                }
            });
            server.start();
            var client = new MlServiceClient(server.url("/").toString().replaceAll("/$", ""));
            client.storeClosingsBudget = Duration.ofSeconds(1);

            long start = System.nanoTime();
            var out = client.predictStoreClosings(Map.of(
                    1L, new StoreClosingRequest(2026, 11, 20, 30, 1.0, List.of()),
                    2L, new StoreClosingRequest(2026, 11, 20, 30, 2.0, List.of()),
                    3L, new StoreClosingRequest(2026, 11, 20, 30, 1.0, List.of())));
            assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(3));
            assertThat(out).containsOnlyKeys(1L, 3L);
        }
    }
}
