package eu.europa.ec.simpl.schemamanager.application;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.schemamanager.domain.ProblemException;
import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaKey;
import eu.europa.ec.simpl.schemamanager.domain.SchemaStatus;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import eu.europa.ec.simpl.schemamanager.store.SchemaRepository;
import eu.europa.ec.simpl.schemamanager.support.Fixtures;
import eu.europa.ec.simpl.schemamanager.support.IntegrationTestBase;
import eu.europa.ec.simpl.schemamanager.validation.SchemaUpload;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** D54: the one-published rules hold when requests arrive at the same time. */
class ConcurrencyIntegrationTest extends IntegrationTestBase {

    private static final int PARALLEL = 20;

    @Autowired
    private SchemaService service;

    @Autowired
    private SchemaRepository repository;

    private static SchemaUpload upload(String content) {
        return new SchemaUpload("schema.ttl", "text/turtle", content.getBytes(StandardCharsets.UTF_8));
    }

    private static List<Object> runAll(List<Callable<Object>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(PARALLEL);
        try {
            List<Object> results = new ArrayList<>();
            for (Future<Object> future : pool.invokeAll(tasks)) {
                try {
                    results.add(future.get());
                } catch (java.util.concurrent.ExecutionException e) {
                    results.add(e.getCause());
                }
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void parallelCreatesOfOneResourceTypePublishExactlyOne() throws Exception {
        List<Callable<Object>> tasks = new ArrayList<>();
        for (int i = 0; i < PARALLEL; i++) {
            String name = uniqueName("Parallel");
            tasks.add(() -> service.create(
                    new SchemaService.CreateCommand(
                            name, "t", "d", "Data", SchemaType.RESOURCE, upload(Fixtures.resource("Data", "x"))),
                    "http://localhost/v1"));
        }
        List<Object> results = runAll(tasks);
        assertThat(results).allMatch(r -> r instanceof SchemaService.WriteResult);
        long published = results.stream()
                .map(r -> ((SchemaService.WriteResult) r).schema().status())
                .filter(s -> s == SchemaStatus.PUBLISHED)
                .count();
        assertThat(published).isEqualTo(1);
        assertThat(repository
                        .list(SchemaType.RESOURCE, SchemaStatus.REVOKED, "Data", 1, 100)
                        .total())
                .isEqualTo(PARALLEL - 1);
    }

    @Test
    void parallelCreatesOfOneNameStoreOne() throws Exception {
        String name = uniqueName("SameName");
        List<Callable<Object>> tasks = new ArrayList<>();
        for (int i = 0; i < PARALLEL; i++) {
            tasks.add(() -> service.create(
                    new SchemaService.CreateCommand(
                            name,
                            "t",
                            "d",
                            "Application",
                            SchemaType.RESOURCE,
                            upload(Fixtures.resource("Application", "x"))),
                    "http://localhost/v1"));
        }
        List<Object> results = runAll(tasks);
        assertThat(results.stream().filter(r -> r instanceof SchemaService.WriteResult))
                .hasSize(1);
        assertThat(results.stream()
                        .filter(r -> r instanceof ProblemException p
                                && p.problemType().status() == 409))
                .hasSize(PARALLEL - 1);
    }

    @Test
    void parallelSearchCreatesPublishOneAndRejectTheRest() throws Exception {
        List<Callable<Object>> tasks = new ArrayList<>();
        for (int i = 0; i < PARALLEL; i++) {
            String name = uniqueName("Search");
            tasks.add(() -> service.create(
                    new SchemaService.CreateCommand(name, "t", "d", null, SchemaType.SEARCH, upload(Fixtures.search())),
                    "http://localhost/v1"));
        }
        List<Object> results = runAll(tasks);
        assertThat(results.stream().filter(r -> r instanceof SchemaService.WriteResult))
                .hasSize(1);
        assertThat(results.stream()
                        .filter(r -> r instanceof ProblemException p
                                && p.problemType().status() == 409))
                .hasSize(PARALLEL - 1);
    }

    @Test
    void parallelVersionsAndRevokesStayConsistent() throws Exception {
        String name = uniqueName("Busy");
        service.create(
                new SchemaService.CreateCommand(
                        name,
                        "t",
                        "d",
                        "Infrastructure",
                        SchemaType.RESOURCE,
                        upload(Fixtures.resource("Infrastructure", "x"))),
                "http://localhost/v1");
        SchemaKey key = new SchemaKey(name, SchemaType.RESOURCE);
        List<Callable<Object>> versions = new ArrayList<>();
        for (int i = 0; i < PARALLEL / 2; i++) {
            String note = "v" + i;
            versions.add(() -> service.createVersion(
                    new SchemaService.VersionCommand(key, note, upload(Fixtures.resource("Infrastructure", note))),
                    "http://localhost/v1"));
        }
        List<Object> results = runAll(versions);
        long created = results.stream()
                .filter(r -> r instanceof SchemaService.WriteResult)
                .count();
        Schema schema = repository.find(key).orElseThrow();
        assertThat(schema.latestVersion()).isEqualTo(1 + created);
        assertThat(repository.listVersions(key, 1, 100).total()).isEqualTo(1 + created);
        assertThat(results)
                .allMatch(r -> r instanceof SchemaService.WriteResult
                        || r instanceof ProblemException p && p.problemType().status() == 409);

        List<Callable<Object>> revokes = new ArrayList<>();
        for (int i = 0; i < PARALLEL; i++) {
            revokes.add(() -> service.revoke(key, "http://localhost/v1"));
        }
        List<Object> revoked = runAll(revokes);
        assertThat(revoked.stream().filter(r -> r instanceof Schema)).hasSize(1);
        assertThat(revoked.stream()
                        .filter(r -> r instanceof ProblemException p
                                && p.problemType().status() == 409))
                .hasSize(PARALLEL - 1);
    }
}
