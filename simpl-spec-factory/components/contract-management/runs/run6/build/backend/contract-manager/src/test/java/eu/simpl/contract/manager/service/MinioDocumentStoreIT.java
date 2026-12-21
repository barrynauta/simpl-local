package eu.simpl.contract.manager.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import eu.simpl.contract.manager.config.CmProperties;
import io.minio.GetBucketVersioningArgs;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.StatObjectArgs;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;

/** The object store adapter against a real MinIO: bucket with versioning on first use, put and delete. */
class MinioDocumentStoreIT {

    static final GenericContainer<?> MINIO = new GenericContainer<>(
                    "cgr.dev/chainguard/minio:latest@sha256:a9e0dbb756a51d4fdbf529f1b8918ef497578517cb964d9a1c57ab7978dacd4a")
            .withCommand("server", "/data")
            .withEnv("MINIO_ROOT_USER", "testuser")
            .withEnv("MINIO_ROOT_PASSWORD", "testpassword")
            .withExposedPorts(9000)
            .waitingFor(Wait.forHttp("/minio/health/ready").forPort(9000));

    static {
        MINIO.start();
    }

    String url() {
        return "http://" + MINIO.getHost() + ":" + MINIO.getMappedPort(9000);
    }

    MinioDocumentStore store(String bucket, String password) {
        CmProperties props = mock(CmProperties.class);
        when(props.documentBucket()).thenReturn(bucket);
        return new MinioDocumentStore(props, url(), "testuser", password);
    }

    @Test
    void putCreatesAVersionedBucketAndDeleteRemoves() throws Exception {
        MinioDocumentStore store = store("contract-clause-documents", "testpassword");
        byte[] content = "%PDF-1.4 test".getBytes(StandardCharsets.US_ASCII);
        store.put("doc-1", content, "application/pdf");
        store.put("doc-2", content, "application/pdf");
        MinioClient client = MinioClient.builder()
                .endpoint(url())
                .credentials("testuser", "testpassword")
                .build();
        try (var in = client.getObject(GetObjectArgs.builder()
                .bucket("contract-clause-documents")
                .object("doc-1")
                .build())) {
            assertThat(in.readAllBytes()).isEqualTo(content);
        }
        assertThat(client.getBucketVersioning(GetBucketVersioningArgs.builder()
                                .bucket("contract-clause-documents")
                                .build())
                        .status()
                        .toString())
                .isEqualTo("Enabled");
        store.delete("doc-1");
        assertThatThrownBy(() -> client.statObject(StatObjectArgs.builder()
                        .bucket("contract-clause-documents")
                        .object("doc-1")
                        .build()))
                .isInstanceOf(Exception.class);
    }

    @Test
    void refusedCredentialsRaiseAStoreException() {
        MinioDocumentStore store = store("other-bucket", "wrong-password");
        assertThatThrownBy(() -> store.put("doc", new byte[] {1}, "application/pdf"))
                .isInstanceOf(MinioDocumentStore.DocumentStoreException.class);
        store.delete("doc");
    }
}
