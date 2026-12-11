package eu.europa.ec.simpl.schemamanager.api;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.schemamanager.support.ApiTestBase;
import eu.europa.ec.simpl.schemamanager.support.Fixtures;
import eu.europa.ec.simpl.schemamanager.support.Tokens;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.IntFunction;
import org.junit.jupiter.api.Test;

/** D54: parallel writes keep one key and one PUBLISHED schema per scope. */
class ConcurrencyApiTest extends ApiTestBase {

    private List<Response> parallel(int count, IntFunction<Response> call) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Response>> futures = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(count)) {
            for (int i = 0; i < count; i++) {
                int n = i;
                futures.add(pool.submit(() -> {
                    start.await();
                    return call.apply(n);
                }));
            }
            start.countDown();
            List<Response> responses = new ArrayList<>();
            for (Future<Response> future : futures) {
                responses.add(future.get());
            }
            return responses;
        }
    }

    private static long count(List<Response> responses, int status) {
        return responses.stream().filter(r -> r.status() == status).count();
    }

    @Test
    void twentyCreatesInOneScope() throws Exception {
        List<Response> responses = parallel(20, n -> createResource("DataRace" + n, "Data"));
        assertThat(count(responses, 201)).isEqualTo(20);
        var items = get("/schemas?pageSize=50", Tokens.viewer()).json().path("metadata");
        long published = 0;
        for (var item : items) {
            if ("PUBLISHED".equals(item.path("status").asText())) {
                published++;
            }
        }
        assertThat(published).isEqualTo(1);
        assertThat(items).hasSize(20);
    }

    @Test
    void twentySearchCreates() throws Exception {
        List<Response> responses = parallel(20, n -> createSearch("SearchRace" + n));
        assertThat(count(responses, 201)).isEqualTo(1);
        assertThat(count(responses, 409)).isEqualTo(19);
    }

    @Test
    void twentyCreatesOfOneKey() throws Exception {
        List<Response> responses = parallel(20, n -> createResource("SameKey", "Data"));
        assertThat(count(responses, 201)).isEqualTo(1);
        assertThat(count(responses, 409)).isEqualTo(19);
    }

    @Test
    void twoConcurrentNewVersions() throws Exception {
        createResource("DataOne", "Data");
        List<Response> responses = parallel(2, n -> newVersion("DataOne", null, Fixtures.offering("Data"), "v" + n));
        assertThat(count(responses, 201) + count(responses, 409)).isEqualTo(2);
        assertThat(count(responses, 201)).isGreaterThanOrEqualTo(1);
        responses.stream().filter(r -> r.status() == 409).forEach(r -> assertThat(
                        r.json().path("detail").asText())
                .isEqualTo("Schema with version '2' already exists."));
    }
}
